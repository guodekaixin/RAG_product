import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

import Login from '@/views/Login.vue'
import FrontLayout from '@/layouts/FrontLayout.vue'
import AdminLayout from '@/layouts/AdminLayout.vue'

import Market from '@/views/front/Market.vue'
import ProductDetail from '@/views/front/ProductDetail.vue'
import AiGuide from '@/views/front/AiGuide.vue'
import SemanticSearch from '@/views/front/SemanticSearch.vue'
import MyPreference from '@/views/front/MyPreference.vue'
import AddressManage from '@/views/front/AddressManage.vue'
import OrderList from '@/views/front/OrderList.vue'
import MyProducts from '@/views/front/MyProducts.vue'
import SaleOrders from '@/views/front/SaleOrders.vue'
import Community from '@/views/front/Community.vue'
import Messages from '@/views/front/Messages.vue'
import OrderDetail from '@/views/front/OrderDetail.vue'
import Notifications from '@/views/front/Notifications.vue'
import Profile from '@/views/front/Profile.vue'

import ProductManage from '@/views/admin/ProductManage.vue'
import CategoryManage from '@/views/admin/CategoryManage.vue'
import RagOps from '@/views/admin/RagOps.vue'
import AdminDashboard from '@/views/admin/AdminDashboard.vue'
import AdminUsers from '@/views/admin/AdminUsers.vue'
import AdminOrders from '@/views/admin/AdminOrders.vue'
import AdminLogs from '@/views/admin/AdminLogs.vue'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: Login,
    meta: { title: '登录 / 注册', public: true }
  },
  {
    path: '/',
    component: FrontLayout,
    redirect: '/market',
    children: [
      {
        path: 'market',
        name: 'Market',
        component: Market,
        meta: { title: '商品市场', public: true }
      },
      {
        path: 'product/:id',
        name: 'ProductDetail',
        component: ProductDetail,
        meta: { title: '商品详情', requiresAuth: true }
      },
      {
        path: 'ai-guide',
        name: 'AiGuide',
        component: AiGuide,
        meta: { title: 'AI 导购助手', requiresAuth: true }
      },
      {
        path: 'search',
        name: 'SemanticSearch',
        component: SemanticSearch,
        meta: { title: '语义搜索结果', requiresAuth: true }
      },
      {
        path: 'my',
        name: 'MyPreference',
        component: MyPreference,
        meta: { title: '我的收藏与浏览', requiresAuth: true }
      },
      {
        path: 'orders',
        name: 'OrderList',
        component: OrderList,
        meta: { title: '我的订单', requiresAuth: true }
      },
      {
        path: 'orders/:id',
        name: 'OrderDetail',
        component: OrderDetail,
        meta: { title: '订单详情', requiresAuth: true }
      },
      {
        path: 'address',
        name: 'AddressManage',
        component: AddressManage,
        meta: { title: '收货地址', requiresAuth: true }
      },
      {
        path: 'my-products',
        name: 'MyProducts',
        component: MyProducts,
        meta: { title: '我的商品', requiresAuth: true }
      },
      {
        path: 'sale-orders',
        name: 'SaleOrders',
        component: SaleOrders,
        meta: { title: '销售订单', requiresAuth: true }
      },
      {
        path: 'community',
        name: 'Community',
        component: Community,
        meta: { title: '社区动态', requiresAuth: true }
      },
      {
        path: 'messages',
        name: 'Messages',
        component: Messages,
        meta: { title: '私信消息', requiresAuth: true }
      },
      {
        path: 'notifications',
        name: 'Notifications',
        component: Notifications,
        meta: { title: '通知中心', requiresAuth: true }
      },
      {
        path: 'profile',
        name: 'Profile',
        component: Profile,
        meta: { title: '个人资料', requiresAuth: true }
      }
    ]
  },
  {
    path: '/admin',
    component: AdminLayout,
    redirect: '/admin/products',
    meta: { requiresAuth: true, requiresAdmin: true },
    children: [
      {
        path: 'dashboard',
        name: 'AdminDashboard',
        component: AdminDashboard,
        meta: { title: '数据看板' }
      },
      {
        path: 'products',
        name: 'AdminProducts',
        component: ProductManage,
        meta: { title: '商品管理' }
      },
      {
        path: 'categories',
        name: 'AdminCategories',
        component: CategoryManage,
        meta: { title: '分类管理' }
      },
      {
        path: 'orders',
        name: 'AdminOrders',
        component: AdminOrders,
        meta: { title: '订单管理' }
      },
      {
        path: 'users',
        name: 'AdminUsers',
        component: AdminUsers,
        meta: { title: '用户管理' }
      },
      {
        path: 'logs',
        name: 'AdminLogs',
        component: AdminLogs,
        meta: { title: '操作日志' }
      },
      {
        path: 'rag-ops',
        name: 'AdminRagOps',
        component: RagOps,
        meta: { title: 'RAG 运维' }
      }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to, from, next) => {
  const authStore = useAuthStore()
  document.title = `${to.meta.title || '首页'} - 商品 RAG 导购系统`

  // 未登录拦截（除了公开页面如登录页、商品市场首页）
  if (to.meta.requiresAuth && !authStore.isLoggedIn) {
    authStore.showToast('请先登录后访问该功能', 'warning')
    return next({ path: '/login', query: { redirect: to.fullPath } })
  }

  // 管理员权限校验
  if (to.meta.requiresAdmin && !authStore.isAdmin) {
    authStore.showToast('无权限访问后台管理端', 'error')
    return next('/market')
  }

  next()
})

export default router
