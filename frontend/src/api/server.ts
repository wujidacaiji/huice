/*
 * api/server.ts —— 后端 API 接口封装
 *
 * 【知识点：OpenAPI / Swagger 代码生成】
 * @openapi/server 是由 OpenAPI（Swagger）规范自动生成的 API 客户端代码
 * 后端写好接口文档后，前端通过工具自动生成 TypeScript 代码，
 * 每个后端接口对应一个函数，有完整的类型定义和参数提示
 *
 * 学习参考：
 * - OpenAPI 规范：https://swagger.io/docs/specification/about/
 * - 自动生成客户端：https://openapi-generator.tech/
 */

import { DefaultApi } from '@openapi/server/api/default-api';
import { Configuration } from '@openapi/server/configuration';
import { apiAxios } from '@/api/axios';

/*
 * Configuration：OpenAPI 客户端的配置对象
 * basePath 设置为空字符串 ''，实际的 API 地址由代理配置（vite.config.ts）决定
 */
const configuration = new Configuration({
  basePath: '',
});

/*
 * serverApi：项目中所有后端接口的调用入口
 * 
 * 使用方法：
 *   import { serverApi } from '@/api/server';
 *   const result = await serverApi.getWarehouseList(...);
 *
 * 这种方式的好处：
 * 1. 所有接口集中管理，易于维护
 * 2. 有完整的 TypeScript 类型支持（入参和返回值都有类型定义）
 * 3. 接口变更时能通过编译检查发现调用处需要修改
 */
export const serverApi = new DefaultApi(configuration, '', apiAxios);
