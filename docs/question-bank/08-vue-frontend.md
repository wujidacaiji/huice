# Vue 3 + TypeScript 基础

## Vue 3

1. .vue 单文件组件由哪三部分组成？scoped 属性有什么作用？

   **答案：** `<template>`（模板）、`<script setup>`（逻辑）、`<style scoped>`（样式）。scoped 让样式只作用于当前组件，不污染全局。

2. ref 和 reactive 有什么区别？template 中访问 ref 需要 .value 吗？

   **答案：** ref 用于基本类型，JS 中需 .value 访问，模板中自动解包。reactive 用于对象，直接访问无需 .value。

3. computed 和 watch 分别用于什么场景？

   **答案：** computed 从已有数据自动推导出新值（如 fullName = firstName + lastName），有缓存。watch 在数据变化时执行副作用（如搜索词变化时发起请求）。

4. 子组件如何接收父组件传值？如何向父组件发送事件？

   **答案：** defineProps 接收数据，defineEmits 发送事件。父组件通过 @事件名 监听。v-model 是 :value + @input 的语法糖。

5. 插槽有哪几种？项目中 DataTable.vue 底部的 `<slot />` 是什么插槽？

   **答案：** 默认插槽、具名插槽（#name）、作用域插槽（#name="{ data }"，子传数据给父）。DataTable 底部是默认插槽，用于扩展表格底部区域。

6. onMounted 和 onUnmounted 分别在什么时候触发？通常用来做什么？

   **答案：** onMounted 在组件挂载后触发（发请求、加事件监听）。onUnmounted 在组件卸载前触发（清理定时器、移除监听）。

7. v-if 和 v-for 分别控制什么？@click.stop 中的 .stop 是什么？

   **答案：** v-if 条件渲染（是否渲染 DOM），v-for 列表渲染。.stop 是事件修饰符，阻止冒泡。

## TypeScript

8. interface 和 type 有什么区别？什么时候用 interface？

   **答案：** interface 只能描述对象结构，可被 extends 继承。type 更灵活，可组合联合类型、交叉类型。描述对象结构推荐 interface，需要联合类型用 type。

9. TypeScript 支持泛型吗？项目中哪里用到了？

    **答案：** 支持。项目中 ApiResult<T>、defineProps<T>() 都用到了泛型，调用时确定具体类型（如 defineProps<{title: string}>()）。

## Vue Router

10.Vue Router 的 Hash 模式有什么特点？URL 长什么样？

    **答案：** URL 带 #/，如 http://localhost:3001/#/home。Hash 模式不需要服务端配合，刷新页面不会 404。

## Axios

11.本项目中 Axios 请求拦截器做了什么？响应拦截器做了什么？

    **答案：** 请求拦截器为所有请求自动添加 X-Tenant-Id 请求头。响应拦截器检查业务状态码，code !== 0 时抛出 TipError（统一错误提示）。
