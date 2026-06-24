<!--
  App.vue —— 根组件（Vue 组件最顶层）
  
  【知识点：Vue 单文件组件 (SFC)】
  .vue 文件是 Vue 的单文件组件，包含三部分：
  1. <template>：组件的 HTML 结构和布局
  2. <script setup>：组件的 JavaScript/TypeScript 逻辑
  3. <style>：组件的 CSS 样式（scoped 表示样式只对当前组件生效）
  
  学习参考：
  - 单文件组件：https://cn.vuejs.org/guide/scaling-up/sfc.html
  - 组件基础：https://cn.vuejs.org/guide/essentials/component-basics.html
-->
<script setup lang="ts">
  /*
   * 【知识点：<script setup>】
   * Vue 3 的 Composition API 语法糖，在里面写的代码相当于组件的 setup() 函数
   * 顶层变量和函数可以直接在模板中使用，不需要 return
   * 文档：https://cn.vuejs.org/api/sfc-script-setup.html
   *
   * 【知识点：lang="ts"】
   * 表示使用 TypeScript 编写脚本，提供类型检查和语法提示
   * TypeScript 入门：https://typescript.p6p.net/
   */
  import zhCn from 'element-plus/es/locale/lang/zh-cn';
  import Layout from './layouts/layout.vue'; // 引入布局组件
</script>

<template>
  <!-- el-config-provider：Element Plus 的全局配置组件，用于统一设置语言等 -->
  <el-config-provider :locale="zhCn">
    <!-- Layout 是项目的整体布局组件（包含侧边栏、顶部栏、内容区等） -->
    <Layout />
  </el-config-provider>
</template>

<!--
  【知识点：scoped 样式】
  scoped 属性让 CSS 只作用于当前组件，不会影响其他组件
  Vue 会自动为每个元素添加一个唯一的数据属性来实现样式隔离
  文档：https://cn.vuejs.org/api/sfc-css-features.html#scoped
-->
<style scoped>
.main {
  text-align: center;
  margin: 20px;
}

h1 {
  color: #42b983;
}
</style>
