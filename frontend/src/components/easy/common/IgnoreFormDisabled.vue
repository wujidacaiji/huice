<template>
  <slot />
</template>

<script lang="ts" setup>
/**
 * ### 忽略 el-form/easy-form 设置disabled属性后 子项也被disabled问题
 */
import { inject, provide, reactive } from 'vue';
import { formContextKey } from 'element-plus';

const form = inject(formContextKey, undefined);

const enableForm: any = {
  ...form,
  disabled: false
};

provide(formContextKey, reactive(enableForm));
</script>
