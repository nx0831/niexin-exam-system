<template>
  <div>
    <h2>分类管理</h2>
    <el-space style="margin-bottom:12px">
      <el-input v-model="name" placeholder="新分类名称" style="width:220px" @keyup.enter="add"/>
      <el-button type="primary" @click="add">新增分类</el-button>
      <el-button @click="load">刷新</el-button>
    </el-space>
    <el-table :data="rows" border size="small" style="max-width:600px">
      <el-table-column prop="id" label="ID" width="80"/>
      <el-table-column prop="name" label="分类名称"/>
      <el-table-column label="操作" width="160">
        <template #default="{row}">
          <el-button size="small" @click="rename(row)">改名</el-button>
          <el-button size="small" type="danger" @click="del(row.id)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>
<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { categoryApi } from '../api'
const rows = ref([]), name = ref('')
async function load() {
  try { rows.value = (await categoryApi.list()).data } catch (e) { ElMessage.error('加载失败') }
}
async function add() {
  if (!name.value) { ElMessage.warning('请输入分类名称'); return }
  try {
    await categoryApi.add(name.value)
    ElMessage.success('已新增'); name.value = ''; load()
  } catch (e) { ElMessage.error(e.response?.data?.message || '新增失败') }
}
async function rename(row) {
  try {
    const { value } = await ElMessageBox.prompt('输入新的分类名称', '修改分类', {
      inputValue: row.name, confirmButtonText: '确定', cancelButtonText: '取消'
    })
    await categoryApi.rename(row.id, value)
    ElMessage.success('已修改'); load()
  } catch (e) {
    if (e !== 'cancel' && e !== 'close') ElMessage.error(e.response?.data?.message || '修改失败')
  }
}
async function del(id) {
  try {
    await ElMessageBox.confirm('确定删除这个分类吗？', '提示', { type: 'warning' })
    await categoryApi.remove(id); ElMessage.success('已删除'); load()
  } catch (e) {
    if (e !== 'cancel' && e !== 'close') ElMessage.error(e.response?.data?.message || '删除失败')
  }
}
onMounted(load)
</script>
