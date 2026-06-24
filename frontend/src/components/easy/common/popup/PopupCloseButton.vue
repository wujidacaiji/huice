<!--放在popup页面中, 作为“取消”按钮-->
<template>
  <el-button @click="doClose"><slot>取消</slot></el-button>
</template>
<script lang="ts" setup>
import { inject } from 'vue';
import { ElButton } from 'element-plus';

const doClose = inject('PopupContainer', undefined);
</script>
