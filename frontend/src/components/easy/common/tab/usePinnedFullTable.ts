import { onMounted, onBeforeUnmount } from 'vue';
import { debounce } from 'lodash-es';
import { notifyWarning } from '../../core/EasyPopup';

type Ops = {
  getContainer: () => HTMLElement | null;
};

function getHorizontalScrollContainer(container: HTMLElement) {
  return container.querySelector('.ag-body-horizontal-scroll-viewport');
}

function getPinnedWidth(container: HTMLElement) {
  const leftPinnedContainer: HTMLElement | null = container.querySelector(
    '.ag-pinned-left-cols-container'
  );
  const rightPinnedContainer: HTMLElement | null = container.querySelector(
    '.ag-pinned-right-cols-container'
  );
  const leftWidth = parseInt(leftPinnedContainer?.style.width || '0');
  const rightWidth = parseInt(rightPinnedContainer?.style.width || '0');
  return leftWidth + rightWidth;
}

function getContainerWidth(container: HTMLElement) {
  const body = container.querySelector('.ag-body-viewport');
  if (!body) {
    return null;
  }
  const width = getComputedStyle(body).width;
  return parseInt(width);
}

/**
 * 检测左右侧固定列总宽度是否大于表格宽度导致横向滚动不生效
 */
function usePinnedFullTable(ops: Ops) {
  const scrollHandle = debounce(() => {
    const container = ops.getContainer();
    if (!container) {
      return;
    }
    const pinnedWidth = getPinnedWidth(container);
    const containerWidth = getContainerWidth(container);
    if (containerWidth && pinnedWidth >= containerWidth - 10) {
      notifyWarning('固定列长度总和太长，请取消部分固定列以使滚动生效', {
        grouping: true
      });
    }
  }, 50);

  const bindEvent = () => {
    const container = ops.getContainer();
    if (!container) {
      return;
    }
    const horizontalScrollContainer = getHorizontalScrollContainer(container);
    horizontalScrollContainer?.addEventListener('scroll', scrollHandle);
  };

  const removeEvent = () => {
    const container = ops.getContainer();
    if (!container) {
      return;
    }
    const horizontalScrollContainer = getHorizontalScrollContainer(container);
    horizontalScrollContainer?.removeEventListener('scroll', scrollHandle);
  };

  onMounted(bindEvent);

  onBeforeUnmount(removeEvent);
}

export default usePinnedFullTable;
