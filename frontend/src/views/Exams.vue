<template>
  <div>
    <h2>考试作答</h2>

    <!-- 第一步：开考前 -->
    <el-card v-if="!examId">
      <template #header>开始一场考试</template>
      <el-form label-width="100px" style="max-width:520px">
        <el-form-item label="选择试卷">
          <el-select v-model="paperId" placeholder="请选择试卷" style="width:100%">
            <el-option v-for="p in papers" :key="p.id" :label="p.name + '（' + p.totalScore + '分 / ' + p.durationMinutes + '分钟）'" :value="p.id"/>
          </el-select>
        </el-form-item>
        <el-form-item label="考生">
          <el-select v-model="userId" placeholder="请选择考生" style="width:100%" filterable>
            <el-option v-for="u in users" :key="u.id" :label="u.username + '（' + u.role + '）'" :value="u.id"/>
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="startExam" :loading="loading">开始考试</el-button>
          <span style="margin-left:12px;color:#909399;font-size:12px">同一考生对同一试卷只能开考一次</span>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 第二步：答题中 -->
    <el-card v-if="examId && !result">
      <template #header>
        <span>答题中　试卷：{{ currentPaper.name }}</span>
        <span style="float:right;color:#f56c6c;font-weight:bold">剩余时间：{{ countdown }}</span>
      </template>
      <div v-for="(q, i) in questions" :key="q.id" style="padding:12px 0;border-bottom:1px solid #ebeef5">
        <div style="font-weight:bold;margin-bottom:8px">
          第 {{ i + 1 }} 题　<el-tag size="small">{{ typeName(q.type) }}</el-tag>　（{{ q.score }} 分）
        </div>
        <div style="margin-bottom:10px">{{ q.content }}</div>
        <el-radio-group v-if="q.type === 'SINGLE'" v-model="answers[q.id]">
          <el-radio label="A">A</el-radio><el-radio label="B">B</el-radio>
          <el-radio label="C">C</el-radio><el-radio label="D">D</el-radio>
        </el-radio-group>
        <el-checkbox-group v-else-if="q.type === 'MULTI'" v-model="multiAnswers[q.id]">
          <el-checkbox label="A">A</el-checkbox><el-checkbox label="B">B</el-checkbox>
          <el-checkbox label="C">C</el-checkbox><el-checkbox label="D">D</el-checkbox>
        </el-checkbox-group>
        <el-input v-else v-model="answers[q.id]" type="textarea" :rows="2" placeholder="请输入你的答案"/>
      </div>
      <div style="margin-top:20px;text-align:center">
        <el-button type="danger" size="large" @click="submitExam" :loading="loading">交 卷</el-button>
      </div>
    </el-card>

    <!-- 第三步：交卷结果 -->
    <el-card v-if="result">
      <template #header>交卷结果</template>
      <div style="text-align:center;padding:16px 0">
        <div style="color:#909399">本次得分</div>
        <div style="font-size:46px;font-weight:bold;color:#409EFF">{{ result.score }}</div>
        <div style="color:#909399">考试编号 {{ examId }}　·　{{ result.status }}</div>
      </div>
      <el-table :data="detail" border size="small">
        <el-table-column prop="questionId" label="题目ID" width="80"/>
        <el-table-column prop="content" label="题干" show-overflow-tooltip/>
        <el-table-column prop="mine" label="我的答案" width="100"/>
        <el-table-column prop="correct" label="正确答案" width="100"/>
        <el-table-column prop="score" label="得分" width="80"/>
        <el-table-column label="结果" width="80">
          <template #default="{row}">
            <el-tag :type="Number(row.score) > 0 ? 'success' : 'danger'" size="small">
              {{ Number(row.score) > 0 ? '正确' : '错误' }}
            </el-tag>
          </template>
        </el-table-column>
      </el-table>
      <div style="margin-top:16px;text-align:center">
        <el-button @click="reset">再考一场</el-button>
        <el-button type="primary" @click="$router.push('/wrong')">查看错题本</el-button>
      </div>
    </el-card>

    <el-card style="margin-top:16px">
      <template #header>考试记录</template>
      <el-table :data="records" border size="small">
        <el-table-column prop="id" label="记录ID" width="90"/>
        <el-table-column prop="paperId" label="试卷ID" width="90"/>
        <el-table-column prop="userId" label="考生ID" width="90"/>
        <el-table-column prop="score" label="得分" width="90"/>
        <el-table-column prop="submitTime" label="交卷时间"/>
        <el-table-column prop="status" label="状态" width="100"/>
        <el-table-column label="操作" width="100">
          <template #default="{row}">
            <el-button size="small" @click="viewDetail(row)">看明细</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>
<script setup>
import { ref, reactive, computed, onMounted, onUnmounted } from 'vue'
import { ElMessage } from 'element-plus'
import { examApi, paperApi, questionApi } from '../api'
import { useUserStore } from '../store/user'
const store = useUserStore()
const papers = ref([]), users = ref([]), records = ref([])
const paperId = ref(null), userId = ref(null), examId = ref(null)
const currentPaper = ref({}), questions = ref([]), answers = reactive({}), multiAnswers = reactive({})
const result = ref(null), detail = ref([]), loading = ref(false)
const remain = ref(0), timer = ref(null)

const countdown = computed(() => {
  const m = Math.floor(remain.value / 60), s = remain.value % 60
  return String(m).padStart(2, '0') + ':' + String(s).padStart(2, '0')
})
function typeName(t) { return { SINGLE: '单选', MULTI: '多选', subjective: '主观' }[t] || t }

async function loadBase() {
  try {
    papers.value = (await paperApi.list()).data
    // 考生列表：从考试记录里去重，保证下拉框里都是真实存在的用户
    const recs = (await examApi.page(1, 200)).data.records
    const map = {}
    recs.forEach(r => { if (!map[r.userId]) map[r.userId] = { id: r.userId, username: '考生' + r.userId, role: 'student' } })
    users.value = Object.values(map)
    if (store.userId) users.value.unshift({ id: store.userId, username: store.username || '我', role: store.role })
    if (!userId.value && users.value.length) userId.value = users.value[0].id
    if (!paperId.value && papers.value.length) paperId.value = papers.value[0].id
    records.value = (await examApi.page(1, 20)).data.records
  } catch (e) { ElMessage.error('基础数据加载失败') }
}
async function startExam() {
  if (!paperId.value || !userId.value) { ElMessage.warning('请选择试卷和考生'); return }
  loading.value = true
  try {
    examId.value = (await examApi.start(paperId.value, userId.value)).data
    currentPaper.value = (await paperApi.get(paperId.value)).data || {}
    const pq = (await paperApi.questions(paperId.value)).data
    const qs = []
    for (const item of pq) {
      try {
        const q = (await questionApi.get(item.questionId)).data
        qs.push({ id: q.id, content: q.content, type: q.type, score: item.scoreSnapshot })
      } catch (e) { /* 跳过已删除题目 */ }
    }
    questions.value = qs
    Object.keys(answers).forEach(k => delete answers[k])
    Object.keys(multiAnswers).forEach(k => delete multiAnswers[k])
    remain.value = (currentPaper.value.durationMinutes || 60) * 60
    clearInterval(timer.value)
    timer.value = setInterval(() => { if (remain.value > 0) remain.value-- }, 1000)
    ElMessage.success('考试开始，共 ' + qs.length + ' 题')
    result.value = null
  } catch (e) {
    ElMessage.error(e.response?.data?.message || '开考失败')
  } finally { loading.value = false }
}
async function submitExam() {
  loading.value = true
  try {
    const payload = {}
    questions.value.forEach(q => {
      if (q.type === 'MULTI') payload[q.id] = (multiAnswers[q.id] || []).join('')
      else payload[q.id] = answers[q.id] || ''
    })
    const score = (await examApi.submit(examId.value, payload)).data
    clearInterval(timer.value)
    ElMessage.success('交卷成功')
    result.value = { score: score, status: remain.value > 0 ? '已提交' : '超时提交' }
    records.value = (await examApi.page(1, 20)).data.records
  } catch (e) { ElMessage.error(e.response?.data?.message || '交卷失败') }
  finally { loading.value = false }
}
async function viewDetail(row) {
  try {
    const ans = (await examApi.answers(row.id)).data
    const qs = []
    for (const a of ans) {
      try { qs.push((await questionApi.get(a.questionId)).data) } catch (e) { qs.push({}) }
    }
    detail.value = ans.map((a, i) => ({
      questionId: a.questionId, content: qs[i].content || '',
      mine: a.answer || '（空）', correct: qs[i].answer || '', score: a.score
    }))
    examId.value = row.examId || row.id
    result.value = { score: row.score, status: row.status }
  } catch (e) { ElMessage.error('明细加载失败') }
}
function reset() {
  examId.value = null; result.value = null; detail.value = []
  clearInterval(timer.value)
  loadBase()
}
onMounted(loadBase)
onUnmounted(() => clearInterval(timer.value))
</script>
