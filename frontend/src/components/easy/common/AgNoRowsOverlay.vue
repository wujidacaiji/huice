<template>
  <div class="no-rows-cont">
    <Icons.easyNodata />
    <div class="msg">
      <slot>{{ $t(message || '') }}</slot>
    </div>
  </div>
</template>

<script lang="ts" setup>
import { Icons } from './Icons';
import { $t } from '../core/i18n';

defineProps<{
  message?: string;
}>();
</script>

<style lang="scss" scoped>
.no-rows-cont {
  .msg {
    color: var(--easy-secondary-font-color, #7c7f85);
    font-size: 14px;
  }

  :deep(.easy-icon) {
    width: 160px;
    height: 160px;
  }
}
</style>
