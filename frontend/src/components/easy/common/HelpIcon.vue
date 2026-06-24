<template>
  <ElTooltip v-if="help" placement="top" effect="light">
    <Icons.easyMessageTip
      class="icon"
      style="
        color: var(--easy-tip-font-color, #a7a9ad);
        width: 14px;
        height: 14px;
      "
    />
    <template #content>
      <pre class="tip">{{ $t(help) }}</pre>
    </template>
  </ElTooltip>
</template>

<script lang="ts" setup>
import { ElTooltip } from 'element-plus';
import { $t } from '../core/i18n';
import { Icons } from './Icons';

defineProps<{
  help?: string;
}>();
</script>

<style lang="scss" scoped>
.detail {
  color: #a1c0ef;
  cursor: pointer;
}

.tip {
  display: inline;
}
</style>
