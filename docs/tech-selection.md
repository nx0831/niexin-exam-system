# 技术选型与否决理由（第 1 周）

| 选型项 | 候选方案 | 否决理由 | 结论 |
| --- | --- | --- | --- |
| 主控框架 | Java 17 + Spring Boot 3.x；Java 8 + Spring Boot 2.7；Quarkus | 否决 Java 8 + Spring Boot 2.7：版本较旧，Jakarta 生态与新依赖不兼容，后续升级成本更高；Quarkus 启动虽快，但中文资料和团队熟悉度不足，且与课程指定技术栈不一致，会增加验收风险。 | Java 17 + Spring Boot 3.x |
| 持久层 | MyBatis-Plus；JPA/Hibernate；原生 JDBC | 否决 JPA/Hibernate：自动生成 SQL 在多条件筛题、随机抽题和统计分页时不易精确控制，难以保证 1000 条数据响应 ≤1 秒和常数级 SQL；原生 JDBC 样板代码多、易出错。 | MyBatis-Plus |
| 前端方案 | Vue 3 + Element Plus + Vite；React + Ant Design；jQuery + Bootstrap | 否决 React + Ant Design：虽生态成熟，但与任务书和参考视频技术线不一致，额外学习成本高；jQuery + Bootstrap 缺少组件化与状态管理，考试计时、表单校验、分页交互难以维护。 | Vue 3 + Element Plus + Vite |
| 其他 | MySQL 8 + Redis + MinIO + Knife4j；仅 MySQL + 本地文件；Swagger | 否决仅用 MySQL 和本地文件：批量导入、热门题目缓存、附件存储与接口联调会出现性能和安全瓶颈；Swagger 在中文团队中的可读性弱于 Knife4j。 | MySQL 8 + Redis + MinIO + Knife4j |
