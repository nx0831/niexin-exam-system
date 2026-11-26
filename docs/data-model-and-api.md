# 数据模型与接口规划（第 1 周）

## 数据表

预计 12 张核心表：

`sys_user`、`sys_role`、`sys_user_role`、`question_category`、`question`、`question_option`、`paper`、`paper_question`、`exam`、`exam_answer`、`exam_record`、`file_object`。

关键关系：用户与角色多对多；题目分类一对多题目；题目与选项一对多；试卷与题目通过 paper_question 关联并保存题目快照；考试与答案明细、考试记录关联；文件对象单独存储附件元数据。

## 接口分组

预计 36 个接口，按 Knife4j 分 6 组：

| 分组 | 数量 |
| --- | --- |
| 认证与用户 | 5 |
| 题目分类 | 5 |
| 题目管理 | 7 |
| 试卷管理 | 6 |
| 考试与作答 | 6 |
| 记录统计 | 7 |

统一 RESTful 路径；controller 仅做参数校验和转发，业务逻辑集中在 service 层。
