<template>
  <ElPopover
    v-if="tooltipText"
    popper-class="ag-tooltip-cont"
    :virtual-ref="virtualRef"
    trigger="hover"
    virtual-triggering
    placement="top-start"
    :show-after="500"
    :fallback-placements="['bottom-start']"
    @hide="onTooltipHide"
  >
    <div>
      <span
        :class="{ 'preserve-space': textPreserveSpace }"
        :style="toolTipCustomStyle"
      >
        {{ tooltipText }}
      </span>
      <span class="action-item" title="复制"> </span>
    </div>
  </ElPopover>
</template>

<script lang="ts" setup>
import { Ref } from 'vue';
import { ElPopover } from 'element-plus';

const props = defineProps<{
  virtualRef?: HTMLElement;
  tooltipText: () => Ref<string | undefined>;
  /**
   * 文案是否按原始值显示空格
   */
  textPreserveSpace?: boolean;
  /**
   * 自定义显示样式
   */
  toolTipCustomStyle?: string;
}>();

const tooltipText = props.tooltipText();
function onTooltipHide() {
  tooltipText.value = undefined;
}
</script>

<style lang="scss">
.ag-tooltip-cont {
  // min-width: max-content !important;
  max-width: 400px;
  width: unset !important;
  // width: max-content !important;
  .el-popper__arrow {
    left: 20px !important;
  }
  .preserve-space {
    white-space: pre-wrap;
  }
}
</style>
