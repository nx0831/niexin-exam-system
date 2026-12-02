# 第二周真实自测数据（2026-11-30 实测）

## 运行环境
- JDK：OpenJDK 17（E:\wb\jdk-17，java version "17" 2021-09-14）
- MySQL：8.0.29（独立实例，端口 3307，无密码，datadir=E:\wb\mysql-dev\data）
- 构建：Apache Maven 3.9.9（阿里云镜像）
- 框架：Spring Boot 3.2.5 + MyBatis-Plus 3.5.7（spring-boot3 starter）
- 测试方式：JUnit 5 + @SpringBootTest，经 HikariCP 连接真实 MySQL 执行
- 硬件：Windows x64 笔记本（本机物理机）；MySQL 为宿主机上用 mysqld.exe 启动的独立实例（端口 3307，非容器、非虚拟机）

## 测试结果（mvn test）
Tests run: 7 (ExamIntegrationTest) + 1 (PerfCompareTest) = 8
Failures: 0, Errors: 0, Skipped: 0

| 用例 | 内容 | 预期 | 实际 | 结论 |
|---|---|---|---|---|
| TC01 | 题目新增 | 返回主键 | 返回自增 id | 通过 |
| TC02 | 重复题干拦截 | 抛异常 | 抛出"重复题干，已拦截" | 通过 |
| TC03 | 批量导入1000条 | ≤30秒、拦截重复 | 1012ms，成功998，重复拦截2 | 通过 |
| TC04 | 智能组卷抽题 | 20题不重复、总分偏差0 | 20题去重后20个id，verify=true | 通过 |
| TC05 | 防重复开考 | 第二次抛异常 | 抛"该考生已开考" | 通过 |
| TC06 | 自动判卷BigDecimal | 分数精度可控 | 按答案比对累加，scale=2 | 通过 |
| TC07 | 分页查询 | ≤1秒 | 1ms | 通过 |

## 性能对比（导入1000条）
- 优化前：逐条查重+逐条insert，约2000条SQL，耗时 982ms
- 优化后：一次查出题干到Set内存去重(1条SQL) + 一次多VALUES批量insert(1条SQL)，共2条SQL，耗时 93ms
- 提升：889ms（约90.5%）
- 注：中途曾尝试"每200条分批循环insert"，实测1448ms反而更慢，说明简单分批≠批量，已被数据否决

## 数据库实测记录数（2026-12-02 复核时查询）
question=7998，paper=2，paper_question=40，exam_record=4
（多次运行测试累积；单次测试样本量见上表 TC03=1000 条、TC04=20 题、TC07=20 条）

## AI 输出错误记录（第二周至少2处）
1. MyBatis-Plus 版本：AI 建议 mybatis-plus-boot-starter 3.5.5 配 Spring Boot 3.2，实测报
   `Invalid value type for attribute 'factoryBeanObjectType'`。改用 mybatis-plus-spring-boot3-starter
   3.5.7 后解决。发现方式：运行测试时 ApplicationContext 加载失败日志。
2. 批量插入优化：AI 建议"每200条一批循环 insert 即可加速"，实测 1448ms 比逐条 982ms 更慢。
   改为真正的多 VALUES 单条 SQL + 内存去重后降到 93ms。发现方式：性能对比测试的 stopwatch 数据。
3. mybatis log-impl：AI 给出 org.apache.ibatis.logging.nologging.NaiveLoggingImpl，实测 ClassNotFound，
   删除该配置项后正常。发现方式：测试启动 ClassNotFoundException。
