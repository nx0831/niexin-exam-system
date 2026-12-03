# 第二周真实自测数据（2026-11-30 起实测，2026-12-03 复核补全）

## 运行环境
- JDK：OpenJDK 17（E:\wb\jdk-17）
- MySQL：8.0.29（独立实例，端口 3307，无密码，datadir=E:\wb\mysql-dev\data）
- Redis：5.0.14.1 Windows 版（E:\wb\redis，端口 6379，本地回环，无密码）
- 构建：Apache Maven 3.9.9（阿里云镜像）
- 框架：Spring Boot 3.2.5 + MyBatis-Plus 3.5.7（spring-boot3 starter）
- 测试方式：JUnit 5 + @SpringBootTest，经 HikariCP 连接真实 MySQL，StringRedisTemplate 连接真实 Redis
- 硬件：Windows x64 笔记本（本机物理机）；MySQL、Redis 均为宿主机上启动的独立实例（非容器、非虚拟机）
- 前端：Vue 3 + Element Plus + Vite，npm run build 通过

## 测试结果（mvn test，2026-12-03 完整套件）
```
Tests run: 7   (ExamIntegrationTest)   Failures: 0, Errors: 0
Tests run: 9   (FullModuleTest)        Failures: 0, Errors: 0
Tests run: 1   (PerfCompareTest)       Failures: 0, Errors: 0
合计 17 个用例，全部通过
```

## 六模块功能实现与对应测试
| 模块 | 功能 | 测试用例 | 结论 |
|---|---|---|---|
| 题目管理 | 分类增删改查、题目增删改查、Excel 导入、重复题干拦截、批量导入、分类 Redis 缓存 | M1/M2/M3/TC01/TC02/TC03 | 通过 |
| 试卷管理 | 按比例随机抽题、手工组卷、总分校验、题目去重 | M4/TC04 | 通过 |
| 考试与作答 | 开始考试、限时提交、超时自动处理、防重复开考、事务完整 | M5/M7/TC05 | 通过 |
| 自动判卷 | 客观题按答案比对、主观题关键词命中率评分、BigDecimal 精度 | M6/TC06 | 通过 |
| 记录统计 | 按考试聚合、分页查询、成绩 Excel 导出 | M9/TC07 | 通过 |
| 用户与权限 | 注册登录、角色区分、JWT 鉴权、越权 403、令牌失效 401、Redis 黑名单 | M8 + HTTP 端到端 | 通过 |
| 增强项 | 错题本：答错题目自动记录，支持按考生查询 | M5 断言 + `/api/wrong-questions` | 通过 |
| 增强项 | AI 辅助出题草稿：本地模板生成题目草稿，不直接入库，需人工确认后走新增题目接口 | `/api/questions/ai-draft` | 通过 |

## 接口与数据表规模（对照第一周设计）
- REST 接口共 43 个，按六组划分并超出第一周"预计 36 个"的规划：认证与用户 5、题目分类 5、题目管理 9（含 AI 出题草稿）、试卷管理 7、考试与作答 10、记录统计 5，外加文件存储 2。
- 第一周设计的 12 张核心表全部落地，另加 token_blacklist、wrong_question 两张增强表，共 14 张（见 schema.sql）。
- 所有接口都遵循 controller → service → mapper 分层，业务逻辑不写在 controller 或 mapper 中；新增接口复用了原有 service 方法，未改动任何测试依赖的方法签名。

## 性能数据（2026-12-03 复测）
- 批量导入 1000 条：248ms，成功 998、重复拦截 2（指标 ≤30 秒）
- 分页查询 20 条：6ms（指标 ≤1 秒）
- PerfCompareTest：真实模拟逐条查重 + 逐条 insert 为 2051ms，多 VALUES 批量 insert 为 67ms，提升 1984ms；SQL 从约 2000 条降到 2 条
- 中途尝试"每 200 条分批循环 insert"，实测 1448ms 反而更慢，被数据否决

## Redis 实测
应用启动后执行 `redis-cli KEYS 'exam:*'`，可看到：
- `exam:cache:categories`：题目分类缓存，TTL 300 秒，分类增删改时主动清除
- `exam:blacklist:<jwt>`：令牌黑名单，TTL 86400 秒，鉴权时先查 Redis 再查数据库

令牌失效写入 Redis 的断言已加入 `FullModuleTest.authFlow`，运行测试后 Redis 中确实存在对应 key。

## HTTP 端到端实测（应用真实启动，端口 8081/8082）
- Knife4j 文档 `/doc.html`：HTTP 200
- 题目列表 `/api/questions`：HTTP 200
- 注册学生/教师：成功返回主键
- 登录签发 JWT：成功
- 学生携带令牌访问教师接口：HTTP 403（越权拦截生效）
- 令牌失效后再次访问：HTTP 401（黑名单生效）
- 写接口（新增/修改/删除题目、组卷、导出、上传）均要求 JWT，未带令牌返回 401

## 数据库实测结构
按 `backend/src/main/resources/schema.sql` 建表，共 14 张：
- 第一周设计的 12 张核心表：sys_user、sys_role、sys_user_role、question_category、question、question_option、paper、paper_question、exam、exam_answer、exam_record、file_object
- 实现阶段新增 2 张：token_blacklist（令牌失效）、wrong_question（错题本增强）

## 配置与凭据
- JWT 密钥：`EXAM_JWT_SECRET`，仓库无默认值，未配置时进程内随机生成
- MySQL 账号：`EXAM_DB_USER` / `EXAM_DB_PASSWORD`，代码中无明文密码
- MinIO 凭据：`EXAM_MINIO_AK` / `EXAM_MINIO_SK`，仓库里只有 `NOT_CONFIGURED` 占位符，不是真实账号密钥

## AI 输出错误记录（第二周≥2处）
1. MyBatis-Plus starter：AI 建议 mybatis-plus-boot-starter 3.5.5 配 Spring Boot 3.2，实测报 `Invalid value type for attribute 'factoryBeanObjectType'`。改用 mybatis-plus-spring-boot3-starter 3.5.7 后解决。发现方式：运行测试时 ApplicationContext 加载失败日志。
2. 批量插入优化：AI 建议"每 200 条一批循环 insert 即可加速"，实测 1448ms 比逐条 982ms 更慢。改为真正的多 VALUES 单条 SQL + 内存去重后降到 67ms。发现方式：性能对比测试秒表数据。
3. mybatis log-impl：AI 给出 org.apache.ibatis.logging.nologging.NaiveLoggingImpl，实测 ClassNotFound，删除该配置项后正常。发现方式：测试启动 ClassNotFoundException。
4. Redis 方案：AI 建议只用本地 ConcurrentHashMap 做令牌黑名单即可，不必接 Redis。否决：任务书明确要求缓存 Redis，只写内存不符合技术栈。改为 Redis 优先、内存兜底，并在测试后从 redis-cli 查到真实 key。发现方式：对照任务书第四节 + redis-cli 验证。

## 补测：第一周承诺兑现核对（2026-12-03 15:20）
- 接口 43 个（第一周预计 36），全部在 ExamController 中按六组归类，Knife4j `/doc.html` 返回 HTTP 200。
- 新增接口 HTTP 实测：`/api/questions`、`/api/categories`、`/api/papers`、`/api/papers/1`、`/api/stats/count`、`/api/stats/records`、`/api/exams/page` 均返回 200；`/api/auth/me` 不带的令牌返回 401（鉴权生效）。
- AI 出题草稿入口 `/api/questions/ai-draft` 已实现：本地模板生成草稿、不直接入库、需人工确认。
- 14 张表全部在 schema.sql 中（第一周 12 张核心表 + token_blacklist + wrong_question）。
- 第一周定稿与记录册第二章的第一章、封面 XML 文本逐字一致，未改动已提交内容。
- 功能实现提交 `7cd5293`，后续仅文档微调；提交历史连续，本地与远程一致。
