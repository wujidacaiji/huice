<!--数据表格-->
<template>
  <div
    ref="tableRef"
    class="dt-cont"
    :listStyle="listStyle"
    :cellAlignTop="cellAlignTop"
  >
    <AgGridVue
      v-bind="moreCloned"
      :row-data="data"
      :style="tableStyle"
      :column-defs="lastColDefs"
      :default-col-def="defaultColDef"
      :row-selection="rowSelection"
      :header-height="headerHeight"
      :row-height="rowHeight"
      :suppress-row-click-selection="suppressRowClickSelection"
      :row-multi-select-with-click="rowMultiSelectWithClick"
      :enable-cell-text-selection="false"
      :locale-text="localeText"
      :suppress-drag-leave-hides-columns="true"
      :prevent-default-on-context-menu="true"
      :suppress-loading-overlay="true"
      :no-rows-overlay-component="noRowsOverlayComponent"
      :suppress-no-rows-overlay="!noRowsOverlayComponent"
      :scrollbar-width="12"
      multi-sort-key="ctrl"
      :class="{
        'ag-theme-balham': true,
        'easy-table': true,
        'auto-rowh': autoHeight
      }"
      @cell-focused="onCellFocused"
    >
    </AgGridVue>

    <div v-if="!noFoot" class="footer">
      <div class="slot">
        <span v-if="selectRowCount" class="pagination_slot_box">
          已选&nbsp;<span style="color: orange">{{ selectRowCount }}</span
          >&nbsp;条&nbsp;&nbsp;&nbsp;
          <span
            v-if="!disableSelectionCancel && selectRowCount > 1"
            class="cancel_checked_lines"
            @click="cancelSelect"
            >取消选择&nbsp;&nbsp;</span
          >
        </span>

        <slot />
      </div>
    </div>

    <AgGridTooltip
      v-if="!disableOverflowTip"
      :virtual-ref="virtualPopover"
      :tooltip-text="tooltipContext"
      :text-preserve-space="textPreserveSpace"
      :tool-tip-custom-style="toolTipCustomStyle"
    />
  </div>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue';
import { AgGridVue } from 'ag-grid-vue3';
import { useAgGridExt, localeText } from './tab/AgGridExt';
import { PlainObject } from '../core/types';
import { useAgGridToolTip } from './tab/AgGridTooltip';
import { useComplexColumns } from '../common/tab/ComplexColumn';

import {
  GridApi,
  ColumnApi,
  ColDef,
  GridOptions,
  GetRowIdParams,
  SelectionChangedEvent,
  RowDragCallback
} from 'ag-grid-community';

import { getTableAnnotations } from '../core/TableUtilInternal';
import AgGridIndexComponent from './tab/AgGridIndexComponent';
import { clone, cloneDeep } from 'lodash-es';
import {
  useTableColumnSetting,
  useRangeSelect,
  useNextRowFocus
} from './tab/TableSettingUtil';
// import { getUiTheme } from '../core/uiTheme';
import { $t } from '../core/i18n';
import { getNoRowsOverlayComponent } from './tab/AgNoRowsOverlayComponent';
import { useShareData } from '../core/SharedData';
import useTableFullScrollbar from '../common/tab/useTableFullScrollbar';
import usePinnedFullTable from '../common/tab/usePinnedFullTable';
import useCellEdit from './tab/useCellEdit';

// 属性定义
const props = withDefaults(
  defineProps<{
    // 表格名称
    name: string;

    // 数据
    data?: PlainObject[];

    // 列定义, 也可以是一个类名
    // eslint-disable-next-line @typescript-eslint/ban-types
    columnDefs: Function;

    defaultColDef?: ColDef;

    // 显示行号否？
    seq?: boolean;

    // 单选还是多选
    rowSelection?: 'single' | 'multiple';

    // 点击行的时候是否自动选择
    suppressRowClickSelection?: boolean;

    // 多行选择的时候, 点击行，是否取消之前已经选择的行
    rowMultiSelectWithClick?: boolean;

    // freeSelectText?: boolean; // 自由选择单元格文本

    cellAlignTop?: boolean; // 单元格居顶(否则居中)

    // 表头行高
    headerHeight?: number;

    // 行高
    rowHeight?: number;

    /**
     * 行能否用鼠标拖着移动
     */
    rowDrag?: boolean | RowDragCallback<any>;

    disableSelectionCancel?: boolean; // 是否显示底部“取消选择”操作

    disableOverflowTip?: boolean; // 禁用文本overflow时的tip

    /**
     * 简单列表模式
     */
    listMode?: boolean;

    /**是否向SearchPanel注册Api */
    registerApi?: boolean;

    // 更多配置
    more?: GridOptions<any>;
    //不显示底部选择
    noFoot?: boolean;

    noRowsMessage?: string;
    /**
     * ### 禁止表格单元格范围选中
     */
    disabledRangeSelection?: boolean;
  }>(),

  // 属性默认值
  {
    data: () => [],
    seq: true, // 显示行号

    headerHeight: 35,
    rowHeight: 32, // 行高, 默认32
    defaultColDef: undefined,
    rowSelection: undefined,
    suppressRowClickSelection: undefined,
    rowMultiSelectWithClick: undefined,
    more: undefined,
    noFoot: false
    // freeSelectText: getUiTheme('freeSelectTableText')
  }
);

// 解决deep 变更(不知道有没别的方法)
const data = computed(() => (props.data ? [...props.data] : []));

// 复制一份more参数, 修改后绑定到组件上
const moreCloned: GridOptions<any> = props.more ? clone(props.more) : {};
moreCloned.getRowId = undefined;
moreCloned.suppressRowClickSelection = undefined;
moreCloned.rowMultiSelectWithClick = undefined;

if (props.rowDrag) {
  moreCloned.suppressMoveWhenRowDragging = true;
  // 默认为true
  if (moreCloned.rowDragManaged === undefined) {
    moreCloned.rowDragManaged = true;
  }
}

useNextRowFocus({
  containerGetter: () => tableRef.value,
  apiGetter: () => agApi,
  tableMore: moreCloned
});
const tableSetting = useShareData('table', 'setting');
const { onCellFocused } = useCellEdit({
  containerGetter: () => tableRef.value,
  apiGetter: () => agApi,
  tableSettingGetter: () => tableSetting,
  tableMore: moreCloned
});
// 暴露方法
defineExpose({
  // 将下线
  agApi: () => agApi,
  api: () => agApi
});

// ag-grid
let agApi: GridApi<any>;
let columnApi: ColumnApi;

// 处理列定义
let realColDefs: ColDef<any>[]; //
{
  const { fields, rowId } = getTableAnnotations(props.columnDefs);
  realColDefs = fields;
  if (rowId) {
    moreCloned.getRowId = (params: GetRowIdParams<PlainObject>) => {
      return '' + params.data[rowId];
    };
  }
}

// 是否包含自动高度的
const autoHeight = !!realColDefs.find((e) => e.autoHeight);

// 复制一份, 因为下面要修改数组
realColDefs = cloneDeep(realColDefs);

// 处理响应式列
// useAgColumnReactive(realColDefs, moreCloned, {}, []);

// 处理组合列
useComplexColumns('data', props.name, realColDefs, !props.listMode);

// 添加行号列
if (props.seq) {
  realColDefs.unshift({
    field: '__seq',
    headerName: $t('序号'),
    sortable: false,
    maxWidth: 53 + (props.rowDrag ? 16 : 0),
    pinned: 'left',
    suppressMovable: true,
    rowDrag: props.rowDrag,
    cellStyle: { textAlign: 'right' },
    cellRenderer: AgGridIndexComponent
  });
}

if (props.rowSelection) {
  realColDefs.unshift({
    field: '__checkbox',
    headerName: '',
    maxWidth: 45,
    pinned: 'left',
    suppressMovable: true,
    checkboxSelection: true,
    showDisabledCheckboxes: true,
    headerCheckboxSelection: props.rowSelection !== 'single',
    cellClass: 'dt-first-check-col',
    sortable: false
  });
}

// 列的默认认设置
const defaultColDef: ColDef = props.defaultColDef ?? {
  sortable: true,
  unSortIcon: true,
  lockPinned: true,
  resizable: true,
  cellStyle: function (params) {
    if (
      typeof params.value === 'number' &&
      !params.column.getColDef().cellRenderer
    ) {
      return { textAlign: 'right' };
    } else {
      return null;
    }
  }
};

// 选中的行数
const selectRowCount = ref(0);
const onSelectionChanged = moreCloned.onSelectionChanged;
moreCloned.onSelectionChanged = (event: SelectionChangedEvent) => {
  let count = 0;
  event.api.forEachNode((node) => (count += node.isSelected() ? 1 : 0));
  selectRowCount.value = count;

  onSelectionChanged?.(event);
};

// 取消选择
function cancelSelect() {
  agApi.deselectAll();
}

const onSortChanged = moreCloned.onSortChanged;
moreCloned.onSortChanged = (event) => {
  if (props.seq) {
    // 刷新行号
    agApi.forEachNodeAfterFilterAndSort((node) => {
      node.setDataValue('__seq', node.rowIndex! + 1);
    });
  }

  onSortChanged?.(event);
};

const noRowsOverlayComponent = getNoRowsOverlayComponent(props.noRowsMessage);

const onGridReady = moreCloned.onGridReady;
moreCloned.onGridReady = (event) => {
  agApi = event.api;
  columnApi = event.columnApi;

  onGridReady?.(event);
};

const onVirtualRowRemoved = moreCloned.onVirtualRowRemoved;
moreCloned.onVirtualRowRemoved = (event) => {
  updateSelection();
  onVirtualRowRemoved?.(event);
};

const onVirtualColumnsChanged = moreCloned.onVirtualColumnsChanged;
moreCloned.onVirtualColumnsChanged = (event) => {
  updateSelection();
  onVirtualColumnsChanged?.(event);
};

// 按键copy
// function onCellKeyDown(event: CellEvent<any>) {
//   if (!props.freeSelectText && event.type == 'cellKeyDown') {
//     const evt = event.event! as KeyboardEvent;
//     if ((evt.ctrlKey || evt.metaKey) && evt.key == 'c') {
//       const text = selectionText();
//       copyClipboard(text);
//     }
//   }
// }

// if (props.registerApi) {
//   // 提供 table 访问上下文, 共command使用
//   const tableCtx = useShareData('table', 'ctx');

//   // 给列表配置提供api
//   if (tableCtx) {
//     // 提供api
//     tableCtx.$('api')(() => agApi);
//   }
// }
const disabledConfigColumns = !useShareData('table', 'setting')
  ?.showColumnConfig;
const { lastColDefs } = useTableColumnSetting({
  realColDefs,
  getColumnApi() {
    return columnApi;
  },
  getAgApi() {
    return agApi;
  },
  tableName: props.name,
  registerApi: props.registerApi,
  moreCloned,
  disabledConfigColumns: disabledConfigColumns
});

usePinnedFullTable({
  getContainer: () => tableRef.value
});

const tableStyle = `--ag-row-height: ${props.rowHeight - 6}px`;

// 自由选择单元格文字
// const freeSelect = props.freeSelectText ? '' : undefined;

// 简单列表模式
const listStyle = props.listMode ? '' : undefined;

// 单元格内容居顶
const cellAlignTop = props.cellAlignTop ? '' : undefined;

// range selection支持
const { tableRef, updateSelection } = useAgGridExt(
  {
    canSelectAll: props.rowSelection == 'multiple',
    disabled: props.disabledRangeSelection
  },
  moreCloned
);

// tooltip 支持
const virtualPopover = ref<HTMLElement>();
const { tooltipContext, textPreserveSpace, toolTipCustomStyle } =
  useAgGridToolTip(tableRef, virtualPopover);
useRangeSelect({
  getTableApi() {
    return agApi;
  },
  getTableDom() {
    return tableRef.value;
  }
});
useTableFullScrollbar(tableRef);
</script>

<style lang="scss" scoped>
@import '../css/common.scss';
/* https://ag-grid.com/angular-data-grid/global-style-customisation-variables/ */
.dt-cont {
  flex-grow: 1;
  display: flex;
  flex-direction: column;
  background-color: white;

  .footer {
    display: flex;
    height: 48px;
    padding: 0 12px;
    justify-content: center;
    user-select: none;
    &:not(.pagination):not(:has(.slot :first-child)) {
      height: 0px;
    }

    .slot {
      height: 100%;
      flex-grow: 1;
      padding: 0 12px;
      display: flex;
      align-items: center;
    }

    :deep(.el-pagination) {
      --el-pagination-button-height: 26px;

      overflow-x: hidden;
    }
  }
}

.easy-table {
  @include table_var;

  flex-grow: 1;
  padding: 0 12px;

  :deep(.ag-root-wrapper) {
    border-radius: 2px 2px 0 0;
  }

  :deep(.ag-cell-wrapper) {
    display: flex;
    align-items: center;
    min-height: 100%;
    height: unset;
    width: 100%;
  }

  :deep(.ag-cell-auto-height .ag-cell-wrapper) {
    //确保autoHeight收缩时迅速
    min-height: unset !important;
  }

  :deep(.ag-cell-auto-height.ag-cell-wrap-text .ag-cell-wrapper) {
    position: relative;
    top: 50%;
    transform: translateY(-50%);
  }

  :deep(.ag-cell-wrapper.ag-row-group),
  :deep(.ag-cell-inline-editing .ag-cell-wrapper) {
    align-items: flex-start;
  }

  :deep(.ag-row) {
    line-height: var(--ag-row-height) !important;
  }

  :deep(.ag-sort-indicator-icon) {
    color: rgba(51, 51, 51, 0.54);
  }

  :deep(.ag-pinned-right-header),
  :deep(.ag-pinned-right-cols-container) {
    box-shadow: #0000000f -4px 3px 4px;
  }

  :deep(.ag-selection-checkbox) {
    height: var(--ag-row-height);
  }

  @include table_row;

  :deep([col-id='__seq']) .ag-row-drag {
    margin-right: 0px !important;
  }
}

@include table_auto_rowh;

.dt-cont[listStyle] {
  padding-top: 12px;

  .easy-table {
    --ag-range-selection-border-color: transparent !important;
    --ag-row-hover-color: transparent;

    :deep(.ag-header) {
      display: none;
    }

    :deep(.ag-center-cols-viewport) {
      overflow: hidden;
    }

    :deep(.ag-root-wrapper) {
      border: none;
    }

    :deep(.ag-row) {
      border-bottom-style: none;
    }

    :deep(.ag-row-hover) {
      background-color: transparent;
    }

    :deep(.ag-cell) {
      border-right-style: none;
    }
  }
}

// .dt-cont[freeSelect] {
//   .easy-table {
//     --ag-range-selection-border-color: #e6e9ef;

//     :deep(.ag-cell) {
//       line-height: normal !important;
//     }
//   }
// }

.dt-cont[cellAlignTop] {
  :deep(.ag-cell-wrapper) {
    padding-top: 8px;
    padding-bottom: 8px;
    align-items: baseline !important;
  }
}

.pagination_slot_box {
  vertical-align: middle;
  // padding-left: 8px;
}

.cancel_checked_lines {
  font-size: 12px;
  color: #02adf1;
  cursor: pointer;
}
@include table_scrollbar;
</style>

<style lang="scss">
.dt-first-check-col {
  padding: 0 !important;

  .ag-selection-checkbox {
    margin: 0 !important;
    height: 100% !important;

    .ag-checkbox {
      height: 100%;
      padding: 0;

      .ag-checkbox-input-wrapper {
        width: 45px;
        height: calc(100% + 2px);
        margin-top: -1px;
        margin-left: -1px;
        background-color: transparent;
      }

      .ag-checkbox-input-wrapper::before,
      .ag-checkbox-input-wrapper::after {
        position: absolute;
        top: 50% !important;
        right: 50% !important;
        left: unset !important;
      }

      .ag-checkbox-input-wrapper::before {
        transform: translate(50%, -50%) !important;
      }

      .ag-checkbox-input-wrapper::after {
        margin-top: -2px;
        transform: translate(50%, -50%) rotate(45deg) scale(1.4) !important;
      }
    }
  }
}
</style>
