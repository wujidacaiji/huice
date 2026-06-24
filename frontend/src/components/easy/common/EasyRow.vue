<template>
  <div class="easy-row"><slot /></div>
</template>
<script lang="ts" setup>
withDefaults(
  defineProps<{
    xspace?: string;
    yspace?: string;
  }>(),
  { xspace: '0px', yspace: '0px' }
);
</script>

<style lang="scss" scoped>
.easy-row :deep(> *) {
  margin-right: v-bind(xspace);
  margin-bottom: v-bind(yspace);
}
</style>
