// 处理ag-grid单元格选择
//
import { ref, onMounted, onBeforeUnmount } from 'vue';
import { GridApi, GridOptions, ColDef } from 'ag-grid-community';
import { noop, debounce } from 'lodash-es';
import { useClipboard } from '../../core/Common';
import { notifyError, notifySuccess } from '../../core/EasyPopup';
import { PlainObject } from '../../core/types';
import { getCopyText } from './copyStrategy';

interface Position {
  row: number;
  col: number;
}

// 计算坐标
function getCellRowCol(
  container: HTMLElement | undefined,
  cell: HTMLElement
): Position | undefined {
  // const row = cell.parentElement!;
  // if (row.parentElement != container) return undefined;

  const row = cell?.closest('[row-index]');
  const col = cell?.closest('[aria-colindex]');
  if (!container || !row || !col) {
    return undefined;
  }
  if (!container.contains(row) || !container.contains(col)) {
    return undefined;
  }
  const rowIndex = parseInt(row.getAttribute('row-index')!);
  const colIndex = parseInt(col.getAttribute('aria-colindex')!);

  return { row: rowIndex, col: colIndex };
}

function getCell(container: HTMLElement, row: number, col: number) {
  const rows = container.children;
  for (let i = 0; i < rows.length; i++) {
    const rowEl = rows.item(i) as HTMLElement;
    const rowIndex = parseInt(rowEl.getAttribute('row-index')!);
    if (rowIndex != row) {
      continue;
    }
    const cells = rowEl.children;
    for (let j = 0; j < cells.length; j++) {
      const cell = cells.item(j) as HTMLElement;
      const colIndex = parseInt(cell.getAttribute('aria-colindex')!);
      if (colIndex == col) {
        return cell;
      }
    }
  }

  return null;
}

// 清除选择
function clearSelection(
  container: HTMLElement | undefined,
  startPos: Position | undefined,
  endPos: Position | undefined
) {
  if (container && startPos && endPos) {
    const x0 = Math.min(startPos.col, endPos.col);
    const x1 = Math.max(startPos.col, endPos.col);
    const y0 = Math.min(startPos.row, endPos.row);
    const y1 = Math.max(startPos.row, endPos.row);

    for (let i = x0; i <= x1; i++) {
      for (let j = y0; j <= y1; j++) {
        const cell = getCell(container, j, i);
        if (!cell) continue;

        const classes = cell.classList;
        classes.remove('ag-cell-range-selected');

        if (i == x0 || i == x1 || j == y0 || j == y1) {
          classes.remove('ag-cell-range-left');
          classes.remove('ag-cell-range-right');
          classes.remove('ag-cell-range-top');
          classes.remove('ag-cell-range-bottom');
        }
      }
    }
  }
}

function setSelection(
  container: HTMLElement,
  startPos: Position,
  endPos: Position
) {
  const x0 = Math.min(startPos.col, endPos.col);
  const x1 = Math.max(startPos.col, endPos.col);
  const y0 = Math.min(startPos.row, endPos.row);
  const y1 = Math.max(startPos.row, endPos.row);

  for (let i = x0; i <= x1; i++) {
    for (let j = y0; j <= y1; j++) {
      const cell = getCell(container!, j, i);
      if (!cell) continue;

      const classes = cell.classList;
      classes.add('ag-cell-range-selected');

      if (i == x0 || i == x1 || j == y0 || j == y1) {
        if (x0 == x1) {
          classes.add('ag-cell-range-left');
          classes.add('ag-cell-range-right');
        } else if (i == x0) {
          classes.add('ag-cell-range-left');
        } else if (i == x1) {
          classes.add('ag-cell-range-right');
        }

        if (y0 == y1) {
          classes.add('ag-cell-range-top');
          classes.add('ag-cell-range-bottom');
        } else if (j == y0) {
          classes.add('ag-cell-range-top');
        } else if (j == y1) {
          classes.add('ag-cell-range-bottom');
        }
      }
    }
  }
}

function findInParent(
  target: HTMLElement | null,
  clazz: string
): HTMLElement | null {
  if (!target || !target.classList) return null;

  if (target.classList.contains(clazz)) return target;

  return findInParent(target.parentElement, clazz);
}

function findAgCell(target: HTMLElement | null) {
  if (!target || !target.classList) return null;

  if (target.classList.contains('ag-cell')) return target;

  const child = target.querySelector('.ag-cell');
  if (child) return child;

  return findInParent(target.parentElement, 'ag-cell');
}

function onMouseOver(
  e: MouseEvent,
  container: HTMLElement,
  startPos: Position,
  endPos: Position
) {
  const target = findAgCell(e.target as HTMLElement);
  if (target) {
    const pos = getCellRowCol(container!, target as HTMLElement);
    if (!pos) {
      return endPos;
    }
    clearSelection(container, startPos, endPos);
    setSelection(container, startPos, pos);
    return pos;
  }
  return endPos;
}

function getSelectionText(
  container: HTMLElement | undefined,
  startPos: Position | undefined,
  endPos: Position | undefined
) {
  if (!container || !startPos || !endPos) {
    if (container) {
      const cell = container.querySelector('.ag-cell.ag-cell-focus');
      if (cell) {
        return cell.textContent ?? '';
      }

      const classList = container.classList;
      if (classList?.contains('ag-cell-focus')) {
        return container.textContent ?? '';
      }
    }

    return '';
  }
  const x0 = Math.min(startPos.col, endPos.col);
  const x1 = Math.max(startPos.col, endPos.col);
  const y0 = Math.min(startPos.row, endPos.row);
  const y1 = Math.max(startPos.row, endPos.row);

  const buffer = [] as string[];
  for (let j = y0; j <= y1; j++) {
    for (let i = x0; i <= x1; i++) {
      const cell = getCell(container!, j, i);
      // ag-table列索引未必是连续的 所以用索引遍历出来的dom可能为空
      if (!cell) {
        continue;
      }
      buffer.push(cell.textContent ?? '');
      if (i < x1) {
        buffer.push('\t');
      }
    }

    if (j < y1) {
      buffer.push('\n');
    }
  }

  return buffer.join('');
}

function getCellElement(target: HTMLElement): HTMLElement | null {
  const classList = target.classList;
  if (classList) {
    // 有些元素不允许鼠标选择
    if (classList.contains('ag-row-drag') || classList.contains('no-select')) {
      return null;
    }

    if (classList.contains('ag-cell')) return target;
  }

  const parent = target.parentElement;
  if (parent) {
    return getCellElement(parent);
  }
  return null;
}

type Ops = {
  disabled?: boolean;
  disabledRangeSelection?: boolean;
  canSelectAll?: boolean;
  onRangeSelection?: (str: string, list: string[][]) => void;
};
export function useAgGridExt(ops: Ops, gridOptions: GridOptions<any>) {
  const {
    disabled = false,
    canSelectAll = false,
    onRangeSelection,
    disabledRangeSelection = false
  } = ops;
  // ag-grid ref
  const tableRef = ref();

  if (disabled) {
    return {
      tableRef,
      selectionText: () => '',
      clearSelection: noop,
      updateSelection: noop
    };
  }

  let isDown = false;
  let container: HTMLElement | undefined;
  let startPos: Position | undefined;
  let endPos: Position | undefined;
  let startDom: HTMLElement | null = null;
  let endDom: HTMLElement | null = null;

  function _getDataByGrid() {
    if (!startPos || !container) {
      return null;
    }
    // 当只点击了一个单元格时 设置复制范围为当前单元格
    const clickEndPos = endPos || startPos;
    const minCol = Math.min(startPos.col, clickEndPos.col);
    const maxCol = Math.max(startPos.col, clickEndPos.col);
    const minRow = Math.min(startPos.row, clickEndPos.row);
    const maxRow = Math.max(startPos.row, clickEndPos.row);
    const selectedList: PlainObject[] = [];
    gridApi.forEachNode((node) => {
      const rowIndex = node.rowIndex as number;
      if (rowIndex >= minRow && rowIndex <= maxRow) {
        selectedList.push({ node, rowIndex });
      }
    });
    selectedList.sort((a, b) => a.rowIndex - b.rowIndex);
    const columns = gridApi.getColumnDefs() as ColDef[];

    // 如果表头是分组表头 需要获取子表头
    const flatColumns = [];
    for (const column of columns) {
      const item = column as any;
      if (item.marryChildren) {
        flatColumns.push(...item.children);
      } else {
        flatColumns.push(item);
      }
    }

    const selectedColumns = flatColumns.filter((colunm, index) => {
      return index >= minCol - 1 && index < maxCol && colunm.hide !== true;
    });
    const result: string[][] = [];
    /**
     * 复制时忽略 __skip及跨行 数据
     */
    const useList = selectedList.filter((item) => {
      return item.node?.data?.__skip !== true && !item.node?.data?.__details;
    });
    for (const row of useList) {
      const data = row.node.data;
      const item = [];
      for (const col of selectedColumns) {
        const text = getCopyText(data, col);
        item.push(text);
      }
      result.push(item);
    }
    return {
      copyTextList: result,
      copyTextStr: result.map((item) => item.join('\t')).join('\n')
    };
  }

  function getDataByGrid() {
    const _ = _getDataByGrid();
    if (!_) {
      return '';
    }
    const str = _.copyTextStr;
    return str;
  }

  function setUserSelect(target: HTMLElement, value: 'text' | 'none') {
    const cell = target?.closest('.ag-cell') as HTMLElement;
    if (cell) {
      cell.style.userSelect = value;
    }
  }

  let rangeSelectionHandle: ((str: string, list: string[][]) => void) | null =
    null;
  if (onRangeSelection) {
    rangeSelectionHandle = debounce(onRangeSelection);
  }
  const triggerRangeSelection = () => {
    if (rangeSelectionHandle) {
      const result = _getDataByGrid();
      if (!result) {
        rangeSelectionHandle('', []);
        return;
      }
      const { copyTextList, copyTextStr } = result!;
      rangeSelectionHandle(copyTextStr, copyTextList);
    }
  };
  function mouseOverHandle(e: MouseEvent) {
    if (isDown && !disabledRangeSelection) {
      endPos = onMouseOver(e, container!, startPos!, endPos!);
      const target = getCellElement(e.target as HTMLElement);
      if (target) {
        endDom = target;
        triggerRangeSelection();
        if (startDom != endDom && startDom) {
          setUserSelect(startDom, 'none');
          startDom.classList.remove('ag-cell-focus');
          window.getSelection()?.removeAllRanges();
        }
      }
    }
  }

  function getRowContainer(target: HTMLElement) {
    const containerClassName = [
      'ag-center-cols-container',
      'ag-pinned-left-cols-container',
      'ag-pinned-right-cols-container'
    ] as const;
    for (const className of containerClassName) {
      const container = target?.closest(`.${className}`);
      if (container) {
        return container as HTMLElement;
      }
    }
  }

  function mouseDownHandle(e: MouseEvent) {
    // 右键鼠标按下
    if (e.button == 2) {
      return;
    }
    clearSelection(container, startPos, endPos);
    const target = getCellElement(e.target as HTMLElement);
    if (target) {
      // target.closest('.ag-cell').classList.add('no-focus-border');
      startDom = target;
      setUserSelect(target, 'text');
      container = getRowContainer(target) as HTMLElement; // target.parentElement!.parentElement!;
      startPos = getCellRowCol(container, target);
      endPos = undefined;
      isDown = true;
    }
  }

  function mouseUpHandle() {
    triggerRangeSelection();
    isDown = false;
    startDom = null;
    endDom = null;
    if (!startPos || !endPos) {
      return;
    }
    if (startPos.row != endPos.row) {
      const table = tableRef.value as HTMLElement;
      table.focus();
    }
  }

  function keyDownHandle(e: KeyboardEvent) {
    // ctrl + a
    if ((e.ctrlKey || e.metaKey) && e.key == 'a') {
      if (!canSelectAll) {
        return;
      }
      e.preventDefault();
      e.stopImmediatePropagation();

      gridApi.selectAll();
    }

    // ctrl + c
    if ((e.ctrlKey || e.metaKey) && e.key == 'c') {
      // 如若页面中有选中元素且选中元素在table容器中
      // 此时仅复制选中元素内容 否则复制完整单元格数据
      const selection = window.getSelection();
      if (selection && selection.rangeCount && selection.toString()) {
        const { startContainer, endContainer } = selection.getRangeAt(0);
        const table = tableRef.value as HTMLElement;
        if (table.contains(startContainer) && table.contains(endContainer)) {
          copyHandle(selection.toString());
          return;
        }
      }
      const text = getDataByGrid() || '';
      copyHandle(text);
    }
  }

  function selectionText() {
    return getSelectionText(container, startPos, endPos);
  }

  function updateSelection() {
    if (container && startPos && endPos) {
      setSelection(container, startPos, endPos);
    }
  }

  function clear() {
    clearSelection(container, startPos, endPos);

    isDown = false;
    container = undefined;
    startPos = undefined;
    endPos = undefined;
  }

  // 取GridApi
  let gridApi: GridApi;
  const onGridReady = gridOptions.onGridReady;
  gridOptions.onGridReady = (params) => {
    onGridReady?.(params);
    gridApi = params.api;
  };

  // copy处理
  const { copy: copyClipboard } = useClipboard();

  async function copyHandle(text: string) {
    try {
      await copyClipboard(text);
      notifySuccess('复制成功');
    } catch (e) {
      notifyError('复制失败');
    }
  }

  const onCellKeyDown = gridOptions.onCellKeyDown;
  gridOptions.onCellKeyDown = (event) => {
    /**
     * 存在一个问题 、
     * 如果表格单元格中得元素是一个disabled得input元素 如 CTextEdit
     * 此时若选择行特别多 则keydown事件会在body上触发 导致不触发此时得cellkeydown事件
     * 同时ctrl + a事件也不会触发 原因未知
     * 暂时修改为 table得dom容器得tabindex设置为-1 以使得其可获得焦点
     * 同时在pointerup事件中时当前元素获得焦点 这样keydown事件则可在table容器dom中触发
     */
    /*
    if (event.type == 'cellKeyDown') {
      const evt = event.event! as KeyboardEvent;
      if ((evt.ctrlKey || evt.metaKey) && evt.key == 'c') {
        // 如若页面中有选中元素且选中元素在table容器中
        // 此时仅复制选中元素内容 否则复制完整单元格数据
        const selection = window.getSelection();
        if (selection && selection.rangeCount && selection.toString()) {
          const { startContainer, endContainer } = selection.getRangeAt(0);
          const table = tableRef.value as HTMLElement;
          if (table.contains(startContainer) && table.contains(endContainer)) {
            copyHandle(selection.toString());
            return;
          }
        }
        const text = getDataByGrid() || '';
        // const text = selectionText();
        copyHandle(text);
      }
    }
    */

    onCellKeyDown?.(event);
  };

  onMounted(() => {
    const table = tableRef.value as HTMLElement;
    table.tabIndex = -1;

    table.addEventListener('pointerover', mouseOverHandle);
    table.addEventListener('pointerdown', mouseDownHandle);
    table.addEventListener('pointerup', mouseUpHandle);

    table.addEventListener('keydown', keyDownHandle);
  });

  onBeforeUnmount(() => {
    if (tableRef.value) {
      const table = tableRef.value as HTMLElement;
      table.removeEventListener('pointerover', mouseOverHandle);
      table.removeEventListener('pointerdown', mouseDownHandle);
      table.removeEventListener('pointerup', mouseUpHandle);

      table.removeEventListener('keydown', keyDownHandle);
    }
    container = undefined;
  });

  return { tableRef, selectionText, clearSelection: clear, updateSelection };
}

// 中文翻译
export const localeText = {
  applyFilter: '应用',
  clearFilter: '清除',
  resetFilter: '重置',
  cancelFilter: '取消',
  textFilter: '文本过滤',
  numberFilter: '数值过滤',
  dateFilter: '日期过滤',
  setFilter: '设置过滤',
  filterOoo: '过滤条件...',
  empty: '选择一个',
  equals: '等于',
  notEqual: '不等于',
  lessThan: '小于',
  greaterThan: '大于',
  inRange: '范围内',
  inRangeStart: '从',
  inRangeEnd: '到',
  lessThanOrEqual: '小于等于',
  greaterThanOrEqual: '大于等于',
  contains: '包含',
  notContains: '不包含',
  startsWith: '前缀为',
  endsWith: '后缀为',
  blank: '为空',
  notBlank: '不为空',
  andCondition: '并且',
  orCondition: '或者'
};
