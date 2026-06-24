<!--表单输入项-->
<template>
  <div class="form-items" :wider="wider" :block="block">
    <slot />
  </div>
</template>

<script setup lang="ts">
/**
 * ### 表单输入项
 */
import { inject } from 'vue';
import { formContextKey } from 'element-plus';

const props = defineProps<{
  /**
   * ### 是否使用较宽宽度
   * 最小300px
   */
  wider?: boolean;
}>();

const block = inject(formContextKey, undefined)?.inline ? undefined : '';
const wider = props.wider ? '' : undefined;
</script>

<style lang="scss" scoped>
.form-items {
  padding: 8px 0;
  margin-bottom: 12px;
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(250px, 1fr));
  grid-auto-flow: dense;
  gap: 8px 32px;

  :deep(.el-form-item) {
    margin-right: 0 !important;

    label {
      word-break: break-all;
      overflow: hidden;
    }
  }

  :deep(.el-form-item > .el-form-item__content > div) {
    flex-grow: 1;
  }
}

.form-items[block] {
  display: block;
}

.form-items[wider] {
  grid-template-columns: repeat(auto-fit, minmax(300px, 1fr));
}
</style>
