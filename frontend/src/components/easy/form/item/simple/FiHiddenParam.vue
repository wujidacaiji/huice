<!--表单中固定参数-->
<!-- eslint-disable vue/valid-template-root -->
<template> </template>
<script lang="ts" setup>
/**
 * ### 表单隐藏组件
 */
import { watch } from 'vue';
import { useShareData } from '../../../core/SharedData';

const props = defineProps<{
  /**
   * ### post参数名
   */
  name: string;
  /**
   * ### post参数值
   */
  value: unknown;
}>();

// eslint-disable-next-line vue/no-setup-props-destructure
const name = props.name;
useShareData('form', 'items').$(name)(true);
const model = useShareData('form', 'model');

// eslint-disable-next-line vue/no-setup-props-destructure
//model[name] = props.value;
watch(
  () => props.value,
  (val) => (model[name] = val),
  { immediate: true }
);
</script>
