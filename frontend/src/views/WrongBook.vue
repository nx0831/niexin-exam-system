<template>
  <div>
    <h2>错题本</h2>
    <el-space style="margin-bottom:12px">
      <el-select v-model="userId" placeholder="选择考生" style="width:220px" filterable>
        <el-option v-for="u in users" :key="u.id" :label="u.username" :value="u.id"/>
      </el-select>
      <el-button type="primary" @click="load">查看错题</el-button>
      <el-tag type="info">共 {{ rows.length }} 道错题</el-tag>
    </el-space>
    <el-table :data="rows" border size="small" v-loading="loading">
      <el-table-column prop="questionId" label="题目ID" width="90"/>
      <el-table-column prop="content" label="题干" show-overflow-tooltip/>
      <el-table-column prop="answer" label="我的答案" width="100"/>
      <el-table-column prop="correctAnswer" label="正确答案" width="100"/>
      <el-table-column prop="wrongTime" label="答错时间"/>
    </el-table>
  </div>
</template>
<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { wrongApi, questionApi, examApi } from '../api'
import { useUserStore } from '../store/user'
const store = useUserStore()
const rows = ref([]), users = ref([]), loading = ref(false)
const userId = ref(null)
async function load() {
  if (!userId.value) { ElMessage.warning('请选择考生'); return }
  loading.value = true
  try {
    const list = (await wrongApi.list(userId.value)).data
    const result = []
    for (const w of list) {
      let content = ''
      try { content = (await questionApi.get(w.questionId)).data.content || '' } catch (e) {}
      result.push({ ...w, content })
    }
    rows.value = result
  } catch (e) { ElMessage.error('加载失败') }
  finally { loading.value = false }
}
onMounted(async () => {
  try {
    const recs = (await examApi.page(1, 200)).data.records
    const map = {}
    recs.forEach(r => { if (!map[r.userId]) map[r.userId] = { id: r.userId, username: '考生' + r.userId } })
    users.value = Object.values(map)
    if (store.userId) users.value.unshift({ id: store.userId, username: store.username || '我' })
    userId.value = store.userId || (users.value[0] && users.value[0].id)
    if (userId.value) load()
  } catch (e) {}
})
</script>
