<!-- 图片在图, 被CImageView使用 -->
<template>
  <ElImage
    :src="src"
    fit="contain"
    class="c-image-viewer"
    @mouseenter="mouseenterHandle"
    @mouseleave="mouseleaveHandle"
  />
</template>

<script lang="ts" setup>
import { ElImage } from 'element-plus';
import { PopupCtx } from '../../core/EasyPopup';
defineProps<{
  src: string;
  popupCtx?: PopupCtx<string>; // popup支持
}>();

const emits = defineEmits(['mouseenter', 'mouseleave']);

const mouseenterHandle = (e: any) => {
  emits('mouseenter', e);
}

const mouseleaveHandle = (e: any) => {
  emits('mouseleave', e);
}

</script>

<style lang="scss" scoped>
.c-image-viewer {
  :deep(img) {
    max-width: 90vw !important;
    max-height: 90vh !important;
  }
}
</style>
