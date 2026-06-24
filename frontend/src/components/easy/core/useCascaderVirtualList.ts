import { ref, onMounted } from 'vue';

type Ops = {
  virtualListClassName?: string;
};
function useCascaderVirtualList(useVirtualList = false, ops: Ops = {}) {
  const { virtualListClassName = 'cascader-virtual-list-wrap' } = ops;
  const containerRef = ref<any>(null);
  // 部分渲染
  const config = { attributes: false, childList: true, subtree: false };
  const scrollEvent = new CustomEvent('scroll');
  function cascaderVirtualList(container: HTMLElement, itemHeight = 34) {
    if (!container) {
      return;
    }
    const wraps = container.querySelectorAll('.el-cascader-menu__wrap');
    wraps.forEach((warp) => {
      createVirtualList(warp as HTMLElement, itemHeight);
    });
    const panel = container.querySelector('.el-cascader-panel');
    if (!panel) {
      return;
    }
    const callback: MutationCallback = function (mutationsList) {
      for (const mutation of mutationsList) {
        if (mutation.addedNodes.length) {
          mutation.addedNodes.forEach((item: any) => {
            if (item.classList.contains('el-cascader-menu')) {
              const wrap = item.querySelector('.el-cascader-menu__wrap');
              createVirtualList(wrap as HTMLElement, itemHeight);
            }
          });
        }
      }
    };
    const observer = new MutationObserver(callback);
    observer.observe(panel, config);
  }

  function changeMenuStatus(menu: HTMLElement, show?: boolean) {
    if (!menu) {
      return;
    }
    menu.style.visibility = show ? 'visible' : 'hidden';
  }

  const scrollexpandedList = (level: number) => {
    if (!useVirtualList) {
      return;
    }
    const container = containerRef.value?.cascaderPanelRef;
    if (!container) {
      return;
    }
    const menuPath = `.el-cascader-menu:nth-child(${level + 1})`;
    const expendedItem = container.querySelector(
      `.el-cascader-panel ${menuPath} .el-cascader-menu__wrap`
    );
    if (!expendedItem) {
      return;
    }
    expendedItem.dispatchEvent(scrollEvent);
  };
  const expandChangeHandle = (path: any) => {
    scrollexpandedList(path.length);
  };

  function createVirtualList(dom: HTMLElement, itemHeight: number) {
    let timeHandle: ReturnType<typeof setTimeout> | null = null;
    // const ls = dom.querySelectorAll('[role="menuitem"]');
    let hasShownStart: number | null = null;
    let hasShownEnd: number | null = null;
    dom.addEventListener('scroll', (e) => {
      if (timeHandle) {
        clearTimeout(timeHandle);
        timeHandle = null;
      }
      timeHandle = setTimeout(() => {
        const ls = dom.querySelectorAll('[role="menuitem"]');
        const scrollTop = dom.scrollTop;
        const currentIndex = (scrollTop / itemHeight) << 0;
        const start = currentIndex - 7;
        const end = currentIndex + 13;
        if (hasShownStart !== null && hasShownEnd !== null) {
          for (let i = hasShownStart; i <= hasShownEnd; i++) {
            if (i >= start && i <= end) {
              continue;
            }
            changeMenuStatus(ls[i] as HTMLElement, false);
          }
        }
        for (let i = start; i <= end; i++) {
          changeMenuStatus(ls[i] as HTMLElement, true);
        }
        hasShownStart = start;
        hasShownEnd = end;
      }, 10);
    });
  }

  onMounted(() => {
    if (!useVirtualList) {
      return;
    }
    const container = containerRef.value?.cascaderPanelRef;
    if (!container) {
      return;
    }
    container.classList.add(virtualListClassName);
    cascaderVirtualList(container);
  });

  return {
    containerRef,
    expandChangeHandle
  };
}

export default useCascaderVirtualList;
