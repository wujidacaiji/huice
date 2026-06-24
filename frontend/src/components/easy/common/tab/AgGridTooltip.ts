// 处理ag-grid单元格选择
//
import {
  ref,
  onMounted,
  onBeforeUnmount,
  Ref,
  ComponentPublicInstance
} from 'vue';

function isValidLineClamp(val: string | number) {
  const result = Number(val);
  return Number.isInteger(result) && result > 0;
}

function checkTargetPosition(target: HTMLElement): boolean {
  if (target.hasAttribute('no-tooltip')) {
    return false;
  }

  if (target.classList && target.classList.contains('ag-cell-value')) {
    return true;
  }

  const parent = target.parentElement;
  if (parent) {
    return checkTargetPosition(parent);
  }

  return false;
}

// 提示tooltip中得文案是否多个空格不合并
function checkPreserveSpace(target: HTMLElement): boolean {
  if (target.hasAttribute('preserve-space')) {
    return true;
  }

  const parent = target.parentElement;
  if (parent) {
    return checkPreserveSpace(parent);
  }

  return false;
}

function getCustomStyle(target: HTMLElement): string {
  if (target.getAttribute('custom-style')) {
    return target.getAttribute('custom-style')!;
  }

  const parent = target.parentElement;
  if (parent) {
    return getCustomStyle(parent);
  }

  return '';
}

function checkTextOverflow(e: HTMLElement) {
  const elementStyle = getComputedStyle(e);
  if (
    (elementStyle.display == '-webkit-box' ||
      elementStyle.display == 'flow-root') &&
    isValidLineClamp(elementStyle.webkitLineClamp)
  ) {
    return e.offsetHeight < e.scrollHeight;
  }
  return e.offsetWidth < e.scrollWidth;
}

function findBlockElement(target: HTMLElement): HTMLElement | null {
  if (target.classList && target.classList.contains('ag-cell-value')) {
    return target;
  }

  // inline,继续找上一级
  if (window.getComputedStyle(target).display.startsWith('inline')) {
    const parent = target.parentElement;
    if (!parent) return null;

    return findBlockElement(parent);
  }

  return target;
}

// <b> 是为了文本高亮, 需要换parentElement
function getRealTarget(target: HTMLElement) {
  if (target.tagName == 'B') {
    return target.parentElement!;
  }

  return target;
}

export function useAgGridToolTip(
  tableRef: Ref<HTMLElement>,
  virtualPopover: Ref<HTMLElement | undefined>
) {
  // ag-grid ref
  const textContentRef = ref<string | undefined>();
  const textPreserveSpace = ref<boolean | undefined>();
  const toolTipCustomStyle = ref('');

  function mouseOverHandle(e: MouseEvent) {
    const target = e.target as HTMLElement;

    if (checkTargetPosition(target)) {
      if (target.textContent) {
        const blockElement = findBlockElement(target);
        if (blockElement && checkTextOverflow(blockElement)) {
          const realTarget = getRealTarget(target);

          virtualPopover.value = realTarget;
          textContentRef.value = realTarget.textContent!;
          textPreserveSpace.value = checkPreserveSpace(target);
          toolTipCustomStyle.value = getCustomStyle(target);
        }
      }
    }
  }

  onMounted(() => {
    const table = tableRef.value as HTMLElement;
    table.addEventListener('mouseover', mouseOverHandle);
  });

  onBeforeUnmount(() => {
    if (tableRef.value) {
      const table = tableRef.value as HTMLElement;
      table.removeEventListener('mouseover', mouseOverHandle);
    }
  });

  return {
    tooltipContext: () => textContentRef,
    textPreserveSpace,
    toolTipCustomStyle
  };
}
