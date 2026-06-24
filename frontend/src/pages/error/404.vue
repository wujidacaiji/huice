<!--
  404.vue —— 页面不存在提示页
  
  【知识点：404 错误页】
  当用户访问的 URL 没有对应的路由配置时，通配符路由 '/:pathMatch(.*)*'
  会匹配到所有未定义的路径，展示此页面。
  
  学习参考：
  - 通配符路由：https://router.vuejs.org/zh/guide/essentials/dynamic-matching.html
-->
<template>
  <div class="error-page">
    <el-result
      icon="404"
      title="404"
      sub-title="抱歉，您访问的页面不存在"
    >
      <template #extra>
        <el-button type="primary" @click="goHome">返回首页</el-button>
      </template>
    </el-result>
  </div>
</template>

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
