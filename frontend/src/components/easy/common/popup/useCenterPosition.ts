import { watch, ref } from 'vue';
import { useElementSize, useWindowSize } from '@vueuse/core';

const getDialogCenterPosition = (
  elWidth: number,
  elHeight: number,
  winWidth: number,
  winHeight: number
) => {
  const left = (winWidth - elWidth) / 2;
  const top = (winHeight - elHeight) / 2;
  return {
    leftPos: Math.max(0, left),
    topPos: Math.max(0, top)
  };
};

function useCenterPosition(dom?: HTMLElement) {
  const leftPositon = ref(0);
  const topPosition = ref(0);

  if (!dom) {
    return {
      leftPositon,
      topPosition
    };
  }

  const elementSize = useElementSize(dom);
  const windowSize = useWindowSize();
  const { leftPos, topPos } = getDialogCenterPosition(
    elementSize.width.value,
    elementSize.height.value,
    windowSize.width.value,
    windowSize.height.value
  );
  leftPositon.value = leftPos;
  topPosition.value = topPos;

  watch(
    [
      elementSize.width,
      elementSize.height,
      windowSize.width,
      windowSize.height
    ],
    ([ew, eh, ww, wh]) => {
      const { leftPos, topPos } = getDialogCenterPosition(ew, eh, ww, wh);
      leftPositon.value = leftPos;
      topPosition.value = topPos;
    }
  );

  return {
    leftPositon,
    topPosition
  };
}

export default useCenterPosition;
