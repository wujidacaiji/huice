/*
 * router/index.ts —— Vue Router 路由配置
 *
 * 【知识点：Vue Router 路由】
 * 路由是 SPA（单页应用）的核心概念：根据不同的 URL 路径，渲染不同的页面组件
 * 用户切换页面时，浏览器不会重新加载，而是通过 JS 动态切换组件
 *
 * 学习参考：
 * - Vue Router 4 入门：https://router.vuejs.org/zh/guide/
 * - 路由概念详解：https://cn.vuejs.org/guide/scaling-up/routing.html
 */

// createRouter：创建路由器实例
// createWebHashHistory：Hash 模式路由（URL 中有 # 号，如 http://example.com/#/home）
//   优点：不需要服务端配置，所有 URL 都指向同一个 index.html
// RouteRecordRaw：路由配置的类型（TypeScript 类型）
import { createRouter, createWebHashHistory } from 'vue-router';
import type { RouteRecordRaw } from 'vue-router';
import { IMenu, IRouter } from '@/layouts/components/types';
import { createRouterGuards } from './router-guards';
import { cloneDeep } from 'lodash-es';

/*
 * 【知识点：路由配置数组】
 * 每个路由对象包含：
 * - path：URL 路径
 * - name：路由名称（用于编程式导航）
 * - meta：元数据（标题、图标等额外信息）
 * - component：对应的页面组件
 *
 * 学习参考：https://router.vuejs.org/zh/guide/essentials/route-matching-syntax.html
 */
const routes: RouteRecordRaw[] = [
  {
    path: '/',           // 根路径
    redirect: '/home',   // 【知识点：重定向】访问根路径时自动跳转到 /home
  },
  {
    path: '/home',
    name: 'home',
    meta: {
      key: 'home',
      title: '首页',     // 标题，用于菜单和页面标签
      icon: 'HomeFilled', // 图标名称
    },
    /*
     * 【知识点：懒加载】
     * () => import(...) 是动态导入语法，Webpack/Vite 会把每个页面单独打包
     * 只有访问该路由时才加载对应的 JS 文件，减少首屏加载时间
     * 文档：https://cn.vuejs.org/guide/quick-start.html#using-vue-from-cdn
     */
    component: () => import('@/pages/home/index.vue'),
  },
  {
    path: '/app/settings/warehouse',
    name: 'warehouse_basic',
    meta: {
      key: 'warehouse_basic',
      title: '仓库',
      icon: 'House',
    },
    component: () => import('@/pages/setting/warehouse/index.vue'),
  },
  // 【知识点：通配符路由 (404)】
  // :pathMatch(.*)* 会匹配所有未定义的路径，用于捕获无效 URL
  {
    name: 'error',
    path: '/error',
    component: () => import('@/pages/error/500.vue'),
  },
  {
    name: 'forbidden',
    path: '/forbidden',
    component: () => import('@/pages/error/403.vue'),
  },
  {
    name: 'notFound',
    path: '/:pathMatch(.*)*', // 通配符：匹配所有未匹配的路径
    component: () => import('@/pages/error/404.vue'),
  },
];

/*
 * 【知识点：创建路由器】
 * createRouter() 接收一个配置对象，创建路由器实例
 * history 参数决定路由模式：
 *   - createWebHashHistory()：Hash 模式（#/path）
 *   - createWebHistory()：History 模式（/path，需要服务端配置支持）
 *
 * 文档：https://router.vuejs.org/zh/guide/essentials/history-mode.html
 */
const router = createRouter({
  history: createWebHashHistory(),
  routes,
});

// 创建路由守卫（详见 router-guards.ts）
createRouterGuards(router);

/*
 * 【知识点：路由转菜单】
 * 将路由配置自动转换为侧边栏菜单数据结构
 * 这是项目的约定：通过路由 meta 中的 title/icon/order 生成菜单
 */
const routesToMenus = (routes: (IRouter | RouteRecordRaw)[], parentPath: string) => {
  return routes
    .filter(router => {
      // 过滤掉 redirect、没有 meta.title 的路由（不作为菜单项显示）
      if (router.redirect) return false;
      if (!router.meta?.title) return false;
      return true;
    })
    .map(router => {
      const fullRoute = router.path.startsWith('/')
        ? router.path
        : parentPath + (parentPath.length > 0 ? '/' : '') + router.path;
      const menu: IMenu = {
        key: router.meta.key,
        title: router.meta.title,
        icon: router.meta.icon,
        route: fullRoute,
        children: !!router.children
          ? routesToMenus(router.children, fullRoute)
          : undefined,
      };
      return menu;
    });
};

export const menuConfig = routesToMenus(cloneDeep(routes), '');

export default router;
