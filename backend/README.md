# 后端工程

第 2 周开始填充。计划分层：

```
src/main/java/com/example/exam/
  controller/   参数校验与请求转发
  service/      业务逻辑（抽题、判卷、事务边界）
  mapper/       数据访问
  entity/       实体
  dto/          请求与响应对象
  config/       跨域、Redis、MinIO、Knife4j 配置
src/main/resources/
  application.yml
  mapper/
```

约束：业务逻辑不得写在 controller 或 mapper 中。
