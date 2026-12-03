import axios from 'axios'
const http = axios.create({ baseURL: '/api', timeout: 10000 })
http.interceptors.request.use(cfg => {
  const token = localStorage.getItem('token')
  if (token) cfg.headers.Authorization = token
  return cfg
})
export default http
export const auth = {
  login: (u, p) => http.post('/auth/login', null, { params: { username: u, password: p } }),
  register: (u, p, role) => http.post('/auth/register', null, { params: { username: u, password: p, role } })
}
export const questionApi = {
  list: () => http.get('/questions'),
  page: (current, size) => http.get('/questions/page', { params: { current, size } }),
  add: q => http.post('/questions', q),
  update: (id, q) => http.put(`/questions/${id}`, q),
  remove: id => http.delete(`/questions/${id}`),
  importExcel: file => { const f = new FormData(); f.append('file', file); return http.post('/questions/import', f) }
}
export const examApi = {
  start: (paperId, userId) => http.post('/exams/start', null, { params: { paperId, userId } }),
  submit: (id, answers) => http.post(`/exams/${id}/submit`, answers),
  page: (current, size) => http.get('/exams/page', { params: { current, size } })
}
export const statApi = {
  aggregate: paperId => http.get('/stats/aggregate', { params: { paperId } }),
  exportUrl: '/api/stats/export'
}
export const wrongApi = {
  list: userId => http.get('/wrong-questions', { params: { userId } })
}
