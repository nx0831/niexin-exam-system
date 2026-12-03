<template>
  <div style="height:100%;display:flex;align-items:center;justify-content:center;background:#f0f2f5">
    <el-card style="width:420px">
      <h2 style="text-align:center;margin:0 0 24px">在线考试系统</h2>
      <el-form label-width="70px">
        <el-form-item label="用户名"><el-input v-model="u" placeholder="请输入用户名"/></el-form-item>
        <el-form-item label="密码"><el-input v-model="p" type="password" placeholder="请输入密码" @keyup.enter="doLogin"/></el-form-item>
      </el-form>
      <el-button type="primary" style="width:100%" @click="doLogin" :loading="loading">登录</el-button>

      <el-divider content-position="center">演示账号（点一下自动填入）</el-divider>
      <el-space direction="vertical" alignment="stretch" style="width:100%">
        <el-button @click="fill('demo_teacher','123456')" style="text-align:left">
          教师：demo_teacher / 123456（可组卷、导出）
        </el-button>
        <el-button @click="fill('demo_student','123456')" style="text-align:left">
          学生：demo_student / 123456（可考试交卷）
        </el-button>
      </el-space>

      <el-divider content-position="center">注册新账号</el-divider>
      <el-form :inline="true" size="small">
        <el-form-item><el-input v-model="r.u" placeholder="用户名" style="width:110px"/></el-form-item>
        <el-form-item><el-input v-model="r.p" placeholder="密码" style="width:100px"/></el-form-item>
        <el-form-item>
          <el-select v-model="r.role" style="width:90px">
            <el-option label="学生" value="student"/><el-option label="教师" value="teacher"/>
          </el-select>
        </el-form-item>
        <el-form-item><el-button @click="doRegister">注册</el-button></el-form-item>
      </el-form>
    </el-card>
  </div>
</template>
<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { auth } from '../api'
import { useUserStore } from '../store/user'
const u = ref(''), p = ref(''), loading = ref(false)
const r = ref({ u: '', p: '', role: 'student' })
const store = useUserStore()
const router = useRouter()
function fill(name, pass) { u.value = name; p.value = pass }
async function doLogin() {
  if (!u.value || !p.value) { ElMessage.warning('请输入用户名和密码'); return }
  loading.value = true
  try {
    const { data } = await auth.login(u.value, p.value)
    store.login(data, u.value)
    ElMessage.success('登录成功，欢迎 ' + u.value)
    router.push('/home')
  } catch (e) {
    ElMessage.error(e.response?.data?.message || '登录失败')
  } finally { loading.value = false }
}
async function doRegister() {
  try {
    await auth.register(r.value.u, r.value.p, r.value.role)
    ElMessage.success('注册成功，可以直接登录了')
    u.value = r.value.u; p.value = r.value.p
  } catch (e) {
    ElMessage.error(e.response?.data?.message || '注册失败')
  }
}
</script>
