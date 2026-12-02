<template>
  <div>
    <h2>统计与导出</h2>
    <el-button type="primary" @click="load">刷新统计</el-button>
    <el-button @click="exportXls">导出成绩</el-button>
    <el-table :data="rows" border style="margin-top:12px">
      <el-table-column prop="paperId" label="试卷ID"/>
      <el-table-column prop="count" label="参考人数"/>
      <el-table-column prop="avg" label="平均分"/>
      <el-table-column prop="max" label="最高分"/>
      <el-table-column prop="min" label="最低分"/>
      <el-table-column prop="passRate" label="及格率%"/>
    </el-table>
  </div>
</template>
<script setup>
import { ref, onMounted } from 'vue'
import { statApi } from '../api'
const rows = ref([])
async function load() { rows.value = (await statApi.aggregate()).data }
function exportXls() { window.location.href = statApi.exportUrl }
onMounted(load)
</script>
