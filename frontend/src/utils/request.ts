/*
 * request.ts —— Axios 全局请求配置
 *
 * 【知识点：Axios HTTP 库】
 * Axios 是一个基于 Promise 的 HTTP 客户端，用于发送网络请求
 * 相比原生 fetch()，它提供了请求/响应拦截器、超时设置等便利功能
 * 文档：https://axios-http.com/zh/docs/intro
 */

import axios from 'axios';

/*
 * 【知识点：import.meta.env】
 * Vite 提供的环境变量读取方式，在 .env 文件中可以定义不同环境下的变量
 * 学习参考：https://cn.vitejs.dev/guide/env-and-mode.html
 *
 * 开发环境（dev）请求可能较慢，设置更长的超时时间
 * 生产环境（production）则用正常的超时时间
 */
if (import.meta.env.VITE_APP_ENV == 'dev') {
  axios.defaults.timeout = 100000; // 100 秒
} else {
  axios.defaults.timeout = 10000;  // 10 秒
}

/*
 * 【知识点：Axios 拦截器 interceptor】
 * 拦截器可以在请求发出前或响应回来后执行自定义逻辑
 * 常用于：自动添加 Token / 租户 ID、统一错误处理、日志记录
 *
 * 这里用请求拦截器给每个请求自动添加租户 ID（X-Tenant-Id）到请求头
 * 文档：https://axios-http.com/zh/docs/interceptors
 */
axios.interceptors.request.use((config) => {
  config.headers = config.headers || {};
  config.headers['X-Tenant-Id'] = 'test';
  return config;
});
