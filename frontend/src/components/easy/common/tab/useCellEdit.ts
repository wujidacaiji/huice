/**
 * 当 单元格 mode 为 quickText时 点击单元格时变为 可编辑的元素
 * 单元格类名 js-cell-quick-edit
 */
import { nextTick, onMounted, onBeforeUnmount } from 'vue';
import { GridApi } from 'ag-grid-community';
import { CellClassParams } from 'ag-grid-community';
import { isDisabledCell } from '../../core/TableUtil';

const signClassName = '.js-cell-quick-edit';
type ContainerGetter = () => HTMLElement | undefined;
type APIGetter = () => GridApi<any> | undefined;
type TableSettingValue = {
  disabledEdit: boolean;
  showColumnConfig: boolean;
};
type PlainObject<T = any> = Record<string, T>;
type Ops = {
  containerGetter: ContainerGetter;
  apiGetter: APIGetter;
  tableSettingGetter: () => TableSettingValue;
  tableMore: PlainObject;
};

const getValue = (dom: HTMLElement) => {
  return dom.textContent?.trim();
};

const getCurrentNode = (api: GridApi<any>, rowIndex: string | number) => {
  let currentRowNode: any = null;
  api.forEachNode((rowNode) => {
    if (rowNode.rowIndex == rowIndex) {
      currentRowNode = rowNode;
    }
  });
  return currentRowNode;
};

type IsDisabledOps = {
  tableSetting: TableSettingValue;
  cellDisabled: boolean | string | ((ps: CellClassParams<any>) => boolean);
  params: any;
};
const isDisabled = (ops: IsDisabledOps) => {
  const { tableSetting, cellDisabled, params } = ops;
  if (tableSetting?.disabledEdit) {
    return true;
  }
  const result = isDisabledCell(cellDisabled, params);
  if (result) {
    return true;
  }
  return false;
};

function useCellEdit(ops: Ops) {
  let isFocusByClick = false;

  function clickCell(e: any) {
    isFocusByClick = true;
  }

  function getDOMInfo(dom: HTMLElement) {
    if (!dom) {
      return false;
    }
    const cell = dom.closest('.easy-table-cell-quick-edit');
    if (!cell) {
      return false;
    }
    const rowDOM = dom.closest('[row-index]');
    if (!rowDOM) {
      return false;
    }
    const colId = cell.getAttribute('col-id');
    const rowIndex = rowDOM.getAttribute('row-index');
    return {
      colId: colId,
      rowIndex: Number(rowIndex)
    };
  }

  // 左右箭头键不触发ag-table获取下一个单元格
  function keydownCell(e: any) {
    if (e.key === 'ArrowLeft' || e.key === 'ArrowRight') {
      e.stopPropagation();
    }
    if (e.key == 'Enter') {
      e.preventDefault();
      const activeElement = document.activeElement;
      if (!activeElement) {
        return;
      }
      const currentCellInfo = getDOMInfo(activeElement as HTMLElement);
      if (!currentCellInfo) {
        return;
      }
      clickHandle(currentCellInfo.rowIndex! + 1, currentCellInfo.colId!);
    }
  }

  function bindEvent() {
    const container = ops.containerGetter();
    if (!container) {
      return;
    }
    container.addEventListener('click', clickCell, true);
    container.addEventListener('keydown', keydownCell, true);
  }

  function removeEvent() {
    const container = ops.containerGetter();
    if (!container) {
      return;
    }
    container.removeEventListener('click', clickCell, true);
    container.removeEventListener('keydown', keydownCell, true);
  }

  onMounted(() => {
    bindEvent();
  });

  onBeforeUnmount(() => {
    removeEvent();
  });

  const clickHandle = (rowIndex: number, colId: string) => {
    const api = ops.apiGetter();
    if (!api) {
      return;
    }
    const container = ops.containerGetter();
    if (!container) {
      return;
    }
    const cell = container.querySelector(
      `[row-index="${rowIndex}"] [col-id="${colId}"]${signClassName}`
    );
    if (!cell) {
      return;
    }
    const columnDef = api.getColumnDef(colId);
    const { disabled, valueChange } = columnDef?.cellRendererParams ?? {};
    const span = cell.querySelector('span');
    if (!span) {
      return;
    }

    const canEdit = span.getAttribute('contenteditable');
    if (canEdit) {
      return;
    }

    const node = getCurrentNode(api, rowIndex);
    const params = {
      ...columnDef,
      node,
      data: node.data
    };

    const tableSetting = ops.tableSettingGetter();
    const _isDisabled = isDisabled({
      tableSetting: tableSetting,
      params,
      cellDisabled: disabled
    });
    if (_isDisabled) {
      return;
    }

    span.setAttribute('contenteditable', 'true');
    nextTick(() => {
      span.focus();
      if (!isFocusByClick) {
        const range = new Range();
        const textNode = span.firstChild;
        if (textNode) {
          range.selectNode(textNode);
          const selection = window.getSelection();
          selection?.removeAllRanges();
          selection?.addRange(range);
        }
      } else {
        isFocusByClick = false;
      }

      const oldValue = getValue(span);
      const blurHandle = async () => {
        const newValue = getValue(span);
        span.removeAttribute('contenteditable');
        span.removeEventListener('blur', blurHandle);
        if (oldValue != newValue) {
          try {
            if (valueChange) {
              await valueChange(params, newValue, oldValue);
            }
            node.setDataValue(colId, newValue, 'form'); // 'form'参数用于区分谁触发的
          } catch (e) {
            span.textContent = oldValue || '';
            throw e;
          }
        }
      };
      span.addEventListener('blur', blurHandle);
    });
  };

  const onCellFocused = (event: any) => {
    const { onCellFocused } = ops.tableMore;
    onCellFocused?.(event);
    const { rowIndex, column } = event;
    const colId = column?.colId;
    if (!colId) {
      return;
    }
    clickHandle(rowIndex, colId);
  };

  return {
    onCellFocused
  };
}

export default useCellEdit;
