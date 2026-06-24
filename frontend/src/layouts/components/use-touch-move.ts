import type { Ref } from 'vue';
import { ref, onMounted } from 'vue';

export default function useTouchMove(
  domRef: Ref<HTMLDivElement | undefined>,
  onOffset: (offsetX: number, offsetY: number) => boolean
) {
  // >>> Wheel event
  const lastWheelDirectionRef = ref<'x' | 'y'>();

  function onWheel(e: WheelEvent) {
    const { deltaX, deltaY } = e;
    let mixed = 0;
    const absX = Math.abs(deltaX);
    const absY = Math.abs(deltaY);
    if (absX === absY) {
      mixed = lastWheelDirectionRef.value === 'x' ? deltaX : deltaY;
    } else if (absX > absY) {
      mixed = deltaX;
      lastWheelDirectionRef.value = 'x';
    } else {
      mixed = deltaY;
      lastWheelDirectionRef.value = 'y';
    }
    if (onOffset(-mixed, -mixed)) {
      e.preventDefault();
    }
  }
  onMounted(() => {
    domRef.value?.addEventListener('wheel', onWheel, { passive: false });
  });
}
