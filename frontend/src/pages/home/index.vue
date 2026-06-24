<!--
  home/index.vue —— 首页
  
  【知识点：Vue 模板语法】
  模板中使用 {{ }} 插值表达式、v-for/v-if 指令等
  所有在 <script setup> 中声明的变量都可以直接在模板中使用
  
  学习参考：
  - 模板语法：https://cn.vuejs.org/guide/essentials/template-syntax.html
  - 条件渲染 v-if：https://cn.vuejs.org/guide/essentials/conditional.html
-->
<template>
  <div class="home-page">
    <!-- el-card：Element Plus 的卡片组件，带 header 插槽可自定义标题 -->
    <el-card class="welcome-card">
      <!-- #header 是具名插槽，向 card 组件传递标题内容 -->
      <template #header>
        <div class="card-header">
          <span>欢迎来到学习项目</span>
        </div>
      </template>

      <div class="content">
        <h1>Hello World! 👋</h1>
        <p>这是一个基于 Vue 3 + TypeScript + Vite 的前端学习项目框架。</p>

        <el-divider />

        <h2>项目特性</h2>
        <ul>
          <li>Vue 3 Composition API</li>
          <li>TypeScript 类型支持</li>
          <li>Vite 快速构建</li>
          <li>Element Plus UI 组件库</li>
          <li>Vue Router 路由管理</li>
          <li>Tab 多页签导航</li>
        </ul>

        <el-divider />

        <h2>下一步</h2>
        <p>你可以：</p>
        <ol>
          <li>在 <code>src/pages</code> 目录下创建新的页面</li>
          <li>在 <code>src/router/index.ts</code> 中配置路由</li>
          <li>在 <code>src/components</code> 目录下添加组件</li>
        </ol>
      </div>
    </el-card>
  </div>
</template>

<!--
  【知识点：<script setup>】
  Vue 3 组合式 API（Composition API）的语法糖
  组件逻辑（变量、函数、生命周期）都写在这里
  文档：https://cn.vuejs.org/api/sfc-script-setup.html
-->
<script setup lang="ts">
// 【知识点：组合式 API】
// 不使用 data()、methods 等选项式写法
// 而是直接在顶层定义响应式变量和函数
// 文档：https://cn.vuejs.org/guide/composition-api/setup.html
</script>

<!--
  【知识点：scoped + SCSS】
  scoped：样式只对当前组件生效
  lang="scss"：使用 SCSS 预处理器，支持嵌套语法
  文档：https://cn.vuejs.org/api/sfc-css-features.html
  
  学习 SCSS：https://sass-lang.com/guide
-->
<style scoped lang="scss">
.home-page {
  padding: 20px;

  .welcome-card {
    max-width: 800px;
    margin: 0 auto;

    .card-header {
      font-size: 18px;
      font-weight: 600;
    }

    .content {
      h1 {
        color: #327de8;
        margin-bottom: 16px;
      }

      h2 {
        font-size: 16px;
        margin: 16px 0 12px;
        color: #242933;
      }

      p {
        line-height: 1.8;
        color: #606266;
      }

      ul, ol {
        padding-left: 20px;
        line-height: 2;
        color: #606266;

        li {
          margin-bottom: 4px;
        }
      }

      code {
        background: #f5f7fa;
        padding: 2px 6px;
        border-radius: 4px;
        color: #e6a23c;
        font-family: monospace;
      }
    }
  }
}
</style>
