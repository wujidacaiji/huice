<template>
  <div class="header">
    <div class="logo logo-study" @click="OpenHomePage">
      <span>学习项目</span>
    </div>
    <div class="tab-menus" :style="{ width: tabWidth }">
      <Tabs v-if="menuTabContext" :menu-tab-context="menuTabContext" />
    </div>
  </div>
</template>
<script setup lang="ts">
import { useElementSize } from '@vueuse/core';
import Tabs from '@/layouts/components/tabs.vue';
import { MenuTabContext } from '../hooks/menu-tab';

defineProps<{
  menuTabContext?: MenuTabContext;
}>();

const rightRef = ref<HTMLElement>();
const { width: rightWidth } = useElementSize(rightRef);
const tabWidth = computed(() => {
  return `calc( 100% - ${rightWidth.value + 48}px)`;
});

const router = useRouter();
function OpenHomePage() {
  router.push('/');
}
</script>
<style lang="scss" scoped>
.header {
  display: flex;
  justify-content: flex-start;
  align-items: center;
  height: 44px;
  position: relative;
  background-color: #327de8;
  min-width: 900px;
  font-weight: 400;
  color: #242933;

  .logo {
    cursor: pointer;
    width: 153px;
    height: 40px;
    font-size: 16px;
    flex-shrink: 0;
    line-height: 40px;
    text-align: center;
    margin-left: 10px;
    color: #fff;
    font-weight: 600;
  }

  :deep(.el-badge__content.is-fixed) {
    z-index: 0;
  }

  .tab-menus {
    flex: 1;
    align-self: flex-end;
    height: 100%;
    max-width: 70%;
    left: 0;
  }
}
</style>