<template>
  <div>
    <h2>题库管理</h2>
    <el-space style="margin-bottom:12px" wrap>
      <el-select v-model="filter.type" placeholder="全部题型" clearable style="width:130px">
        <el-option label="单选题" value="SINGLE"/>
        <el-option label="多选题" value="MULTI"/>
        <el-option label="主观题" value="subjective"/>
      </el-select>
      <el-select v-model="filter.categoryId" placeholder="全部分类" clearable style="width:150px">
        <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id"/>
      </el-select>
      <el-button type="primary" @click="load">查询</el-button>
      <el-button type="success" @click="openAdd">新增题目</el-button>
      <el-upload :show-file-list="false" accept=".xlsx" :http-request="upload">
        <el-button>Excel 导入</el-button>
      </el-upload>
      <el-button @click="openAi">AI 出草稿</el-button>
    </el-space>

    <el-table :data="rows" border v-loading="loading" size="small">
      <el-table-column prop="id" label="ID" width="80"/>
      <el-table-column prop="content" label="题干" show-overflow-tooltip/>
      <el-table-column prop="type" label="题型" width="100">
        <template #default="{row}">{{ typeName(row.type) }}</template>
      </el-table-column>
      <el-table-column prop="answer" label="答案" width="90" show-overflow-tooltip/>
      <el-table-column prop="score" label="分值" width="80"/>
      <el-table-column label="操作" width="150">
        <template #default="{row}">
          <el-button size="small" @click="edit(row)">改</el-button>
          <el-button size="small" type="danger" @click="del(row.id)">删</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination style="margin-top:14px;justify-content:flex-end" background layout="total,prev,pager,next,jumper"
                   :total="total" v-model:current-page="current" v-model:page-size="size" @current-change="load"/>

    <el-dialog v-model="dialog" :title="editing?'修改题目':'新增题目'" width="520px">
      <el-form label-width="80px">
        <el-form-item label="题干"><el-input v-model="form.content" type="textarea" :rows="2"/></el-form-item>
        <el-form-item label="题型">
          <el-select v-model="form.type">
            <el-option label="单选题" value="SINGLE"/>
            <el-option label="多选题" value="MULTI"/>
            <el-option label="主观题" value="subjective"/>
          </el-select>
        </el-form-item>
        <el-form-item label="分类">
          <el-select v-model="form.categoryId" clearable>
            <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id"/>
          </el-select>
        </el-form-item>
        <el-form-item label="答案"><el-input v-model="form.answer"/></el-form-item>
        <el-form-item label="分值"><el-input-number v-model="form.score" :min="0" :precision="2" :step="1"/></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog=false">取消</el-button>
        <el-button type="primary" @click="save">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="aiDialog" title="AI 出草稿（生成后不直接入库，可挑选再保存）" width="620px">
      <el-space style="margin-bottom:12px">
        <el-select v-model="ai.type" placeholder="题型" style="width:120px">
          <el-option label="单选题" value="SINGLE"/>
          <el-option label="多选题" value="MULTI"/>
          <el-option label="主观题" value="subjective"/>
        </el-select>
        <el-input v-model="ai.keyword" placeholder="关键词，如：Java" style="width:180px"/>
        <el-input-number v-model="ai.count" :min="1" :max="20" style="width:120px"/>
        <el-button type="primary" @click="genAi">生成草稿</el-button>
      </el-space>
      <el-table :data="drafts" border size="small" max-height="340">
        <el-table-column prop="content" label="题干"/>
        <el-table-column prop="type" label="题型" width="90"/>
        <el-table-column prop="answer" label="答案" width="90"/>
        <el-table-column label="操作" width="80">
          <template #default="{row}">
            <el-button size="small" type="primary" @click="saveDraft(row)">采用</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-dialog>
  </div>
</template>
<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { questionApi, categoryApi } from '../api'
const rows = ref([]), categories = ref([]), total = ref(0)
const current = ref(1), size = ref(10), loading = ref(false)
const filter = reactive({ type: '', categoryId: null })
const dialog = ref(false), editing = ref(false)
const form = ref({ content: '', type: 'SINGLE', categoryId: null, answer: '', score: 1 })
const aiDialog = ref(false), drafts = ref([])
const ai = reactive({ type: 'SINGLE', keyword: '', count: 5 })

function typeName(t) { return { SINGLE: '单选', MULTI: '多选', subjective: '主观' }[t] || t }

async function load() {
  loading.value = true
  try {
    let res
    if (filter.type || filter.categoryId) {
      res = await questionApi.query(filter.type || null, filter.categoryId || null)
      rows.value = res.data; total.value = res.data.length
    } else {
      res = await questionApi.page(current.value, size.value)
      rows.value = res.data.records; total.value = res.data.total
    }
  } catch (e) { ElMessage.error(e.response?.data?.message || '加载失败') }
  finally { loading.value = false }
}
async function loadCategories() {
  try { categories.value = (await categoryApi.list()).data } catch (e) {}
}
function openAdd() {
  editing.value = false
  form.value = { content: '', type: 'SINGLE', categoryId: null, answer: '', score: 1 }
  dialog.value = true
}
function edit(row) { editing.value = true; form.value = { ...row }; dialog.value = true }
async function save() {
  try {
    if (editing.value) await questionApi.update(form.value.id, form.value)
    else await questionApi.add(form.value)
    dialog.value = false; ElMessage.success('已保存'); load()
  } catch (e) { ElMessage.error(e.response?.data?.message || '保存失败') }
}
async function del(id) {
  try { await questionApi.remove(id); ElMessage.success('已删除'); load() }
  catch (e) { ElMessage.error(e.response?.data?.message || '删除失败') }
}
async function upload({ file }) {
  try {
    const res = await questionApi.importExcel(file)
    ElMessage.success('导入完成：成功 ' + (res.data.success || 0) + ' 条')
    load()
  } catch (e) { ElMessage.error(e.response?.data?.message || '导入失败') }
}
function openAi() { aiDialog.value = true }
async function genAi() {
  try {
    const res = await questionApi.aiDraft(ai.type, ai.keyword, ai.count)
    drafts.value = res.data
    ElMessage.success('生成了 ' + drafts.value.length + ' 条草稿')
  } catch (e) { ElMessage.error(e.response?.data?.message || '生成失败') }
}
async function saveDraft(row) {
  try {
    await questionApi.add(row)
    ElMessage.success('已采用并入题库'); load()
  } catch (e) { ElMessage.error(e.response?.data?.message || '保存失败') }
}
onMounted(() => { load(); loadCategories() })
</script>
