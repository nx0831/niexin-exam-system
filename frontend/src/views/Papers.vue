<template>
  <div>
    <h2>试卷管理</h2>
    <el-space style="margin-bottom:12px">
      <el-button type="primary" @click="genDialog=true">随机组卷</el-button>
      <el-button @click="openManual">手工组卷</el-button>
      <el-button @click="load">刷新</el-button>
    </el-space>

    <el-table :data="rows" border size="small" v-loading="loading">
      <el-table-column prop="id" label="ID" width="80"/>
      <el-table-column prop="name" label="试卷名称"/>
      <el-table-column prop="totalScore" label="总分" width="90"/>
      <el-table-column prop="durationMinutes" label="时长(分)" width="90"/>
      <el-table-column label="操作" width="220">
        <template #default="{row}">
          <el-button size="small" @click="view(row)">查看题目</el-button>
          <el-button size="small" type="danger" @click="del(row.id)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination style="margin-top:14px;justify-content:flex-end" background layout="total,prev,pager,next"
                   :total="total" v-model:current-page="current" v-model:page-size="size" @current-change="load"/>

    <el-dialog v-model="genDialog" title="随机组卷（按题型数量）" width="480px">
      <el-form label-width="110px">
        <el-form-item label="试卷名称"><el-input v-model="gen.name" placeholder="如：期末测验卷"/></el-form-item>
        <el-form-item label="单选题数量"><el-input-number v-model="gen.SINGLE" :min="0" :max="50"/></el-form-item>
        <el-form-item label="多选题数量"><el-input-number v-model="gen.MULTI" :min="0" :max="50"/></el-form-item>
        <el-form-item label="主观题数量"><el-input-number v-model="gen.subjective" :min="0" :max="50"/></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="genDialog=false">取消</el-button>
        <el-button type="primary" @click="doGenerate">生成试卷</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="manualDialog" title="手工组卷（勾选题目）" width="720px">
      <el-form label-width="90px">
        <el-form-item label="试卷名称"><el-input v-model="manualName" placeholder="如：我的练习卷"/></el-form-item>
      </el-form>
      <el-table :data="candidates" border size="small" height="360" @selection-change="sel => selected = sel">
        <el-table-column type="selection" width="45"/>
        <el-table-column prop="id" label="ID" width="70"/>
        <el-table-column prop="content" label="题干" show-overflow-tooltip/>
        <el-table-column prop="type" label="题型" width="90"/>
        <el-table-column prop="score" label="分值" width="70"/>
      </el-table>
      <template #footer>
        <el-button @click="manualDialog=false">取消</el-button>
        <el-button type="primary" @click="doManual">生成试卷（{{ selected.length }} 题）</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="viewDialog" :title="'试卷题目 - ' + viewName" width="760px">
      <el-table :data="viewRows" border size="small" max-height="480">
        <el-table-column prop="questionId" label="题目ID" width="80"/>
        <el-table-column prop="content" label="题干"/>
        <el-table-column prop="type" label="题型" width="90"/>
        <el-table-column prop="scoreSnapshot" label="分值" width="70"/>
      </el-table>
    </el-dialog>
  </div>
</template>
<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { paperApi, questionApi } from '../api'
const rows = ref([]), total = ref(0), current = ref(1), size = ref(10), loading = ref(false)
const genDialog = ref(false), gen = reactive({ name: '', SINGLE: 5, MULTI: 2, subjective: 1 })
const manualDialog = ref(false), manualName = ref(''), candidates = ref([]), selected = ref([])
const viewDialog = ref(false), viewName = ref(''), viewRows = ref([])

async function load() {
  loading.value = true
  try {
    const res = await paperApi.list()
    rows.value = res.data; total.value = res.data.length
  } catch (e) { ElMessage.error('加载失败') }
  finally { loading.value = false }
}
async function doGenerate() {
  if (!gen.name) { ElMessage.warning('请输入试卷名称'); return }
  try {
    const typeCount = { SINGLE: gen.SINGLE, MULTI: gen.MULTI, subjective: gen.subjective }
    await paperApi.generate(gen.name, typeCount)
    ElMessage.success('组卷成功'); genDialog.value = false; load()
  } catch (e) { ElMessage.error(e.response?.data?.message || '组卷失败') }
}
async function openManual() {
  candidates.value = (await questionApi.page(1, 50)).data.records
  manualDialog.value = true
}
async function doManual() {
  if (!manualName.value) { ElMessage.warning('请输入试卷名称'); return }
  if (!selected.value.length) { ElMessage.warning('请至少选择一道题'); return }
  try {
    await paperApi.manual(manualName.value, selected.value.map(q => q.id))
    ElMessage.success('手工组卷成功'); manualDialog.value = false; load()
  } catch (e) { ElMessage.error(e.response?.data?.message || '组卷失败') }
}
async function view(row) {
  viewName.value = row.name
  const pq = (await paperApi.questions(row.id)).data
  const questions = []
  for (const item of pq) {
    try {
      const q = (await questionApi.get(item.questionId)).data
      questions.push({ questionId: item.questionId, content: q.content, type: q.type, scoreSnapshot: item.scoreSnapshot })
    } catch (e) { /* 题目可能已被删除，跳过 */ }
  }
  viewRows.value = questions
  viewDialog.value = true
}
async function del(id) {
  try { await paperApi.remove(id); ElMessage.success('已删除'); load() }
  catch (e) { ElMessage.error(e.response?.data?.message || '删除失败') }
}
onMounted(load)
</script>
