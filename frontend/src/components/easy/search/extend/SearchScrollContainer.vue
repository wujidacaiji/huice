<template>
  <div ref="containerRef" :style="containerStyle">
    <div
      v-if="useToTop"
      v-show="isShowToTop"
      ref="toTopEl"
      class="back-top-container"
      :style="`position: fixed; top: ${y}px; left: ${x}px`"
      @mousedown="mousedownHandle"
      @mouseup="mouseupHandle"
    >
      <el-tooltip
        effect="dark"
        content="点住可拖动"
        placement="top-start"
        :teleported="false"
      >
        <template #content>
          <div style="width: 62px">点住可拖动</div>
        </template>
        <div class="back-top">
          <el-icon :size="15"><ArrowUp /></el-icon>
          <p>顶部</p>
        </div>
      </el-tooltip>
    </div>
    <div ref="wrapperRef" :style="wrapperStyle">
      <slot />
    </div>
  </div>
</template>

<script lang="ts" setup>
import { ref, computed, Ref, onMounted, onUnmounted, watch } from 'vue';
import { ElTooltip, ElIcon } from 'element-plus';
import type { CSSProperties } from 'vue';
import { useElementSize } from '@vueuse/core';
import { GridApi } from 'ag-grid-community';
import { useShareData } from '../../core/SharedData';
import { ArrowUp } from '@element-plus/icons-vue';
import { useDraggable, useWindowSize } from '@vueuse/core';
import { saveLayout, getLayout } from '../../core/LayoutPersistent';

const props = defineProps<{
  /**
   * ### 是否使用回到顶部
   */
  useToTop?: boolean;
  /**
   * 没有查询结果回显的页面，需单独传入区域间隔的高度-标准高度是12
   */
  padding?: number;
}>();

const PADDING_HEIGHT = props?.padding ?? 6;

const wrapperRef = ref();
const containerRef = ref();
const size = useElementSize(wrapperRef);

const offsetTop = ref(0);
const targetOffsetTop = ref(0);
let animationFrameId: number | null = null;

const toTopEl = ref<HTMLElement>();

const isZeroHeight = (offsetTop: number, height: number) => {
  return offsetTop >= height + PADDING_HEIGHT - 2;
};

const containerStyle: Ref<CSSProperties> = computed(() => {
  return {
    position: 'relative',
    height: `${size.height.value - offsetTop.value + PADDING_HEIGHT}px`,
    willChange: 'height'
  };
});

const wrapperStyle: Ref<CSSProperties> = computed(() => {
  return {
    position: 'relative',
    transform: `translateY(${-offsetTop.value}px)`,
    willChange: 'transform'
  };
});

function lerp(start: number, end: number, factor: number): number {
  return start + (end - start) * factor;
}

function animateOffset() {
  const diff = Math.abs(targetOffsetTop.value - offsetTop.value);
  if (diff < 0.5) {
    offsetTop.value = targetOffsetTop.value;
    animationFrameId = null;
    return;
  }
  offsetTop.value = lerp(offsetTop.value, targetOffsetTop.value, 0.35);
  if (isZeroHeight(offsetTop.value, size.height.value)) {
    expandHandle(false);
  } else {
    expandHandle(true);
  }
  animationFrameId = requestAnimationFrame(animateOffset);
}

function startAnimation() {
  if (!animationFrameId) {
    animationFrameId = requestAnimationFrame(animateOffset);
  }
}

// 最后面的分隔条
/*const padStyle: Ref<CSSProperties> = computed(() => {
  // 吸顶时变白色
  const backgroundColor =
    offsetTop.value == size.height.value ? 'white' : 'transparent';

  console.info('backgroundColor', backgroundColor);
  return {
    position: 'relative',
    top: `${-offsetTop.value}px`,
    height: `${PADDING_HEIGHT}px`,
    backgroundColor
  };
});*/

const tableCtx = useShareData('table', 'ctx');

const layout = useShareData('search', 'layout');

const name = useShareData('search', 'name');

const storedFixedInfo = getLayout('search', ['fields-fixed', name]);

const visibilityHandle = useShareData(
  'search',
  'searchConditionVisibilityHandle'
);
let preOffsetTop = 0;
let preHeight = 0;
let currentExpandStatus = true;
/**
 * 如果不是因为滚动收起的查询条件 手动点击展开 恢复 展开前的位置
 * 如果是因为滚动收起的查询条件 手动点击展开 滚动到最顶部
 * 如果是因为滚动收起的查询条件 又因为滚动展开的查询条件 则恢复到 展开前的位置
 */
const getExpandOffsetTop = () => {
  if (isZeroHeight(preOffsetTop, preHeight)) {
    return 0;
  }
  return preOffsetTop;
};
const visibilityChangeHandle = (expand: boolean) => {
  if (currentExpandStatus == expand) {
    return;
  }
  if (!expand) {
    preOffsetTop = offsetTop.value;
    preHeight = size.height.value;
    offsetTop.value = preHeight + PADDING_HEIGHT;
    targetOffsetTop.value = offsetTop.value;
  }
  currentExpandStatus = expand;
  if (expand) {
    offsetTop.value = getExpandOffsetTop();
    targetOffsetTop.value = offsetTop.value;
  }
};
visibilityHandle.register(visibilityChangeHandle, 'SearchScrollContainer');
/**
 * 滚动显示展开/收起按钮时 仅对TableCmdBar中的展开按钮做展示/隐藏操作
 * 如果执行visibilityChangeHandle由于offsetTop改变会有抖动
 */
const expandHandle = (expand: boolean) => {
  visibilityHandle.dispatch(expand, {
    exclude: ['SearchScrollContainer']
  });
  currentExpandStatus = expand;
  if (!expand) {
    preOffsetTop = offsetTop.value;
    preHeight = size.height.value;
  }
};

let forbiddenScroll = !!storedFixedInfo;

layout.control.$('fixedPosition')((fixed: boolean) => {
  forbiddenScroll = fixed;
  if (forbiddenScroll) {
    toTopHandle();
  }
  saveLayout('search', ['fields-fixed', name], fixed);
});
layout.control.$('getFixedPosition')(() => {
  return forbiddenScroll;
});

//ag-root-wrapper

function onScroll(e: WheelEvent, onTable: boolean) {
  if (forbiddenScroll) {
    return false;
  }
  if (e.shiftKey) {
    return false;
  }
  const agApi = tableCtx?.api?.() as GridApi;
  if (!agApi) return true;

  const deltaY = e.deltaY;
  if (deltaY == 0) return false;

  const range = agApi.getVerticalPixelRange();
  if (onTable && deltaY < 0 && range.top > 0) {
    return false;
  }

  const maxOffset = size.height.value + PADDING_HEIGHT;
  const offset = targetOffsetTop.value + deltaY / 1.5;

  if (offset < 0) {
    targetOffsetTop.value = 0;
  } else if (offset > maxOffset) {
    targetOffsetTop.value = maxOffset;
  } else {
    targetOffsetTop.value = offset;
    startAnimation();
    return true;
  }

  startAnimation();
  return false;
}

const scrollContainer = useShareData('search', 'scrollContainer');
scrollContainer.$('scroll')(onScroll);
scrollContainer.$('enable')(true);

const { width: windowWidth, height: windowHeight } = useWindowSize();

const toTopSize = 48;
const xPadding = 24;
const yPadding = 180;

const { x, y } = useDraggable(toTopEl, {
  initialValue: {
    x: windowWidth.value - (toTopSize + xPadding),
    y: windowHeight.value - (toTopSize + yPadding)
  }
});

const limit = (val: number, max: number, min = 0) => {
  return Math.max(Math.min(val, max), min);
};
const resetTopDomPosition = () => {
  if (x.value < 0 || x.value > windowWidth.value - toTopSize) {
    x.value = limit(x.value, windowWidth.value - toTopSize);
  }
  if (y.value < 0 || y.value > windowHeight.value - toTopSize) {
    y.value = limit(y.value, windowHeight.value - toTopSize);
  }
};
watch([x, y, windowWidth, windowHeight], resetTopDomPosition);

const isShowToTop = computed(() => {
  return offsetTop.value > 0;
});

let startTime = 0;
const toTopHandle = () => {
  const agApi = tableCtx?.api?.() as GridApi;
  agApi?.ensureIndexVisible(0);
  targetOffsetTop.value = 0;
  startAnimation();
};

const mousedownHandle = () => {
  startTime = +new Date();
};
// 拖动置顶元素后鼠标弹起依旧会触发click事件
// 这里通过判断鼠标按下与弹起时间差判断是拖动元素还是点击元素
const mouseupHandle = () => {
  const dur = +new Date() - startTime;
  if (dur < 200) {
    toTopHandle();
  }
};

onMounted(() => {
  const canUseMouse = window.matchMedia('(hover: hover)');
  if (canUseMouse.matches) {
    containerRef.value.addEventListener('wheel', (e: WheelEvent) =>
      onScroll(e, false)
    );
  } else {
    let clientY: number | null = null;

    const getClientY = (e: TouchEvent) => {
      return e.touches[0].clientY;
    };

    containerRef.value.addEventListener('touchstart', (e: TouchEvent) => {
      clientY = getClientY(e);
    });
    containerRef.value.addEventListener('touchmove', (e: TouchEvent) => {
      const currentClientY = getClientY(e);
      if (clientY != null) {
        const dur = clientY - currentClientY;
        const e = {
          deltaY: dur * 2
        } as any;
        onScroll(e, false);
      }
      clientY = currentClientY;
    });
    containerRef.value.addEventListener('touchend', (e: TouchEvent) => {
      clientY = null;
    });
  }
});

onUnmounted(() => {
  if (animationFrameId) {
    cancelAnimationFrame(animationFrameId);
    animationFrameId = null;
  }
});
</script>

<style lang="scss" scoped>
.back-top-container {
  position: fixed;
  top: 0;
  left: 0;
  z-index: 2;
  &:hover {
    z-index: 10;
  }
  .back-top {
    width: 48px;
    height: 48px;
    border-radius: 50%;
    background-color: var(--easy-default-selected-bg-color, #eaf2fc);
    color: rgb(50, 125, 232);
    display: flex;
    align-items: center;
    justify-content: center;
    flex-direction: column;
    z-index: 1;
    cursor: pointer;
    user-select: none;
    p {
      padding: 0;
      margin: 0;
      text-align: center;
      font-size: 12px;
      margin-top: -2px;
    }
  }
}
</style>
