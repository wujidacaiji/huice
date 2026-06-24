<template>
  <div class="search-subtable-container" ref="searchSubtableContainer">
    <Splitpanes
      horizontal
      :class="{
        'has-detail': !hideSubTable
      }"
      @resize="resizeHandle"
      @resized="resizedHandle"
    >
      <pane
        class="pane-container main-table-container"
        :size="modelValue"
        :min-size="mainTableMinSize"
      >
        <div>
          <slot
            name="main"
            :orderRowClickHand="orderRowClickHand"
            :rowData="clickedData"
            :getRowStyle="getRowStyle"
          />
        </div>
      </pane>
      <pane class="pane-container sub-table-container" :size="100 - modelValue">
        <div>
          <slot name="sub" :rowData="clickedData" />
        </div>
      </pane>
    </Splitpanes>
  </div>
</template>

<script lang="ts" setup>
import { ref, onMounted, watch } from 'vue';
import { Splitpanes, Pane } from 'splitpanes';
import 'splitpanes/dist/splitpanes.css';
import { useElementSize } from '@vueuse/core';
import { GridApi } from 'ag-grid-community';
import { agGetAllRows } from '../core/TableUtil';
import { PlainObject } from '../core/types';
import tenantLocalStorageAsync from '../core/TenantLocalStorageAsync';

const props = withDefaults(
  defineProps<{
    modelValue?: number;
    extraMainTableHeight?: number;
    hideSubTable?: boolean;
    savePath?: string;
    initialMainTableHeight?: number;
  }>(),
  {
    modelValue: 50,
    extraMainTableHeight: 0,
    hideSubTable: false,
    initialMainTableHeight: 50
  }
);

const searchSubtableContainer = ref();
const mainSearchConditionRef = ref();

const { height: containerHeight } = useElementSize(searchSubtableContainer);
const { height: searchConditonHeight } = useElementSize(mainSearchConditionRef);
const cmdHeight = ref(0);
const searchConditionMarginHeight = 12;
const tablePageHeight = 48;
const mainTableMinSize = ref(0);

watch([containerHeight, searchConditonHeight, cmdHeight], (heightList) => {
  const [containerHeight, searchConditonHeight, cmdHeight] = heightList;
  const minHeight =
    searchConditonHeight +
    cmdHeight +
    searchConditionMarginHeight +
    props.extraMainTableHeight +
    tablePageHeight;
  mainTableMinSize.value = (minHeight / containerHeight) * 100;
});

// 计算著表格最小高度 子表格拖拽高度不能压盖主表格分页器
const calcMainTableMinHeight = () => {
  const container = searchSubtableContainer.value! as HTMLDivElement;
  const searchCondition = container.querySelector(
    '.main-table-container .sc-cont'
  );
  mainSearchConditionRef.value = searchCondition;
  const cmd = container.querySelector('.main-table-container .cb-cont');
  // 功能按钮高度是固定死的
  if (cmd) {
    cmdHeight.value = 56;
  }
};

onMounted(() => {
  calcMainTableMinHeight();
});

const emit = defineEmits(['update:modelValue']);

const resizeHandle = (event: any) => {
  const size = event.panes[0].size;
  emit('update:modelValue', size);
};

const savePath = `search-main-table-percentage-${props.savePath}`;

const resizedHandle = (event: any) => {
  if (!props.savePath) {
    return;
  }
  const size = event.panes[0].size;
  tenantLocalStorageAsync.setItem(savePath, `${size}`);
};

const getSavedHeight = async () => {
  if (!props.savePath) {
    return null;
  }
  const result = await tenantLocalStorageAsync.getItem(savePath);
  if (!result) {
    return null;
  }
  return Number(result);
};

const clickedData = ref<any>();

let api: GridApi<any> | null = null;

const resetHasClickedData = () => {
  if (!api) {
    return [];
  }
  const list = agGetAllRows(api!);
  const hasClickedData: PlainObject[] = [];
  for (const item of list) {
    if (item._row_clicked__) {
      item._row_clicked__ = false;
      hasClickedData.push(item);
    }
  }
  return hasClickedData;
};

const orderRowClickHand = (event: any) => {
  if (event.data.__summary) {
    return;
  }
  api = event.api;
  const hasClickedData = resetHasClickedData();
  clickedData.value = event.data;
  clickedData.value._row_clicked__ = true;
  api?.applyTransaction({
    update: [...hasClickedData, clickedData.value]
  });
};

const getRowStyle = (params: PlainObject) => {
  const hasClick = params.data._row_clicked__;
  return {
    backgroundColor: hasClick ? 'rgba(50, 125, 232, 0.5)' : '#fff'
  };
};

const setClickData = (data: PlainObject) => {
  const hasClickedData = resetHasClickedData();
  clickedData.value = data;
  clickedData.value._row_clicked__ = true;
  api?.applyTransaction({
    update: [...hasClickedData, clickedData.value]
  });
};

const restoreMainTableHeight = (hideSubTableValue: boolean) => {
  if (hideSubTableValue) {
    emit('update:modelValue', 100);
  } else {
    getSavedHeight().then((newHeight: number | null) => {
      if (newHeight == null) {
        emit('update:modelValue', props.initialMainTableHeight);
      } else {
        emit('update:modelValue', newHeight);
      }
    });
  }
};

restoreMainTableHeight(props.hideSubTable);

watch(
  () => props.hideSubTable,
  (newValue) => {
    restoreMainTableHeight(newValue);
  }
);

defineExpose({
  getClickData() {
    return clickedData;
  },
  setClickData,
  getSavedHeight
});
</script>

<style lang="scss" scoped>
.search-subtable-container {
  height: 100%;
  :deep(.splitpanes) {
    .pane-container {
      > div {
        height: 100%;
        display: flex;
        flex-direction: column;
      }
      &.tabs-relative {
        position: relative;
        overflow: visible;
      }
    }
    .splitpanes__splitter {
      display: none;
      &:is(.has-detail .splitpanes__splitter) {
        display: block;
        height: 0px;
        min-height: 0px;
        background-color: var(--easy-primary-color, #327de8);
        overflow: visible;
        position: relative;
        // 将拖拽线向上移动60px 以使其展示在主表格分页上边
        &::after {
          content: '';
          position: absolute;
          display: block;
          width: 100%;
          height: 2px;
          background-color: inherit;
          top: -48px;
        }
      }
    }
  }

  .main-table-container {
    :deep(.sp-cont) {
      padding-bottom: 0px;
    }
  }

  // 这里的目的是如果子表格存在tab头部时 使得tab头部相对这个容器进行定位
  .sub-table-container {
    position: relative;
    overflow: visible;
    :deep(.el-tabs__header.is-top) {
      top: -38px;
      left: 24px;
      width: fit-content;
    }
    :deep(.sp-cont) {
      padding-bottom: 0 !important;
    }
  }
}
</style>
