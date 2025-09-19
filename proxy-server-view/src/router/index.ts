import {createRouter, createWebHashHistory, createWebHistory} from 'vue-router'
import HomeView from '../views/HomeView.vue'
import ManageView from '../views/ManageView.vue'
import {loginStore} from "@/stores/loginStore";

const router = createRouter({
  history: createWebHashHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/',
      name: 'home',
      component: HomeView,
    },
    {
      path: '/manage',
      name: 'manage',
      component: ManageView,
      beforeEnter: async (to, from, next) => {
        const isLogin = await loginStore();
        if (!isLogin.getIsLoggedIn) { // isAuthenticated()是一个假设的函数，用于检查用户是否已认证
          next({ name: 'home' }); // 未认证时重定向到登录页面
        } else {
          next(); // 确认一切正常，则继续执行路由跳转
        }
      }
    },
  ],
})

export default router
