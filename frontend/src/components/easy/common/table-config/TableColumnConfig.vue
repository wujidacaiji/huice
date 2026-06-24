<!-- eslint-disable vue/no-mutating-props -->
<!--表格上列配置界面-->
<template>
  <el-input
    v-model="filterWord"
    :prefix-icon="Search"
    :placeholder="$t('输入字段名(或拼音)搜索')"
    clearable
    class="filter-kw"
  />
  <div class="config-container">
    <div v-if="columnGroupConfig.length">
      <ColumnGroupConfig
        :columnGroupConfig="columnGroupConfig"
        :columns="columns"
        :visibles="visibles"
        :setColumnVisible="setColumnVisible"
        :filterWord="filterWord"
        :showHiddenColumn="tableCtx.configSubHeader"
      />
    </div>
    <div class="seq" v-if="columnGroupConfig.length"></div>
    <div class="table-column-config-scroll-container">
      <div v-show="!tableCtx.configSubHeader">
        <TableColumnConfigItem
          title="左侧固定列"
          pinnedType="left"
          :filterWord="filterWord"
          :columns="columns"
          :onOrderChange="onOrderChange"
          :visibles="visibles"
          :pinned="pinned"
          :setColumnVisible="setColumnVisible"
          :cancelColumnPinned="cancelColumnPinned"
          :setColumnPinned="setColumnPinned"
          :forbidHideColumns="forbidHideColumns"
          :onlyChangeShown="tableCtx.configSubHeader"
        />
      </div>
      <div>
        <TableColumnConfigItem
          title="中间显示列"
          :filterWord="filterWord"
          :columns="columns"
          :onOrderChange="onOrderChange"
          :visibles="visibles"
          :pinned="pinned"
          :setColumnVisible="setColumnVisible"
          :setColumnPinned="setColumnPinned"
          :forbidHideColumns="forbidHideColumns"
          :onlyChangeShown="tableCtx.configSubHeader"
          :showBelongGroupName="tableCtx.configSubHeader"
        />
      </div>
      <div v-show="!tableCtx.configSubHeader">
        <TableColumnConfigItem
          title="右侧固定列"
          pinnedType="right"
          :filterWord="filterWord"
          :columns="columns"
          :onOrderChange="onOrderChange"
          :visibles="visibles"
          :pinned="pinned"
          :setColumnVisible="setColumnVisible"
          :cancelColumnPinned="cancelColumnPinned"
          :setColumnPinned="setColumnPinned"
          :forbidHideColumns="forbidHideColumns"
          :onlyChangeShown="tableCtx.configSubHeader"
        />
      </div>
      <div v-show="!columnGroupConfig.length">
        <TableColumnConfigItem
          title="隐藏列"
          :filterWord="filterWord"
          :columns="columns"
          :visibles="visibles"
          :pinned="pinned"
          :setColumnVisible="setColumnVisible"
          :isShownColumn="false"
        />
      </div>
    </div>
  </div>
</template>

<script lang="ts" setup>
import { ref } from 'vue';
import { ElInput } from 'element-plus';
import { Search } from '@element-plus/icons-vue';
import { cloneDeep, findLastIndex } from 'lodash-es';
import { $t } from '../../core/i18n';
import { arrayMove } from '../../core/Common';
import { ColumnPinnedType } from 'ag-grid-community';
import TableColumnConfigItem from './TableColumnConfigItem.vue';
import { TableColumnItem, ColumnGroupItem } from './type';
import ColumnGroupConfig from './ColumnGroupConfig.vue';

const props = defineProps<{
  tableCtx: {
    visibles: Record<string, boolean | 'deleted'>;
    pinneds: Record<string, ColumnPinnedType>;
    columns: TableColumnItem[];
    showColumn: (name: string, visible: boolean, save: boolean) => void;
    moveColumn: (name: string, index: number) => void;
    restore: () => void;
    pinneColumn: (
      name: string,
      pinned: ColumnPinnedType,
      save: boolean
    ) => void;
    forbidHideColumns: string[];
    columnGroupConfig?: ColumnGroupItem[];
    configSubHeader?: boolean;
  };
}>();

const getColumns = () => {
  if (!props.tableCtx.configSubHeader) {
    return props.tableCtx.columns;
  }
  const list: TableColumnItem[] = [];
  for (const col of props.tableCtx.columns) {
    if (col.children?.length) {
      list.push(...col.children);
    } else {
      list.push(col);
    }
  }
  return list;
};

const getColumnGroupConfig = () => {
  return props.tableCtx.columnGroupConfig || [];
};

const columns = ref(cloneDeep(getColumns()));
const columnGroupConfig = getColumnGroupConfig();

// eslint-disable-next-line vue/no-setup-props-destructure
const visibles = props.tableCtx.visibles;
// eslint-disable-next-line vue/no-setup-props-destructure
const pinned = props.tableCtx.pinneds;
const forbidHideColumns = props.tableCtx.forbidHideColumns;

const isShown = (name: string) => {
  return visibles[name] === true;
};

// 查找显示列的最后一项的索引位置（排除自身及固定列）
const findLastVisibleIndex = (item: TableColumnItem, currentName: string) => {
  const { name } = item;
  if (!isShown(name)) {
    return false;
  }
  if (name == currentName) {
    return false;
  }
  if (pinned[name]) {
    return false;
  }
  return true;
};

// 调整列顺序 顺序为 左侧固定列/显示列/右侧固定列/隐藏列
function sortColumnByVisible() {
  if (props.tableCtx.configSubHeader) {
    return;
  }
  const pinnedLeftColumns = [];
  const pinnedRightColumns = [];
  const visibleColumns = [];
  const hiddenColumns = [];
  for (const item of columns.value) {
    if (!isShown(item.name)) {
      pinned[item.name] = false;
    }
    if (pinned[item.name] == 'left') {
      pinnedLeftColumns.push(item);
    } else if (pinned[item.name] == 'right') {
      pinnedRightColumns.push(item);
    } else if (isShown(item.name)) {
      visibleColumns.push(item);
    } else {
      hiddenColumns.push(item);
    }
  }
  columns.value = [
    ...pinnedLeftColumns,
    ...visibleColumns,
    ...pinnedRightColumns,
    ...hiddenColumns
  ];
}
sortColumnByVisible();

function changePosition(name: string, currentIndex: number, newIndex: number) {
  if (props.tableCtx.configSubHeader) {
    return;
  }
  arrayMove(columns.value, currentIndex, newIndex);
  const evt = {
    moved: {
      element: {
        name
      },
      newIndex
    }
  };
  onOrderChange(evt);
}

function setColumnVisible(name: string) {
  const visible = visibles[name];
  if (visible == 'deleted') return;
  if (props.tableCtx.configSubHeader) {
    const showColumn = props.tableCtx.showColumn;
    showColumn?.(name, visible, true);
    return;
  }

  /**
   * 隐藏/显示/固定及取消固定要对列的顺序做出调整
   * 每一次操作都会对将新操作的列放入同类列中的最后一项
   * 如显示列固定到左侧，则会将新的固定到左侧的列放入已有左侧固定列的最后一列中
   * 列先后顺序为 左侧固定列/显示列/右侧固定列/隐藏列
   * 插入到最后一项涉及到从前往后插和从后往前插两种情况
   * 从后往前插需将toIndex + 1，从前往后不需要
   * eg
   *  arrayMove([0,1,2], 0, 2) => [1,2,0] 符合预期
   *  arrayMove([0,1,2], 2, 0) => [2,0,1] 预期为 [0,2,1]
   */
  let newIndex = -1;
  const currentIndex = columns.value.findIndex((item) => item.name == name);
  if (visible == false) {
    cancelColumnPinned(name, undefined, true);
    newIndex = columns.value.length - 1;
  } else {
    const result = findLastIndex(columns.value, (item) => {
      return findLastVisibleIndex(item, name);
    });
    newIndex = result + 1;
  }
  const showColumn = props.tableCtx.showColumn;
  showColumn?.(name, visible, false);
  changePosition(name, currentIndex, newIndex);
}

function setColumnPinned(name: string, type: 'left' | 'right') {
  const currentIndex = columns.value.findIndex((item) => item.name == name);
  const result = findLastIndex(
    columns.value,
    (item) => pinned[item.name] == type
  );
  let newIndex: number = 0;
  if (type == 'right' && result == -1) {
    const hideKeys = Object.keys(visibles).filter((key) => !isShown(key));
    const hideLength = hideKeys.length;
    newIndex = columns.value.length - 1 - hideLength;
  } else {
    newIndex = type == 'left' ? result + 1 : Math.max(result, 0);
  }
  const pinneColumn = props.tableCtx.pinneColumn;
  pinneColumn?.(name, type, false);
  changePosition(name, currentIndex, newIndex);
}

function cancelColumnPinned(
  name: string,
  from?: 'left' | 'right',
  byHide?: boolean
) {
  let currentIndex = 0;
  let newIndex = 0;
  if (!byHide) {
    currentIndex = columns.value.findIndex((item) => item.name == name);
    const result = findLastIndex(columns.value, (item) => {
      return findLastVisibleIndex(item, name);
    });
    newIndex = from == 'left' ? Math.max(result, 0) : result + 1;
  }
  const pinneColumn = props.tableCtx.pinneColumn;
  pinneColumn?.(name, null, !byHide);
  if (!byHide) {
    changePosition(name, currentIndex, newIndex);
  }
}

// 移动元素
function onOrderChange(evt: any) {
  const moveColumn = props.tableCtx.moveColumn;
  moveColumn?.(evt.moved.element.name, evt.moved.newIndex);
}

const filterWord = ref('');
</script>

<style lang="scss" scoped>
.filter-kw {
  padding: var(--tabbed-drawer-padding);
  padding-top: 12px;
  padding-bottom: 0px;

  // fix erp2
  :deep(.el-input__wrapper) {
    box-shadow: 0 0 0 1px var(--el-input-border-color, var(--el-border-color))
      inset;
  }
}

.config-container {
  height: calc(100% - 65px);
  display: flex;
  flex-direction: row;
  gap: 5px;
  .seq {
    height: calc(100% - 35px);
    margin-top: 30px;
    width: 1px;
    background-color: var(--easy-dividing-line-bg-color, #e9e9ea);
  }
  > div:not(.seq) {
    height: 100%;
    flex: 1;
    min-width: 0;
    container-type: inline-size;
  }
  .table-column-config-scroll-container {
    overflow: auto;
    &::after {
      position: fixed;
      top: 93px;
      display: block;
      width: 100%;
      height: 40px;
      background-color: transparent;
      content: '';
      z-index: 2;
    }
  }
}
</style>
