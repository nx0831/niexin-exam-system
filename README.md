# AI 辅助在线考试系统

计算机系统综合开发实训项目（2026.11.23—2026.12.18）。

## 项目状态

当前处于第 1 周：需求分析与方案设计。代码目录仅保留规划，核心模块将在第 2 周开始实现。

## 功能范围

- 题目管理：分类维护、题目增删改查、Excel 批量导入、AI 自动出题（人工确认后入库）
- 试卷管理：手工组卷、按比例随机抽题、总分校验
- 考试与作答：开始考试、限时提交、超时处理
- 自动判卷：客观题自动判分、主观题按规则评分
- 记录统计：按考试聚合、分页查询、成绩导出
- 用户与权限：登录、角色区分、接口鉴权

## 技术栈

- 后端：Java 17 / Spring Boot 3.x / MyBatis-Plus
- 数据库与中间件：MySQL 8 / Redis / MinIO
- 前端：Vue 3 / Element Plus / Vite
- 接口文档：Knife4j

## 目录说明

```
docs/       需求、方案、AI 决策与过程证据
backend/    后端工程（第 2 周开始填充）
frontend/   前端工程（第 2 周开始填充）
```

## 文档索引

- [需求清单与可测指标](docs/requirements.md)
- [技术选型与否决理由](docs/tech-selection.md)
- [数据模型与接口规划](docs/data-model-and-api.md)
- [本周 AI 使用与决策记录](docs/weekly-ai-decisions.md)
