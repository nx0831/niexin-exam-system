# 前端工程（Vue 3 + Element Plus + Vite）

第二周已搭建可运行骨架，实现登录、题库管理（含 Excel 导入）、考试作答、统计导出四个页面。

## 启动
```bash
npm install --registry=https://registry.npmmirror.com
npm run dev      # http://localhost:5173，/api 代理到后端 8081
npm run build    # 构建产物 dist/
```

## 结构
```
src/
  api/         接口封装（auth / question / exam / stat）
  views/       页面：App / Login / Questions / Exams / Stats
  router/      路由
  store/       用户状态（Pinia）
```

## 技术栈
Vue 3 + Element Plus + Vue Router + Pinia + Axios + Vite
