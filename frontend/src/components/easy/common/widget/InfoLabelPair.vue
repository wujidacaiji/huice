<template>
  <div>
    <span class="label-pair-k">{{ $t(label) }}：</span>
    <span class="label-pair-v" :style="vStyle">{{ $t(text) }}</span>
  </div>
</template>

<script lang="ts" setup>
import { computed } from 'vue';
import { $t } from '../../core/i18n';

const props = defineProps<{
  label: string;
  value: any;
  vStyle?: any;
}>();

const text = computed(() => {
  return props.value || '-';
});
</script>

<style lang="scss" scoped>
.label-pair-k {
  color: #606266;
  font-size: 14px;
  padding-right: 16px;
}

.label-pair-v {
  font-size: 14px;
}
</style>
