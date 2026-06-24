# 前端进阶

## AG-Grid

1. 项目中为什么用 AG-Grid 而不是 Element Plus 自带的表格？SearchTable 暴露的 api() 方法返回什么？

   **答案：** AG-Grid 提供虚拟滚动（大数据量流畅）、列拖拽重排、列拖拽分组、行内编辑等 Element Plus 表格不支持的功能。api() 返回 GridApi 实例，可直接调用 AG-Grid 的选中行、数据导出等 API。

## 多 Axios 实例

2. 项目中有两个 Axios 实例，分别在哪个文件中创建？它们的拦截器有什么不同？

   **答案：** src/api/axios.ts 创建 apiAxios（API 专用，响应拦截器有 assertRestResponse 检查业务状态码）。src/utils/request.ts 配置全局 axios（所有请求都带 X-Tenant-Id）。不同层级的请求使用不同的拦截器职责。

## OpenAPI 代码生成

3. npm run openapi 做了什么？生成的代码在哪个目录？项目中用什么别名引用它？

   **答案：** 从 spec/server.json（OpenAPI 规范）生成 TypeScript-axios 客户端代码到 openapi/server/ 目录。Vite 配置中设别名 @openapi/ 指向 openapi/，代码中用 import ... from '@openapi/...' 引用。
