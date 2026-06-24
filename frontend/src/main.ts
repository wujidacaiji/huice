/*
 * main.ts —— Vue 应用入口文件
 * 
 * 【知识点：Vue 应用入口】
 * 每个 Vue 项目都有一个入口文件（通常是 main.ts 或 main.js），
 * 它负责：创建 Vue 应用实例 → 安装插件 → 挂载到 HTML 页面
 * 
 * 学习参考：
 * - Vue 3 快速上手：https://cn.vuejs.org/guide/quick-start.html
 * - 创建 Vue 应用：https://cn.vuejs.org/guide/essentials/application.html
 */

// createApp 是 Vue 3 创建应用的函数（Composition API 的入口）
// Vue 3 文档：https://cn.vuejs.org/api/application.html#createapp
import { createApp } from 'vue';

// Element Plus：基于 Vue 3 的 UI 组件库，提供按钮、表格、弹窗等常用组件
// 文档：https://element-plus.org/zh-CN/
import ElementPlus from 'element-plus';
import 'element-plus/dist/index.css';
import zhCn from 'element-plus/es/locale/lang/zh-cn'; // 中文语言包

// 注册 SVG 图标（virtual: 前缀表示这是 Vite 虚拟模块）
import 'virtual:svg-icons-register';
import '@/components/easy/css/global.scss'; // 全局样式
import EasyHook from '@/components/easy/core/Plugin'; // 内部封装的 Easy 组件库插件

import router from './router'; // 路由配置

// vue-i18n：国际化插件，支持多语言
// 文档：https://vue-i18n.intlify.dev/
import { createI18n } from 'vue-i18n';
const i18n = createI18n({
  legacy: false,    // false 表示使用 Composition API 模式
  locale: 'zh-cn', // 默认语言
});

import '@/assets/css/global.scss'; // 项目全局样式
import './utils/request';          // 引入请求配置（会执行 axios 拦截器设置）
import App from './App.vue';       // 根组件

// 【知识点：创建应用实例】
// createApp(App) 创建 Vue 应用，然后通过 .use() 注册插件
// 最后 .mount('#app') 把应用挂载到 HTML 中 id="app" 的元素上
// 文档：https://cn.vuejs.org/guide/essentials/application.html#mounting-the-app
const app = createApp(App);

// saveSetting 是一个占位函数，用于 EasyHook 插件的远程配置持久化
// 实际项目中会替换为真实的持久化 API
async function saveSetting(scope: string, path: string[], data: string | undefined) {
  console.log('saveSetting', scope, path, data);
}

// 【知识点：插件注册】
// .use() 是 Vue 应用实例的方法，用于安装插件
// 插件的安装顺序可能影响功能，一般把核心插件（路由）放在前面
app
  .use(router)                          // 注册路由
  .use(ElementPlus, { locale: zhCn })  // 注册 Element Plus，传入中文语言
  .use(EasyHook, {                      // 注册内部 Easy 组件库
    remotePersistApi: saveSetting,
    apiProtocol: 'erpy',
  })
  .use(i18n);                           // 注册国际化

// 【知识点：挂载应用】
// mount('#app') 把整个应用渲染到 index.html 中 <div id="app"></div> 的位置
// 必须在 .use() 之后调用，因为挂载前需要完成所有插件注册
app.mount('#app');
