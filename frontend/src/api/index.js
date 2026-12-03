import axios from 'axios'
const http = axios.create({ baseURL: '/api', timeout: 15000 })
http.interceptors.request.use(cfg => {
  const token = localStorage.getItem('token')
  if (token) cfg.headers.Authorization = token
  return cfg
})
export default http

// 登录注册
export const auth = {
  login: (u, p) => http.post('/auth/login', null, { params: { username: u, password: p } }),
  register: (u, p, role) => http.post('/auth/register', null, { params: { username: u, password: p, role } }),
  me: () => http.get('/auth/me')
}

// 题目
export const questionApi = {
  list: () => http.get('/questions'),
  page: (current, size) => http.get('/questions/page', { params: { current, size } }),
  get: id => http.get('/questions/' + id),
  query: (type, categoryId) => http.get('/questions/query', { params: { type, categoryId } }),
  add: q => http.post('/questions', q),
  update: (id, q) => http.put('/questions/' + id, q),
  remove: id => http.delete('/questions/' + id),
  importExcel: file => {
    const f = new FormData()
    f.append('file', file)
    return http.post('/questions/import', f)
  },
  aiDraft: (type, keyword, count) => http.post('/questions/ai-draft', null, { params: { type, keyword, count } })
}

// 分类
export const categoryApi = {
  list: () => http.get('/categories'),
  add: name => http.post('/categories', null, { params: { name } }),
  rename: (id, name) => http.put('/categories/' + id, null, { params: { name } }),
  remove: id => http.delete('/categories/' + id)
}

// 试卷
export const paperApi = {
  list: () => http.get('/papers'),
  get: id => http.get('/papers/' + id),
  questions: id => http.get('/papers/' + id + '/questions'),
  generate: (name, typeCount) => http.post('/papers/generate', typeCount, { params: { name } }),
  manual: (name, ids) => http.post('/papers/manual', ids, { params: { name } }),
  verify: (id, expected) => http.get('/papers/' + id + '/verify', { params: { expected } }),
  remove: id => http.delete('/papers/' + id)
}

// 考试
export const examApi = {
  start: (paperId, userId) => http.post('/exams/start', null, { params: { paperId, userId } }),
  submit: (id, answers) => http.post('/exams/' + id + '/submit', answers),
  get: id => http.get('/exams/' + id),
  record: id => http.get('/exams/records/' + id),
  answers: recordId => http.get('/exams/records/' + recordId + '/answers'),
  page: (current, size) => http.get('/exams/page', { params: { current, size } })
}

// 统计
export const statApi = {
  aggregate: paperId => http.get('/stats/aggregate', { params: { paperId } }),
  records: () => http.get('/stats/records'),
  byUser: userId => http.get('/stats/records/user', { params: { userId } }),
  count: () => http.get('/stats/count'),
  exportUrl: '/api/stats/export'
}

// 错题本
export const wrongApi = {
  list: userId => http.get('/wrong-questions', { params: { userId } })
}
