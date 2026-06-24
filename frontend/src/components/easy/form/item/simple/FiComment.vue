<template>
  <ElFormItem :label="$t(label)" class="fi-comment" :border="border">
    <span>{{ $t(message) }}</span>
  </ElFormItem>
</template>

<script lang="ts" setup>
/**
 * ### 文本描述组件
 */
import { ElFormItem } from 'element-plus';
import { $t } from '../../../core/i18n';

const props = defineProps<{
  /**
   * ### 中文名称
   */
  label: string;
  /**
   * ### 描述文案
   */
  message: string;
  /**
   * ### 是否显示border
   */
  border?: boolean;
}>();

const border = props.border ? '' : undefined;
</script>

<style lang="scss" scoped>
.fi-comment[border] {
  :deep(.el-form-item__content) {
    box-sizing: border-box;
    border: 1px solid var(--fi-border-color);
    border-radius: var(--fi-border-radius);
    padding: 0 8px;
    line-height: var(--fi-line-height);
    background-color: var(--el-disabled-bg-color);
  }
}
</style>
