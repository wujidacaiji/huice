<!--Form中表格输入项-->
<template>
  <div ref="tableRef" style="display: contents">
    <AgGridVue
      v-loading.lock="loading"
      v-bind="moreCloned"
      :row-data="model[tableName]"
      :column-defs="lastColDefs"
      :default-col-def="defaultColDef"
      :row-selection="rowSelection"
      :header-height="headerHeight"
      :row-height="rowHeight"
      :style="tableStyle"
      :prevent-default-on-context-menu="true"
      :locale-text="localeText"
      :no-rows-overlay-component="noRowsOverlayComponent"
      :suppress-drag-leave-hides-columns="true"
      :suppress-loading-overlay="true"
      :suppress-no-rows-overlay="!noRowsOverlayComponent"
      :suppress-row-click-selection="suppressRowClickSelection"
      :row-multi-select-with-click="rowMultiSelectWithClick"
      :enable-cell-text-selection="true"
      :scrollbar-width="12"
      :class="{
        'ag-theme-balham': true,
        'easy-table': true,
        'auto-rowh': autoHeight
      }"
      :list-style="listStyle"
      :cell-align-top="cellAlignTop"
    >
    </AgGridVue>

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
import { ref, provide, watch } from 'vue';
import { vLoading } from 'element-plus';

import { AgGridVue } from 'ag-grid-vue3';
import { useShareData } from '../core/SharedData';
import {
  GridApi,
  ColDef,
  GridOptions,
  ColumnApi,
  GetRowIdParams,
  RowDragCallback
} from 'ag-grid-community';
import { getTableAnnotations } from '../core/TableUtilInternal';

import { useAgGridExt, localeText } from '../common/tab/AgGridExt';
import { PlainObject } from '../core/types';
import { FormObjectId } from './types';
import { TipError } from '../core/Errors';
import { axiosPost } from '../core/Common';
import { useComplexColumns } from '../common/tab/ComplexColumn';
import {
  TableContextMenu,
  useContextMenu
} from '../common/tab/AgContextMenu.tsx';
import AgGridIndexComponent from '../common/tab/AgGridIndexComponent';
import AgGridTooltip from '../common/tab/AgGridTooltip.vue';
import { useAgGridToolTip } from '../common/tab/AgGridTooltip';
import { getNoRowsOverlayComponent } from '../common/tab/AgNoRowsOverlayComponent';
import { useSummaryRow } from '../common/tab/SummaryRow.tsx';
import {
  useTableColumnSetting,
  useRangeSelect,
  useNextRowFocus
} from '../common/tab/TableSettingUtil';
import { $t } from '../core/i18n';

import * as _ from 'lodash-es';
import useTableFullScrollbar from '../common/tab/useTableFullScrollbar';
import usePinnedFullTable from '../common/tab/usePinnedFullTable';

// 属性定义
const props = withDefaults(
  defineProps<{
    /**
     * ### 表格名称
     * 可以从model中获取表格数据的key，同时也是向后端发起请求数据的key
     * <warning> 同一form下确保改名称唯一
     */
    name: string;
    /**
     * ### 初次渲染时向后端获取数据的url
     * <warning> 需在easy-form中提供objectid
     */
    fetchUrl?: string;

    /**
     * ### 表格列定义 也可以传入一个类
     */
    // eslint-disable-next-line @typescript-eslint/ban-types
    columnDefs: Function;
    /**
     * ### 表格列默认配置
     */
    defaultColDef?: ColDef;
    /**
     * ### 是否显示行序列号
     */
    seq?: boolean;
    /**
     * ### 行选择模式 单选/多选
     */
    rowSelection?: 'single' | 'multiple';
    /**
     * ### 多行选择的时候, 点击行，是否取消之前已经选择的行
     */
    rowMultiSelectWithClick?: boolean;
    /**
     * ### 表头行高设置
     */
    headerHeight?: number;
    /**
     * ### 表内容行高设置
     * <warning> 当设置autoheight后 如果计算得出的行高低于该指定的值时 会取该项指定的值
     */
    rowHeight?: number;
    /**
     * 行能否用鼠标拖着移动
     */
    rowDrag?: boolean | RowDragCallback<any>;
    /**
     * ### 简单列表模式, 不显示表头, 没有边框
     */
    listMode?: boolean;
    /**
     * ### 表格内容右键菜单设置
     */
    contextMenu?: TableContextMenu<any>;
    /**
     * ### 双击行的回调函数
     */
    dblClickHandle?: string;
    /**
     * ### 点击行的时候是否自动选择
     */
    suppressRowClickSelection?: boolean;
    /**
     * ### 单元格是否居顶显示，否则居中
     */
    cellAlignTop?: boolean;
    /**
     * ### 无数据默认消息
     */
    noRowsMessage?: string; // 无数据时显示消息
    /**
     * ### 禁用文本overflow时的tip
     */
    disableOverflowTip?: boolean; // 禁用文本overflow时的tip
    /**
     * ### 是否显示表头配置按钮
     * contextmenu 为表头右键展示配置项
     */
    showConfig?: 'contextmenu' | false;
    /**
     * ### 提交前校验
     * 若为字符串则为数据行为空时错误提示
     * 若为函数则提交前执行该函数 且不以返回值作为校验结果
     */
    validate?:
      | ((tableData: PlainObject[], api: GridApi<any>) => void)
      | string
      | boolean;

    /**
     * ### 更多配置 会将该配置原封不动的放入到ag-table中
     */
    more?: GridOptions<any> & {
      onFormCellChanged?:
        | GridOptions['onCellValueChanged']
        | Record<string, GridOptions['onCellValueChanged']>;
    };
    /**
     * ### 扩展数据, FormTable自己不用
     */
    extension?: Record<string, any>;
    /**
     * ### 范围选择回调函数
     */
    onRangeSelection?: (copyTextStr: string, copyText: string[][]) => void;
    /**
     * ### 禁止表格单元格范围选中
     */
    disabledRangeSelection?: boolean;
  }>(),

  // 属性默认值
  {
    seq: true, // 显示行号

    headerHeight: 38, //
    rowHeight: 32, // 行高, 默认32

    showConfig: 'contextmenu'
  }
);

// 暴露方法
defineExpose({
  /**
   * @deprecated 将下线, 用api替代
   */
  agApi: () => agApi,
  api: () => agApi,

  refreshSummaryRow: () => refreshSummaryRow() // 刷新汇总行
});

// 复制一份more参数, 修改后绑定到组件上
const moreCloned: GridOptions<any> = props.more ? _.clone(props.more) : {};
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

// 来自form源的变更事件
if ((moreCloned as any).onFormCellChanged) {
  const onFormCellChanged = (moreCloned as any).onFormCellChanged;
  const onCellValueChanged = moreCloned.onCellValueChanged;

  // eslint-disable-next-line vue/no-mutating-props
  moreCloned.onCellValueChanged = (event) => {
    onCellValueChanged?.(event);

    if (event.source == 'form') {
      if (_.isFunction(onFormCellChanged)) {
        onFormCellChanged(event);
      } else {
        const field = event.colDef.field!;
        onFormCellChanged[field]?.(event);
      }
    }
  };

  delete (moreCloned as any).onFormCellChanged;
}

// 表格这空的显示的内容
const noRowsOverlayComponent = getNoRowsOverlayComponent(props.noRowsMessage);

const model = useShareData('form', 'model');
// eslint-disable-next-line vue/no-setup-props-destructure
const tableName = props.name;

// 提交查询
let agApi: GridApi<any>;
let columnApi: ColumnApi;

// 提供给单元格子组件, 拼接构造name
provide('formTableName', tableName);

// 显示loading
const loading = ref(false);

if (props.fetchUrl) {
  let objectId = useShareData('form', 'objectId') as FormObjectId;
  const hasObjectId = objectId?.isValid ? objectId.isValid() : !!objectId?.data;

  if (hasObjectId) {
    // EasyForm 两个loading体验不好
    //loading.value = true;

    axiosPost(props.fetchUrl, objectId.data)
      .then((data) => (model[tableName] = data))
      .finally(() => (loading.value = false));
  }
}

// 处理列定义
const { fields, rowId, inputs } = getTableAnnotations(props.columnDefs);

// 是否包含自动高度的
const autoHeight = !!fields.find((e) => e.autoHeight);

// 复制一份, 因为下面要修改数组
let realColDefs: ColDef<any>[] = _.cloneDeep(fields);

const formTableName = useShareData('form', 'name');
// 处理组合列
useComplexColumns('form', formTableName, realColDefs, !props.listMode);

if (rowId) {
  moreCloned.getRowId = (params: GetRowIdParams<PlainObject>) => {
    return '' + params.data[rowId];
  };
}

// 将输入字段提交给form
useShareData('form', 'tables').$(tableName)(() => {
  const fields = inputs ?? [];
  const dataList: any[] = [];
  // 一些字段的默认值, 需要给补上
  let defRow = new (props.columnDefs as new () => PlainObject)();
  defRow = _.pick(defRow, fields);

  agApi.forEachNode((node) => {
    const row = _.pick(node.data, fields);
    _.defaults(row, defRow);

    dataList.push(row);
  });

  if (props.validate !== undefined && props.validate !== false) {
    if (_.isFunction(props.validate)) {
      props.validate(dataList, agApi);
    } else if (dataList.length == 0) {
      if (_.isString(props.validate))
        throw new TipError(props.validate || '请选择货品');
      throw new TipError('请选择货品');
    }
  }

  return dataList;
});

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
    cellClass: 'ft-first-check-col',
    sortable: false
  });
}

// 汇总行
const { enableSummaryRow, refresh: refreshSummaryRow } = useSummaryRow(
  realColDefs,
  moreCloned
);

if (enableSummaryRow) {
  watch(
    () => model[tableName],
    (rows) => refreshSummaryRow(rows || []),
    { immediate: true }
  );
}

// const tableRef = ref();

// range selection支持
const { tableRef } = useAgGridExt(
  {
    canSelectAll: props.rowSelection == 'multiple',
    onRangeSelection: props.onRangeSelection,
    disabled: props.disabledRangeSelection
  },
  moreCloned
);

// 右键菜单
useContextMenu(tableRef, props, moreCloned);
useRangeSelect({
  getTableApi() {
    return agApi;
  },
  getTableDom() {
    return tableRef.value;
  }
});
useTableFullScrollbar(tableRef);
usePinnedFullTable({
  getContainer: () => tableRef.value
});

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
  tableName: formTableName,
  registerApi: true,
  moreCloned,
  disabledConfigColumns: disabledConfigColumns
});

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

const defaultColDef: ColDef = props.defaultColDef ?? {
  //sortable: true,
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

const onGridReady = moreCloned.onGridReady;
moreCloned.onGridReady = (event) => {
  agApi = event.api;
  columnApi = event.columnApi;
  onGridReady?.(event);
};

// 简单列表模式
const listStyle = props.listMode ? '' : undefined;

// 单元格内容居顶
const cellAlignTop = props.cellAlignTop ? '' : undefined;

// tooltip 支持
const virtualPopover = ref<HTMLElement>();
const { tooltipContext, textPreserveSpace, toolTipCustomStyle } =
  useAgGridToolTip(tableRef, virtualPopover);

const tableStyle = `--ag-row-height: ${props.rowHeight - 6}px`;
</script>

<style lang="scss" scoped>
@import '../css/common.scss';
/* https://ag-grid.com/angular-data-grid/global-style-customisation-variables/ */

.easy-table {
  @include table_var;

  flex-grow: 1;
  padding: 0 8px;

  //:deep(.ag-root-wrapper) {
  //border-radius: 8px 8px 0 0;
  //}

  // fix erp2
  :deep(.ag-root-wrapper-body) {
    border-right-width: 0px;
    .ag-header {
      border-radius: 0px;
    }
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
    line-height: var(--ag-row-height);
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

.easy-table[list-style] {
  --ag-range-selection-border-color: transparent !important;
  --ag-row-hover-color: transparent;
  padding-top: 12px;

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

.easy-table[cell-align-top] {
  :deep(.ag-cell-wrapper) {
    padding-top: 8px;
    padding-bottom: 8px;
    align-items: baseline !important;
  }
}

@include table_auto_rowh;
@include table_scrollbar;
</style>
