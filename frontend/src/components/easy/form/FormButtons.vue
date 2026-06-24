<!--表单底部按钮容器-->
<template>
  <div class="form-btns">
    <slot />
  </div>
</template>

<script setup lang="ts">
/**
 * ### 表单底部按钮容器
 */
</script>

<style lang="scss" scoped>
.form-btns {
  display: flex;
  justify-content: flex-end;
  padding: 16px var(--easy-page-padding-x);
}
</style>
