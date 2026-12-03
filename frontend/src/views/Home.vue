<template>
  <div>
    <h2>首页概览</h2>
    <el-row :gutter="16">
      <el-col :span="6"><el-card><div class="num">{{ nums.questions }}</div><div class="label">题库题目</div></el-card></el-col>
      <el-col :span="6"><el-card><div class="num">{{ nums.categories }}</div><div class="label">题目分类</div></el-card></el-col>
      <el-col :span="6"><el-card><div class="num">{{ nums.papers }}</div><div class="label">试卷数量</div></el-card></el-col>
      <el-col :span="6"><el-card><div class="num">{{ nums.records }}</div><div class="label">考试记录</div></el-card></el-col>
    </el-row>

    <el-row :gutter="16" style="margin-top:16px">
      <el-col :span="14">
        <el-card>
          <template #header>系统功能</template>
          <el-row :gutter="12">
            <el-col :span="12" v-for="m in modules" :key="m.path" style="margin-bottom:12px">
              <el-card shadow="hover" style="cursor:pointer" @click="$router.push(m.path)">
                <el-icon :size="22" :style="{color:m.color,verticalAlign:'middle'}"><component :is="m.icon"/></el-icon>
                <span style="margin-left:10px;font-weight:bold">{{ m.title }}</span>
                <div style="color:#909399;font-size:12px;margin-top:6px">{{ m.desc }}</div>
              </el-card>
            </el-col>
          </el-row>
        </el-card>
      </el-col>
      <el-col :span="10">
        <el-card>
          <template #header>最近考试记录</template>
          <el-table :data="recent" size="small" :show-header="false">
            <el-table-column prop="paperId" label="试卷" width="70"/>
            <el-table-column prop="userId" label="考生" width="70"/>
            <el-table-column prop="score" label="得分" width="70"/>
            <el-table-column prop="submitTime" label="时间"/>
          </el-table>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>
<script setup>
import { ref, reactive, onMounted } from 'vue'
import { Document, Files, Collection, EditPen, Warning, DataAnalysis } from '@element-plus/icons-vue'
import { questionApi, categoryApi, paperApi, statApi } from '../api'
const nums = reactive({ questions: 0, categories: 0, papers: 0, records: 0 })
const recent = ref([])
const modules = [
  { path: '/questions', title: '题库管理', desc: '题目增删改查、Excel 批量导入、AI 出题', icon: Document, color: '#409EFF' },
  { path: '/categories', title: '分类管理', desc: '按知识点维护题目分类', icon: Files, color: '#67C23A' },
  { path: '/papers', title: '试卷管理', desc: '随机组卷、手工组卷、查看试卷题目', icon: Collection, color: '#E6A23C' },
  { path: '/exams', title: '考试作答', desc: '开始考试、在线答题、自动判卷出分', icon: EditPen, color: '#F56C6C' },
  { path: '/wrong', title: '错题本', desc: '自动收集答错题目，便于复习', icon: Warning, color: '#909399' },
  { path: '/stats', title: '统计导出', desc: '平均分、及格率统计与成绩导出', icon: DataAnalysis, color: '#409EFF' }
]
async function load() {
  try {
    const q = await questionApi.page(1, 1); nums.questions = q.data.total
    const c = await categoryApi.list(); nums.categories = c.data.length
    const p = await paperApi.list(); nums.papers = p.data.length
    const s = await statApi.count(); nums.records = s.data
    const r = await statApi.records(); recent.value = r.data.slice(0, 6)
  } catch (e) { /* 首页数字加载失败不阻断页面 */ }
}
onMounted(load)
</script>
<style scoped>
.num { font-size: 30px; font-weight: bold; color: #409EFF; text-align: center; }
.label { text-align: center; color: #909399; font-size: 13px; margin-top: 6px; }
</style>
