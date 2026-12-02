<template>
  <div>
    <h2>题库管理</h2>
    <el-space style="margin-bottom:12px">
      <el-button type="primary" @click="dialog=true">新增题目</el-button>
      <el-upload :show-file-list="false" accept=".xlsx" :http-request="upload">
        <el-button>Excel 导入</el-button>
      </el-upload>
      <el-button @click="load">刷新</el-button>
    </el-space>
    <el-table :data="rows" border style="width:100%">
      <el-table-column prop="id" label="ID" width="80"/>
      <el-table-column prop="content" label="题干"/>
      <el-table-column prop="type" label="题型" width="100"/>
      <el-table-column prop="score" label="分值" width="90"/>
      <el-table-column label="操作" width="160">
        <template #default="{row}">
          <el-button size="small" @click="edit(row)">改</el-button>
          <el-button size="small" type="danger" @click="del(row.id)">删</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-dialog v-model="dialog" title="题目">
      <el-form label-width="70px">
        <el-form-item label="题干"><el-input v-model="form.content"/></el-form-item>
        <el-form-item label="题型"><el-select v-model="form.type"><el-option label="单选" value="SINGLE"/><el-option label="多选" value="MULTI"/><el-option label="主观" value="subjective"/></el-select></el-form-item>
        <el-form-item label="答案"><el-input v-model="form.answer"/></el-form-item>
      </el-form>
      <template #footer><el-button @click="dialog=false">取消</el-button><el-button type="primary" @click="save">保存</el-button></template>
    </el-dialog>
  </div>
</template>
<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { questionApi } from '../api'
const rows = ref([]), dialog = ref(false), form = ref({ content:'', type:'SINGLE', answer:'' })
async function load() { rows.value = (await questionApi.list()).data }
async function save() { await questionApi.add(form.value); dialog.value=false; load(); ElMessage.success('已保存') }
async function del(id) { await questionApi.remove(id); load(); ElMessage.success('已删除') }
function edit(row) { form.value = { ...row }; dialog.value = true }
async function upload({ file }) { await questionApi.importExcel(file); load(); ElMessage.success('导入完成') }
onMounted(load)
</script>
