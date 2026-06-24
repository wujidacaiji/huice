<!--表格的配置, 包含列配置、操作按钮配置-->
<template>
  <div v-bind="$attrs" ref="el" class="top-panel"><slot /></div>

  <div class="empty-space" :style="{ height: spaceHeight }"></div>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue';
import { useElementSize } from '@vueuse/core';

const props = withDefaults(
  defineProps<{
    heightDelta?: number; // 高度调整值
  }>(),
  {
    heightDelta: 0
  }
);

const el = ref();
const { height } = useElementSize(el);
const spaceHeight = computed(() => height.value + props.heightDelta + 'px');
</script>

<style lang="scss" scoped>
.top-panel {
  position: absolute;
  left: 0;
  top: 0;
  box-sizing: border-box;
  width: 100%;
  padding-left: 36px;
  padding-right: 36px;
  background-color: white;

  :deep(.el-tabs__header) {
    margin-bottom: 0;
  }

  :deep(.el-tabs__nav-wrap::after) {
    display: none !important;
  }
}

.empty-space {
  width: 100%;
  height: 24px;
}
</style>
