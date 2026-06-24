import { Ref, onMounted, onBeforeUnmount } from 'vue';
import { debounce } from 'lodash-es';

const isChangeEasyTable = (list: NodeList) => {
  for (let i = 0; i < list.length; i++) {
    const item = list[i] as HTMLElement;
    const isEasyTable = item.classList?.contains('easy-table');
    if (isEasyTable) {
      return true;
    }
  }
  return false;
};

function useTableFullScrollbar(searchTabRef: Ref<any>) {
  /**
   * 表格横向滚动条穿插整行
   * 需 隐藏左右固定列的滚动元素同时 修稿中间滚动元素宽marginLeft 为左右滚动元素宽度之和
   */
  let observer: MutationObserver | null = null;

  const disconnectObserver = () => {
    if (observer) {
      observer.disconnect();
      observer = null;
    }
  };

  const fullScrollbar = () => {
    if (!searchTabRef.value) {
      return;
    }
    const container = searchTabRef.value;
    if (!container) {
      return;
    }
    const horizontalScroll = container.querySelector(
      '.ag-body-horizontal-scroll'
    );
    if (!horizontalScroll) {
      return;
    }
    const leftSpacer = horizontalScroll.querySelector(
      '.ag-horizontal-left-spacer'
    );
    const scrollContainer = horizontalScroll.querySelector(
      '.ag-body-horizontal-scroll-container'
    );
    const rightSpacer = horizontalScroll.querySelector(
      '.ag-horizontal-right-spacer'
    );

    if (!leftSpacer || !rightSpacer || !scrollContainer) {
      return;
    }

    leftSpacer.style.display = 'none';
    rightSpacer.style.display = 'none';

    const _changeScrollHandle = () => {
      const leftWidth = leftSpacer.style.width;
      const rightWidth = rightSpacer.style.width;
      scrollContainer.style.marginLeft = `calc(${leftWidth} + ${rightWidth})`;
    };
    const changeScrollHandle = debounce(_changeScrollHandle);
    changeScrollHandle();
    observer = new MutationObserver((list) => {
      for (const item of list) {
        // 执行 redraw 方法时，agtable会全部重新渲染
        // 此时监听.easy-table元素 当为新增元素时重新监听子元素的滚动条变化
        const { target, removedNodes, addedNodes } = item;
        if (isChangeEasyTable(removedNodes)) {
          disconnectObserver();
          continue;
        }
        if (isChangeEasyTable(addedNodes)) {
          disconnectObserver();
          fullScrollbar();
          continue;
        }
        changeScrollHandle();
      }
    });
    const config = {
      childList: false,
      attributes: true,
      subtree: false
    };
    observer.observe(leftSpacer, config);
    observer.observe(rightSpacer, config);
    observer.observe(searchTabRef.value, {
      childList: true,
      attributes: false,
      subtree: false
    });
  };

  onMounted(() => {
    fullScrollbar();
  });

  onBeforeUnmount(disconnectObserver);
}

export default useTableFullScrollbar;
