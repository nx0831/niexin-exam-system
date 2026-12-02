import { createRouter, createWebHistory } from 'vue-router'
import Login from '../views/Login.vue'
import Questions from '../views/Questions.vue'
import Exams from '../views/Exams.vue'
import Stats from '../views/Stats.vue'
const routes = [
  { path: '/', redirect: '/questions' },
  { path: '/login', component: Login },
  { path: '/questions', component: Questions },
  { path: '/exams', component: Exams },
  { path: '/stats', component: Stats }
]
export default createRouter({ history: createWebHistory(), routes })
