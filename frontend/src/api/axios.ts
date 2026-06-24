/*
 * api/axios.ts —— API 专用 Axios 实例
 *
 * 【知识点：Axios 实例】
 * 通过 axios.create() 可以创建独立的 Axios 实例，
 * 不同实例可以有不同的拦截器、超时配置、baseURL，
 * 适用于项目中需要对接多个不同后端服务的情况。
 *
 * 学习参考：
 * - Axios 实例配置：https://axios-http.com/zh/docs/instance
 * - Axios 拦截器：https://axios-http.com/zh/docs/interceptors
 */

import axios from 'axios';
import { assertRestResponse } from '@/components/easy/core/ApiProtocol';
import { TipError } from '@/components/easy/core/Errors';

/*
 * 创建独立的 Axios 实例 apiAxios。
 * 这个实例专门用于 API 请求，与 utils/request.ts 中的全局 axios 隔离。
 * 这样不同场景的请求可以有不同的拦截逻辑，互不干扰。
 */
export const apiAxios = axios.create();

// 【知识点：请求拦截器】
// 在每个请求发出前自动添加租户 ID 到请求头
apiAxios.interceptors.request.use((config) => {
  config.headers = config.headers || {};
  config.headers['X-Tenant-Id'] = 'test';
  return config;
});

// 【知识点：响应拦截器】
// 在收到响应后，对 erpy 协议的返回数据做业务状态码校验
// 如果返回数据中 code !== 0，会通过 assertRestResponse 抛出 TipError
// 这样调用方就不需要手动检查每个接口的业务状态码了
apiAxios.interceptors.response.use((response) => {
  const data = response.data;
  if (data && typeof data === 'object') {
    assertRestResponse(response);
  }
  return response;
});
