import { GridApi } from 'ag-grid-community';
import {
  onActivated,
  onDeactivated,
  onMounted,
  onBeforeUnmount,
  nextTick
} from 'vue';
import { debounce } from 'lodash-es';

function getScrollContainer(tableContainer: HTMLElement) {
  return tableContainer.querySelector('[ref="eBodyViewport"]')!;
}

function getHorizontalScrollContainer(tableContainer: HTMLElement) {
  const container = getScrollContainer(tableContainer);
  return container.querySelector('.ag-center-cols-viewport')!;
}

/**
 * 通过监听滚动事件 计算第一个在父容器中展示的行元素
 * 记录改行元素行号后 在 onActivated 生命周期中确保该行展示在容器顶部
 * api.getLastDisplayedRow/getFirstDisplayedRow会包含buffer行 存在以下两个问题
 * 1.rowbuffer并非固定值 即便指定了值 渲染时也并非完全按该值来
 * 2.滚动接近最顶部/最底部 此时不能简单的减去rowbuffer值为显示的行号
 */
type Ops = {
  tableContainerGetter: () => HTMLElement;
  apiGetter: () => GridApi<any>;
  useRowBuffer?: boolean;
  isIgnoreRecover?: () => boolean;
};
function useRecoverAgScroll(ops: Ops) {
  const {
    tableContainerGetter,
    apiGetter,
    useRowBuffer = false,
    isIgnoreRecover
  } = ops;
  let startIndex = '0';
  let isEnsureScrolling = false;
  let startIndexWithoutBuffer = 0;
  let scrollLeft = 0;

  function scrollHandle(e: any) {
    if (isEnsureScrolling) {
      return;
    }
    const target = e.target;
    if (target.classList.contains('ag-center-cols-viewport')) {
      scrollLeft = e.target.scrollLeft;
    }
    const tableContaienr = tableContainerGetter();
    const scrollContainer = getScrollContainer(tableContaienr);
    const list = scrollContainer.querySelectorAll(
      '.ag-center-cols-container [row-index]'
    );
    const parent = scrollContainer.getBoundingClientRect();
    let offsetTop = 1e4;
    // 取比父元素更靠下的第一个元素
    // 此处dom元素可能并非按先后视图中的顺序生成 所以需要比较下全部元素
    for (let i = 0; i < list.length; i++) {
      const dom = list[i];
      const rect = dom.getBoundingClientRect();
      if (rect.top >= parent.top) {
        if (rect.top < offsetTop) {
          offsetTop = rect.top;
          const index = dom.getAttribute('row-index')!;
          startIndex = index;
        }
      }
    }
  }
  const debounceScrollHandle = debounce(scrollHandle, 500);

  onDeactivated(() => {
    if (!useRowBuffer) {
      return;
    }
    const api = apiGetter();
    startIndexWithoutBuffer = api.getFirstDisplayedRow();
  });

  let resizeObserver: ResizeObserver | null = null;

  onMounted(() => {
    if (useRowBuffer) {
      return;
    }
    setTimeout(() => {
      const tableContaienr = tableContainerGetter();
      tableContaienr?.addEventListener('scroll', debounceScrollHandle, true);

      /**
       * 在el-tabs中
       * 当在A tab 滚动到某个位置 在切换到B tab滚动
       * 此时离开当前页面在切换回来进入keepalive时 B tab能正确滚动到离开时得位置
       * 由于A tab得display 为none 所以未能正确滚动会离开时得位置
       * 此处如果触发onActivated生命周期滚动位置时发现宽度为0 则做个标记
       * 当触发resize时在滚动到离开时位置并删除标记
       */
      resizeObserver = new ResizeObserver((entries) => {
        const target = entries[0].target as HTMLElement;
        if (target.dataset.hidden == 'true') {
          const { width } = entries[0].contentRect;
          if (width > 0) {
            target.removeAttribute('data-hidden');
            nextTick(recoverAgScroll);
          }
        }
      });
      if (tableContaienr) {
        resizeObserver.observe(tableContaienr);
      }
    }, 100);
  });

  onBeforeUnmount(() => {
    if (useRowBuffer) {
      return;
    }
    const tableContaienr = tableContainerGetter();
    tableContaienr?.removeEventListener('scroll', debounceScrollHandle, true);
    if (resizeObserver) {
      resizeObserver.disconnect();
    }
  });

  const recoverAgScroll = () => {
    if (isIgnoreRecover?.()) {
      return;
    }
    if (useRowBuffer) {
      const api = apiGetter();
      api?.ensureIndexVisible(startIndexWithoutBuffer, 'top');
      return;
    }
    if (startIndex || scrollLeft) {
      const api = apiGetter();
      const tableContaienr = tableContainerGetter();
      const container = getScrollContainer(tableContaienr);
      setTimeout(() => {
        isEnsureScrolling = true;
        const currentWidth = tableContaienr.getBoundingClientRect().width;
        if (currentWidth == 0) {
          tableContaienr.dataset.hidden = 'true';
          return;
        }
        api?.ensureIndexVisible(Number(startIndex), 'top');
        const scrollContainer = getHorizontalScrollContainer(tableContaienr);
        if (container) {
          scrollContainer.scrollLeft = scrollLeft;
        }
        setTimeout(() => {
          isEnsureScrolling = false;
        }, 500);
      }, 100);
    }
  };

  onActivated(recoverAgScroll);
}

export default useRecoverAgScroll;
