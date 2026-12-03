<template>
  <div>
    <h2>统计与导出</h2>
    <el-space style="margin-bottom:12px">
      <el-select v-model="paperId" placeholder="全部试卷" clearable style="width:160px">
        <el-option v-for="p in papers" :key="p.id" :label="p.name" :value="p.id"/>
      </el-select>
      <el-button type="primary" @click="load">刷新统计</el-button>
      <el-button type="success" @click="exportXls">导出成绩 Excel</el-button>
      <el-tag>共 {{ total }} 条考试记录</el-tag>
    </el-space>

    <el-row :gutter="16">
      <el-col :span="16">
        <el-card>
          <template #header>各试卷成绩对比（平均分）</template>
          <div v-for="r in rows.slice(0, 10)" :key="r.paperId" class="bar-row">
            <span class="bar-label">试卷{{ r.paperId }}</span>
            <div class="bar-track">
              <div class="bar-fill" :style="{width: barWidth(r.avg)}"></div>
            </div>
            <span class="bar-value">{{ r.avg }}</span>
          </div>
          <div v-if="!rows.length" style="color:#909399;text-align:center;padding:20px">暂无统计数据</div>
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card>
          <template #header>总体概况</template>
          <div class="stat-line"><span>参考人次</span><b>{{ sumCount }}</b></div>
          <div class="stat-line"><span>最高平均分</span><b>{{ maxAvg }}</b></div>
          <div class="stat-line"><span>平均及格率</span><b>{{ avgPass }}%</b></div>
        </el-card>
      </el-col>
    </el-row>

    <el-card style="margin-top:16px">
      <template #header>按试卷聚合明细</template>
      <el-table :data="rows" border size="small">
        <el-table-column prop="paperId" label="试卷ID" width="100"/>
        <el-table-column prop="count" label="参考人数" width="100"/>
        <el-table-column prop="avg" label="平均分" width="100"/>
        <el-table-column prop="max" label="最高分" width="100"/>
        <el-table-column prop="min" label="最低分" width="100"/>
        <el-table-column prop="passRate" label="及格率%" width="110"/>
      </el-table>
    </el-card>

    <el-card style="margin-top:16px">
      <template #header>考试记录明细</template>
      <el-table :data="records" border size="small" max-height="360">
        <el-table-column prop="id" label="记录ID" width="90"/>
        <el-table-column prop="examId" label="考试ID" width="90"/>
        <el-table-column prop="paperId" label="试卷ID" width="90"/>
        <el-table-column prop="userId" label="考生ID" width="90"/>
        <el-table-column prop="score" label="得分" width="90"/>
        <el-table-column prop="submitTime" label="交卷时间"/>
        <el-table-column prop="status" label="状态" width="100"/>
      </el-table>
    </el-card>
  </div>
</template>
<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import http, { statApi, paperApi } from '../api'
const rows = ref([]), records = ref([]), papers = ref([]), paperId = ref(null), total = ref(0)
async function load() {
  try {
    rows.value = (await statApi.aggregate(paperId.value || null)).data
    records.value = (await statApi.records()).data
    total.value = records.value.length
  } catch (e) { ElMessage.error('统计加载失败') }
}
async function exportXls() {
  try {
    const res = await http.get(statApi.exportUrl, { params: { paperId: paperId.value || undefined }, responseType: 'blob' })
    const url = window.URL.createObjectURL(new Blob([res.data]))
    const a = document.createElement('a')
    a.href = url; a.download = '成绩导出.xlsx'; a.click()
    window.URL.revokeObjectURL(url)
    ElMessage.success('导出成功')
  } catch (e) { ElMessage.error('导出失败，请确认已用教师账号登录') }
}
const sumCount = computed(() => rows.value.reduce((s, r) => s + Number(r.count || 0), 0))
const maxAvg = computed(() => rows.value.length ? Math.max(...rows.value.map(r => Number(r.avg || 0))).toFixed(2) : '0')
const avgPass = computed(() => rows.value.length
  ? (rows.value.reduce((s, r) => s + Number(r.passRate || 0), 0) / rows.value.length).toFixed(1) : '0')
function barWidth(avg) { return Math.min(100, Number(avg || 0)) + '%' }
onMounted(async () => {
  try { papers.value = (await paperApi.list()).data } catch (e) {}
  load()
})
</script>
<style scoped>
.bar-row { display:flex; align-items:center; margin-bottom:10px; }
.bar-label { width:64px; font-size:13px; color:#606266; }
.bar-track { flex:1; height:16px; background:#f0f2f5; border-radius:8px; overflow:hidden; }
.bar-fill { height:100%; background:linear-gradient(90deg,#409EFF,#67C23A); }
.bar-value { width:56px; text-align:right; font-size:13px; color:#606266; }
.stat-line { display:flex; justify-content:space-between; padding:10px 0; border-bottom:1px solid #ebeef5; color:#606266; }
.stat-line b { color:#409EFF; font-size:18px; }
</style>
