<template>
  <el-container style="height:100vh">
    <el-aside width="200px" style="background:#304156">
      <div style="color:#fff;padding:18px;font-size:17px;font-weight:bold">在线考试系统</div>
      <el-menu background-color="#304156" text-color="#bfcbd9" active-text-color="#409EFF"
               :default-active="$route.path" router>
        <el-menu-item index="/questions"><el-icon><Document/></el-icon>题库管理</el-menu-item>
        <el-menu-item index="/exams"><el-icon><EditPen/></el-icon>考试作答</el-menu-item>
        <el-menu-item index="/stats"><el-icon><DataAnalysis/></el-icon>统计导出</el-menu-item>
        <el-menu-item index="/login"><el-icon><User/></el-icon>登录</el-menu-item>
      </el-menu>
    </el-aside>
    <el-main><router-view/></el-main>
  </el-container>
</template>
<script setup>
import { Document, EditPen, DataAnalysis, User } from '@element-plus/icons-vue'
</script>
