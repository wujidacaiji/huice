<template>
  <template v-for="slot in slots">
    <slot v-if="slot.visible" :name="slot.name" />
  </template>
</template>
<script lang="ts" setup>
// 用于控制子slot的显示

const props = defineProps<{
  // 插槽是否可见
  visibles: Record<string, boolean>;
}>();

const slots = computed(() => {
  return Object.entries(props.visibles).map(([name, visible]) => ({
    name,
    visible
  }));
});
</script>
