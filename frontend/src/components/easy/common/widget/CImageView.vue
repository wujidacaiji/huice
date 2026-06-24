<!-- 表格里显示图片的组件 -->
<template>
  <EasyImage
    :src="params.value"
    :preview="params.preview"
    :size="params.size?.()"
    :preview-img-src="params.previewSrc || params.value"
  />
</template>

<script lang="ts" setup>
import { ICellRendererParams } from 'ag-grid-community';
import EasyImage from '../EasyImage.vue';

defineProps<{
  params: ICellRendererParams<any> & {
    preview?: boolean; // 鼠标移上去时，是否显示放大图
    size?: () => number; // 图片大小，默认64x64
    previewSrc?: string;
  };
}>();
</script>
