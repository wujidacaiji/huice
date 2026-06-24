<!--
  500.vue —— 服务器错误提示页
  
  【知识点：错误页面】
  当后端服务发生异常时，可以跳转到此页面给用户友好提示。
-->
<template>
  <div class="error-page">
    <el-result
      icon="error"
      title="500"
      sub-title="抱歉，服务器出错了"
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
