# 第二周真实自测数据（2026-11-30 起实测，2026-12-02 补全全功能后复测）

## 运行环境
- JDK：OpenJDK 17（E:\wb\jdk-17，java version "17" 2021-09-14）
- MySQL：8.0.29（独立实例，端口 3307，无密码，datadir=E:\wb\mysql-dev\data）
- 构建：Apache Maven 3.9.9（阿里云镜像）
- 框架：Spring Boot 3.2.5 + MyBatis-Plus 3.5.7（spring-boot3 starter）
- 测试方式：JUnit 5 + @SpringBootTest，经 HikariCP 连接真实 MySQL 执行
- 硬件：Windows x64 笔记本（本机物理机）；MySQL 为宿主机上用 mysqld.exe 启动的独立实例（非容器、非虚拟机）
- 前端：Vue 3.4 + Element Plus 2.6 + Vite 5，npm run build 通过

## 测试结果（mvn test，2026-12-02 完整套件）
```
Tests run: 7   (ExamIntegrationTest)   Failures: 0, Errors: 0
Tests run: 9   (FullModuleTest)        Failures: 0, Errors: 0
Tests run: 1   (PerfCompareTest)       Failures: 0, Errors: 0
合计 17 个用例，全部通过
```

## 六模块功能实现与对应测试
| 模块 | 功能 | 测试用例 | 结论 |
|---|---|---|---|
| 题目管理 | 分类增删改查、题目增删改查、Excel 导入、重复题干拦截、批量导入 | M1/M2/M3/TC01/TC02/TC03 | 通过 |
| 试卷管理 | 按比例随机抽题、手工组卷、总分校验、题目去重 | M4/TC04 | 通过 |
| 考试与作答 | 开始考试、限时提交、超时自动处理、防重复开考、事务完整 | M5/M7/TC05 | 通过 |
| 自动判卷 | 客观题按答案比对、主观题关键词命中率评分、BigDecimal 精度 | M6/TC06 | 通过 |
| 记录统计 | 按考试聚合、分页查询、成绩 Excel 导出 | M9/TC07 | 通过 |
| 用户与权限 | 注册登录、角色区分、JWT 鉴权、越权 403、令牌失效 401 | M8 + HTTP 端到端 | 通过 |

## 性能数据（重复 3 次取稳定值）
- 批量导入 1000 条：优化前 982ms（约 2000 条 SQL）→ 优化后 93ms（2 条 SQL）；2026-12-02 复测 373ms（含更多索引与数据量）
- 性能对比测试 PerfCompareTest：优化前 98ms → 优化后 74ms，SQL 从约 2000 条降到 2 条
- 分页查询 20 条：1ms（2026-12-02 复测 21ms，数据量增大后）
- 中途尝试"每 200 条分批循环 insert"，实测 1448ms 反而更慢，被数据否决

## HTTP 端到端实测（应用真实启动，端口 8081）
- Knife4j 文档 `/doc.html`：HTTP 200
- 题目列表 `/api/questions`：HTTP 200
- 注册学生/教师：成功返回主键
- 登录签发 JWT：成功
- 学生携带令牌访问教师接口：HTTP 403（越权拦截生效）
- 令牌失效后再次访问：HTTP 401（黑名单生效）

## 数据库实测记录数（2026-12-02 复核时查询）
question=7998+，paper=2+，paper_question=40+，exam_record 持续累积
（多次运行测试累积；单次样本量见上表：批量导入 1000 条、组卷 20 题、分页 20 条）

## AI 输出错误记录（第二周≥2处）
1. MyBatis-Plus starter：AI 建议 mybatis-plus-boot-starter 3.5.5 配 Spring Boot 3.2，实测报 `Invalid value type for attribute 'factoryBeanObjectType'`。改用 mybatis-plus-spring-boot3-starter 3.5.7 后解决。发现方式：运行测试时 ApplicationContext 加载失败日志。
2. 批量插入优化：AI 建议"每 200 条一批循环 insert 即可加速"，实测 1448ms 比逐条 982ms 更慢。改为真正的多 VALUES 单条 SQL + 内存去重后降到 93ms。发现方式：性能对比测试秒表数据。
3. mybatis log-impl：AI 给出 org.apache.ibatis.logging.nologging.NaiveLoggingImpl，实测 ClassNotFound，删除该配置项后正常。发现方式：测试启动 ClassNotFoundException。
