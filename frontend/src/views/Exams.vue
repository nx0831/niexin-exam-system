<template>
  <div>
    <h2>考试作答</h2>
    <el-space style="margin-bottom:12px">
      <el-input-number v-model="paperId" :min="1" label="试卷ID"/>
      <el-input-number v-model="userId" :min="1" label="考生ID"/>
      <el-button type="primary" @click="start">开始考试</el-button>
    </el-space>
    <div v-if="examId">考试 ID：{{ examId }}，请在时限内提交。</div>
    <el-table :data="rows" border style="margin-top:16px">
      <el-table-column prop="id" label="记录ID"/>
      <el-table-column prop="paperId" label="试卷ID"/>
      <el-table-column prop="score" label="得分"/>
      <el-table-column prop="status" label="状态"/>
    </el-table>
  </div>
</template>
<script setup>
import { ref, onMounted } from 'vue'
import { examApi } from '../api'
const paperId = ref(1), userId = ref(1), examId = ref(null), rows = ref([])
async function start() { examId.value = (await examApi.start(paperId.value, userId.value)).data }
async function load() { rows.value = (await examApi.page(1, 20)).data.records }
onMounted(load)
</script>
