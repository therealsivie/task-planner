import { createRouter, createWebHistory } from 'vue-router'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    { path: '/', redirect: '/week' },
    { path: '/week', component: () => import('./views/week-view.vue') },
    { path: '/day', component: () => import('./views/day-view.vue') },
    {
      path: '/tasks/:id(\\d+)',
      component: () => import('./views/task-view.vue'),
      props: (route) => ({ id: Number(route.params.id) }),
    },
    { path: '/import', component: () => import('./views/import-view.vue') },
    { path: '/:pathMatch(.*)*', component: () => import('./views/not-found-view.vue') },
  ],
})

export default router
