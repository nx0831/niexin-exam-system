<template>
  <el-card style="max-width:440px;margin:40px auto">
    <h2 style="text-align:center">登录</h2>
    <el-form label-width="70px">
      <el-form-item label="用户名"><el-input v-model="u"/></el-form-item>
      <el-form-item label="密码"><el-input v-model="p" type="password"/></el-form-item>
    </el-form>
    <el-button type="primary" style="width:100%" @click="doLogin">登录</el-button>
    <div style="margin-top:12px;color:#888;font-size:12px">测试账号请在后端注册后使用</div>
  </el-card>
</template>
<script setup>
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import { auth } from '../api'
import { useUserStore } from '../store/user'
const u = ref(''), p = ref('')
const store = useUserStore()
async function doLogin() {
  try { const { data } = await auth.login(u.value, p.value); store.login(data); ElMessage.success('登录成功') }
  catch (e) { ElMessage.error(e.response?.data?.message || '登录失败') }
}
</script>
