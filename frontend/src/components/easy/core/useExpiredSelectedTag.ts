import { onMounted, onBeforeUnmount } from 'vue';
import { IdLabelList } from './types'

type Ops = {
  checkExpiredTag?: boolean;
  getContainer: () => HTMLElement;
  expiredTip?: string;
  getOptionData: () => IdLabelList;
}

const config = {
  childList: true,
  attributes: true,
  subtree: true
};

const tooltipTagClassList = ['el-tooltip__trigger', 'el-select__tags-text'];
const isToolTipTag = (span: HTMLElement) => {
  return tooltipTagClassList.every((className) => span.classList.contains(className));
}

const selectedTagClass = ['el-select-tags-wrapper', 'el-tag--info'];
const isAddSelectedTag = (span: HTMLElement) => {
  return selectedTagClass.some(item => span.classList.contains(item));
}

const appendExpiredTip = (span: HTMLElement, ops: Pick<Ops, 'expiredTip' | 'getOptionData'>) => {
  const canClose = span.closest('.el-tag.is-closable');
  if (!canClose) {
    return;
  }
  const hasExpiredTag = span.querySelector('.js-expired-tag');
  if (hasExpiredTag) {
    return;
  }
  const { expiredTip = '已失效', getOptionData } = ops;
  const list = getOptionData() || [];
  const result = list.find(item => item.label == span.innerText);
  if (!result) {
    span.insertAdjacentHTML('afterbegin', `<span class="js-expired-tag" style="color: #d40000;">(${expiredTip})</span>`)
  }
}

/**
 * 下拉选择框 选择了不存在的下拉项时为回显的tag添加过时标签
 */
function useExpiredSelectedTag(ops: Ops) {
  let mutationObserver: MutationObserver | null = null;

  onMounted(() => {
    if (!ops.checkExpiredTag) {
      return;
    }
    const selectContainer = ops.getContainer();
    if (!selectContainer) {
      return;
    }
    const tagsContainer = selectContainer.querySelector('.el-select__tags');
    if (!tagsContainer) {
      return;
    }
    mutationObserver = new MutationObserver((entryList) => {
      for (const item of entryList) {
        if (item.addedNodes?.length) {
          const node = item.addedNodes[0] as HTMLElement;
          if (isAddSelectedTag(node)) {
            const selectedTextDOM = node.querySelector('.el-select__tags-text');
            if (selectedTextDOM){
              appendExpiredTip(selectedTextDOM as HTMLElement, ops);
            }
          }
        } else if (item.attributeName == 'aria-describedby') {
          const node = item.target as HTMLElement;
          if (isToolTipTag(node)){
            const value = node.getAttribute('aria-describedby');
            if (!value) {
              return;
            }
            const tipContainer = document.getElementById(value);
            if (!tipContainer) {
              return;
            }
            const tags = tipContainer.querySelectorAll('.el-select__tags-text');
            tags.forEach(tag => {
              appendExpiredTip(tag as HTMLElement, ops);
            })
          }
        }
      }
    });
    mutationObserver.observe(tagsContainer, config);
  })

  onBeforeUnmount(() => {
    if (mutationObserver) {
      mutationObserver.disconnect();
    }
  })
}

export default useExpiredSelectedTag;
