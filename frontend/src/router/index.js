import { createRouter, createWebHistory } from 'vue-router'
import Login from '../views/Login.vue'
import Home from '../views/Home.vue'
import Questions from '../views/Questions.vue'
import Categories from '../views/Categories.vue'
import Papers from '../views/Papers.vue'
import Exams from '../views/Exams.vue'
import Stats from '../views/Stats.vue'
import WrongBook from '../views/WrongBook.vue'
const routes = [
  { path: '/', redirect: '/home' },
  { path: '/login', component: Login },
  { path: '/home', component: Home },
  { path: '/questions', component: Questions },
  { path: '/categories', component: Categories },
  { path: '/papers', component: Papers },
  { path: '/exams', component: Exams },
  { path: '/stats', component: Stats },
  { path: '/wrong', component: WrongBook }
]
export default createRouter({ history: createWebHistory(), routes })
