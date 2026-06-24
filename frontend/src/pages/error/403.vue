<!--
  403.vue —— 无权限提示页
  
  【知识点：错误页面】
  当用户访问无权访问的页面时，路由守卫可以跳转到此页面
  
  学习参考：
  - Vue Router 重定向：https://router.vuejs.org/zh/guide/essentials/redirect-and-alias.html
-->
<template>
  <div class="error-page">
    <!-- el-result：Element Plus 的结果展示组件，用于展示操作结果或错误状态 -->
    <el-result
      icon="warning"
      title="403"
      sub-title="抱歉，您没有权限访问此页面"
    >
      <template #extra>
        <!--
          @click = "goHome"
          点击按钮触发 goHome() 函数，跳转到首页
          文档：https://router.vuejs.org/zh/guide/essentials/navigation.html
        -->
        <el-button type="primary" @click="goHome">返回首页</el-button>
      </template>
    </el-result>
  </div>
</template>

<!--
  【知识点：<script setup lang="ts">】
  Vue 3 组合式 API 的写法
  - useRouter()：Vue Router 提供的组合式函数，用于获取路由器实例
  - router.push('/')：编程式导航，跳转到指定路径
  
  useRouter 文档：https://router.vuejs.org/zh/guide/advanced/composition-api.html
-->
<script setup lang="ts">
const router = useRouter();
const goHome = () => router.push('/');
</script>

<style scoped lang="scss">
.error-page {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 100%;
}
</style>
