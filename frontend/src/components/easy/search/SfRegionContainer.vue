<template>
  <slot />
</template>

<script lang="ts" setup>
import { provideShareRegion } from '../core/SharedData';

const props = defineProps<{
  region: string;
}>();

// 注册区域
provideShareRegion(props.region);
</script>

<script lang="ts">
export default {
  inheritAttrs: false
};
</script>
