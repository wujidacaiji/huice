<template>
  <div ref="elSplit" class="split" :class="{ horizontal, loaded }">
    <slot />
  </div>
</template>
<script lang="ts" setup>
import { ref, onMounted } from 'vue';
import { useMutationObserver } from '@vueuse/core';
import { isEqual } from 'lodash-es';
import Split from 'split.js';
import { getLayout, saveLayout } from '../core/LayoutPersistent';

const props = withDefaults(
  defineProps<{
    name?: string; // 配置保存key名字

    // 初始大小
    initSizes?: number[];

    // 最大大小
    maxSize?: number | number[];
    // 最小大小
    minSize?: number | number[];

    horizontal?: boolean;
    gutterSize?: number;
    snapOffset?: number;
  }>(),
  {
    horizontal: false,
    gutterSize: 8,
    snapOffset: 30
  }
);

const emit = defineEmits<{
  (e: 'onDrag', sizes: number[]): void;
  (e: 'onDragStart', sizes: number[]): void;
  (e: 'onDragEnd', sizes: number[]): void;
}>();

let instance: Split.Instance | null = null;
const elements: HTMLElement[] = [];
// eslint-disable-next-line vue/no-setup-props-destructure
const sizes: number[] = props.initSizes || [];

// 加载本地配置
if (props.name) {
  const savedSized = getLayout<number[]>(
    'split',
    [props.name],
    [],
    (v) => !!v.push
  );

  for (let i = 0; i < savedSized.length; i++) {
    sizes[i] = savedSized[i];
  }
}

// 是否加载
const loaded = ref(false);

// split
function bindSplit() {
  instance?.destroy();
  instance = null;
  if (elements.length == 0) {
    return;
  }

  instance = Split(elements, {
    direction: props?.horizontal ? 'horizontal' : 'vertical',
    sizes: sizes.length == elements.length ? sizes : undefined,
    minSize: props.minSize,
    maxSize: props.maxSize,
    gutterSize: props.gutterSize,
    snapOffset: props.snapOffset,
    cursor: props?.horizontal ? 'col-resize' : 'row-resize',
    onDrag: function () {
      emit('onDrag', instance!.getSizes());
    },
    onDragStart: function () {
      emit('onDragStart', instance!.getSizes());
    },
    onDragEnd: function () {
      const sizes = instance!.getSizes();
      // 保存本地配置
      if (props.name) {
        saveLayout('split', [props.name], sizes);
      }

      emit('onDragEnd', sizes);
    }
  });

  loaded.value = true;
}

const elSplit = ref<HTMLElement>();

function collectChildren() {
  // 将子元素加进elements
  const items: HTMLElement[] = [];
  const children = elSplit.value!.children;
  for (let i = 0; i < children.length; i++) {
    const item = children.item(i) as HTMLElement;
    if (item.matches('.gutter')) {
      continue;
    }
    items.push(item);
  }

  // 没变化不用重新渲染
  if (isEqual(items, elements)) {
    return;
  }

  // 清空elements
  elements.splice(0);
  items.forEach((e) => elements.push(e));

  // 重建split
  bindSplit();
}

// 子元素变化更新split
useMutationObserver(
  elSplit,
  (mutations) => {
    for (const mutation of mutations) {
      if (mutation.type === 'childList') {
        collectChildren();
        return;
      }
    }
  },
  {
    childList: true
  }
);

onMounted(collectChildren);

// 属性变更时重新初始化
watch(
  () => [props.horizontal, props.gutterSize, props.minSize, props.maxSize],
  bindSplit
);
</script>

<style lang="scss" scoped>
.split {
  display: flex;
  flex-direction: column;
  box-sizing: border-box;
  overflow: hidden;
  flex-grow: 1;
}

.split:not(.loaded) > :deep(.split-area) {
  visibility: hidden;
}

.split.horizontal {
  flex-direction: row;
}

:deep(.gutter) {
  background-color: #eee;
  background-repeat: no-repeat;
  background-position: 50%;

  &.gutter-horizontal {
    background-image: url('data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAUAAAAeCAYAAADkftS9AAAAIklEQVQoU2M4c+bMfxAGAgYYmwGrIIiDjrELjpo5aiZeMwF+yNnOs5KSvgAAAABJRU5ErkJggg==');
    cursor: col-resize;
  }

  &.gutter-vertical {
    background-image: url('data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAB4AAAAFAQMAAABo7865AAAABlBMVEVHcEzMzMzyAv2sAAAAAXRSTlMAQObYZgAAABBJREFUeF5jOAMEEAIEEFwAn3kMwcB6I2AAAAAASUVORK5CYII=');
    cursor: row-resize;
  }
}
</style>
