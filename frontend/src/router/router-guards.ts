/*
 * router-guards.ts —— 路由守卫
 *
 * 【知识点：路由守卫 (Navigation Guards)】
 * 路由守卫是在路由跳转前后执行的函数，常用于：
 * - 判断用户是否登录（未登录则跳转到登录页）
 * - 权限校验（无权限则跳转到 403）
 * - 页面访问统计
 *
 * 学习参考：https://router.vuejs.org/zh/guide/advanced/navigation-guards.html
 */

import { Router } from 'vue-router';

/*
 * 【知识点：全局前置守卫 beforeEach】
 * 每次路由跳转前都会执行这个函数
 * - _to：目标路由对象
 * - _from：来源路由对象
 * - next：放行函数，调用 next() 允许跳转，next('/login') 则强制跳转到登录页
 *
 * 这里目前直接放行所有路由（next()），后续可以在这里添加登录校验逻辑
 */
export async function createRouterGuards(router: Router) {
  router.beforeEach(async (_to, _from, next) => {
    // TODO: 在这里添加登录校验、权限检查等逻辑
    // 例如：if (!isLoggedIn) { next('/login'); } else { next(); }
    next(); // 放行
  });

  /*
   * 【知识点：路由错误处理 onError】
   * 当路由导航过程中发生错误时会被触发
   * 常用于：记录错误日志、显示友好提示
   */
  router.onError((error) => {
    console.error(error, '路由错误');
  });
}
