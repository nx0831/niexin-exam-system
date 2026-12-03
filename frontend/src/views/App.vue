<template>
  <el-container style="height:100vh">
    <el-aside width="210px" style="background:#304156">
      <div style="color:#fff;padding:18px;font-size:17px;font-weight:bold">在线考试系统</div>
      <el-menu background-color="#304156" text-color="#bfcbd9" active-text-color="#409EFF"
               :default-active="$route.path" router>
        <el-menu-item index="/home"><el-icon><DataLine/></el-icon>首页概览</el-menu-item>
        <el-menu-item index="/questions"><el-icon><Document/></el-icon>题库管理</el-menu-item>
        <el-menu-item index="/categories"><el-icon><Files/></el-icon>分类管理</el-menu-item>
        <el-menu-item index="/papers"><el-icon><Collection/></el-icon>试卷管理</el-menu-item>
        <el-menu-item index="/exams"><el-icon><EditPen/></el-icon>考试作答</el-menu-item>
        <el-menu-item index="/wrong"><el-icon><Warning/></el-icon>错题本</el-menu-item>
        <el-menu-item index="/stats"><el-icon><DataAnalysis/></el-icon>统计导出</el-menu-item>
        <el-menu-item index="/login"><el-icon><User/></el-icon>登录</el-menu-item>
      </el-menu>
      <div style="padding:14px 20px;border-top:1px solid #434a56">
        <a :href="docUrl" target="_blank" style="color:#bfcbd9;text-decoration:none;font-size:14px">
          <el-icon style="vertical-align:middle;margin-right:6px"><Link/></el-icon>接口文档
        </a>
      </div>
    </el-aside>
    <el-container>
      <el-header style="background:#fff;border-bottom:1px solid #e4e7ed;display:flex;align-items:center;justify-content:flex-end;gap:12px">
        <template v-if="store.token">
          <span style="color:#606266;font-size:14px">
            {{ store.username }} <el-tag size="small" :type="store.role==='student'?'success':'warning'">{{ roleText }}</el-tag>
          </span>
          <el-button size="small" @click="doLogout">退出登录</el-button>
        </template>
        <span v-else style="color:#909399;font-size:14px">未登录（仅浏览）</span>
      </el-header>
      <el-main><router-view/></el-main>
    </el-container>
  </el-container>
</template>
<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { DataLine, Document, Files, Collection, EditPen, Warning, DataAnalysis, User, Link } from '@element-plus/icons-vue'
import { ElMessageBox } from 'element-plus'
import { useUserStore } from '../store/user'
import { auth } from '../api'
const store = useUserStore()
const router = useRouter()
const docUrl = 'http://localhost:8081/doc.html'
const roleText = computed(() => ({ student: '学生', teacher: '教师', admin: '管理员' }[store.role] || store.role))
async function doLogout() {
  try { await auth.logout() } catch (e) { /* 令牌失效接口失败也要本地退出 */ }
  store.logout()
  ElMessageBox.alert('已退出登录', '提示', { confirmButtonText: '知道了' })
  router.push('/login')
}
</script>
