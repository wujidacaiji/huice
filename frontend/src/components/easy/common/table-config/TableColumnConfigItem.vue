<template>
  <div class="sc-drawer-tips">{{ $t(title) }}</div>
  <draggable
    drag-class="draging"
    :force-fallback="true"
    :disabled="filterWord || onlyChangeShown"
    :list="columns"
    item-key="name"
    @change="onOrderChange"
  >
    <template #item="{ element }">
      <div
        v-if="visibles[element.name] != 'deleted'"
        v-show="checkIsShow(element)"
        class="col-item"
      >
        <el-checkbox
          v-model="visibles[element.name]"
          @change="setColumnVisible(element.name)"
          :disabled="checkIsForbidHideColumns(element.name)"
        >
          {{ element.title }}{{ getColumnGroupName(element) }}
        </el-checkbox>
        <template v-if="isShownColumn">
          <el-icon
            v-show="!filterWord && !onlyChangeShown"
            :class="`drag-icon ${filterWord ? 'hide' : ''}`"
            @mouseover="(e: MouseEvent) => showTip(e.currentTarget, '拖拽排序')"
            @mouseout="hideTip"
          >
            <Icons.easyDraggable />
          </el-icon>

          <!-- 左侧固定列 -->
          <template v-if="pinned[element.name] == 'left' && !onlyChangeShown">
            <el-icon
              class="thumb-icon to-left actived"
              @mouseover="(e: MouseEvent) => showTip(e.currentTarget, '取消固定')"
              @mouseout="hideTip"
            >
              <Icons.easyCmdThumbtack
                @click="cancelColumnPinned(element.name, 'left', false)"
              />
            </el-icon>
            <el-icon
              class="thumb-icon to-right"
              @mouseover="(e: MouseEvent) => showTip(e.currentTarget, '固定至右侧')"
              @mouseout="hideTip"
            >
              <Icons.easyCmdThumbtack
                @click="setColumnPinned(element.name, 'right')"
              />
            </el-icon>
          </template>

          <!-- 显示列 -->
          <template v-if="!pinned[element.name] && !onlyChangeShown">
            <el-icon
              class="thumb-icon to-left"
              @mouseover="(e: MouseEvent) => showTip(e.currentTarget, '固定至左侧')"
              @mouseout="hideTip"
            >
              <Icons.easyCmdThumbtack
                @click="setColumnPinned(element.name, 'left')"
              />
            </el-icon>
            <el-icon
              class="thumb-icon to-right"
              @mouseover="(e: MouseEvent) => showTip(e.currentTarget, '固定至右侧')"
              @mouseout="hideTip"
            >
              <Icons.easyCmdThumbtack
                @click="setColumnPinned(element.name, 'right')"
              />
            </el-icon>
          </template>

          <!-- 右侧固定列 -->
          <template v-if="pinned[element.name] == 'right' && !onlyChangeShown">
            <el-icon
              class="thumb-icon to-left"
              @mouseover="(e: MouseEvent) => showTip(e.currentTarget, '固定至左侧')"
              @mouseout="hideTip"
            >
              <Icons.easyCmdThumbtack
                @click="setColumnPinned(element.name, 'left')"
              />
            </el-icon>
            <el-icon
              class="thumb-icon to-right actived"
              @mouseover="(e: MouseEvent) => showTip(e.currentTarget, '取消固定')"
              @mouseout="hideTip"
            >
              <Icons.easyCmdThumbtack
                @click="cancelColumnPinned(element.name, 'right', false)"
              />
            </el-icon>
          </template>
        </template>
      </div>
    </template>
  </draggable>

  <el-tooltip
    ref="tooltipRef"
    :visible="tipVisible"
    :virtual-ref="iconRef"
    virtual-triggering
    :content="tip"
    placement="top"
  />
</template>

<script lang="ts" setup>
import { ElCheckbox, ElIcon, ElTooltip } from 'element-plus';
import Draggable from 'vuedraggable';
import { pinyinMatch } from '../../core/CommonInternal';
import { $t } from '../../core/i18n';
import { Icons } from '../../common/Icons';
import { ColumnPinnedType } from 'ag-grid-community';
import { TableColumnItem } from './type';

const props = withDefaults(
  defineProps<{
    /**
     * ### 区域标题名称
     */
    title: string;
    /**
     * ### 当前区域固定状态
     */
    pinnedType: 'left' | 'right' | undefined;
    /**
     * ### 筛选词
     */
    filterWord: string;
    /**
     * ### 当前列配置信息
     */
    columns: TableColumnItem[];
    /**
     * ### 当前列显示状态
     */
    visibles: Record<string, boolean | 'deleted'>;
    /**
     * ### 当前列固定状态
     */
    pinned: Record<string, ColumnPinnedType>;
    /**
     * ### 当前区域是否为隐藏列区
     */
    isShownColumn?: boolean;
    /**
     * ### 设置列展示方法
     */
    setColumnVisible: (name: string) => void;
    /**
     * ### 取消列固定方法
     */
    cancelColumnPinned?: (
      name: string,
      from?: 'left' | 'right',
      byHide?: boolean
    ) => void;
    /**
     * ### 设置列固定方法
     */
    setColumnPinned?: (name: string, type: 'left' | 'right') => void;
    /**
     * ### 列排序方法
     */
    onOrderChange?: (evt: any) => void;
    /**
     * ### 禁止隐藏的列
     */
    forbidHideColumns?: string[];
    /**
     * ### 是否仅能控制显示/隐藏
     */
    onlyChangeShown?: boolean;
    /**
     * ### 是否展示所属组名称
     */
    showBelongGroupName?: boolean;
  }>(),
  {
    pinnedType: undefined,
    isShownColumn: true,
    forbidHideColumns: () => []
  }
);

const getColumnGroupName = (item: TableColumnItem) => {
  if (!props.showBelongGroupName) {
    return '';
  }
  if (item.belongGroupName) {
    return ` (${item.belongGroupName})`;
  }
  return '';
};

const checkIsShow = (element: TableColumnItem) => {
  const isInSearched = pinyinMatch(element.title, props.filterWord);
  if (!isInSearched) {
    return false;
  }
  if (props.visibles[element.name] != props.isShownColumn) {
    return false;
  }
  if (props.pinnedType) {
    return props.pinned[element.name] == props.pinnedType;
  }
  if (props.pinnedType == undefined) {
    return !props.pinned[element.name];
  }
  return false;
};

const setColumnVisible = (name: string) => {
  return props.setColumnVisible(name);
};
const cancelColumnPinned = (
  name: string,
  from?: 'left' | 'right',
  byHide?: boolean
) => {
  hideTip();
  return props.cancelColumnPinned?.(name, from, byHide);
};
const setColumnPinned = (name: string, type: 'left' | 'right') => {
  hideTip();
  return props.setColumnPinned?.(name, type);
};
const onOrderChange = (evt: any) => {
  hideTip();
  return props.onOrderChange?.(evt);
};
const checkIsForbidHideColumns = (name: string) => {
  return props.forbidHideColumns.includes(name);
};

const tipVisible = ref(false);
const tooltipRef = ref();
const iconRef = ref();
const tip = ref('');
const showTip = (target: EventTarget | null, content: string) => {
  iconRef.value = target;
  tip.value = content;
  tipVisible.value = true;
};
const hideTip = () => {
  tipVisible.value = false;
};
</script>

<style lang="scss" scoped>
.sc-drawer-tips {
  padding: 16px;
  font-size: 12px;
  font-weight: 500;
  color: #8f959e;
  position: sticky;
  left: 0;
  top: 0;
  background-color: #fff;
  z-index: 2;

  .el-icon {
    top: 2px;
    margin-right: 4px;
    transform: rotate(180deg);
  }
}

.col-item {
  box-sizing: border-box;
  height: 36px;
  padding: 0 var(--tabbed-drawer-padding);
  display: flex;
  align-items: center;
  &:hover {
    background-color: var(--easy-hover-bg-color, #f3f4f6);
  }
  &.draging {
    background: #fff !important;
    box-shadow: 0px 10px 5px var(--easy-hover-bg-color, #f3f4f6);
    opacity: 1 !important;
  }
  :deep(.drag-icon) {
    margin-left: auto;
    margin-right: 10px;
  }
  :deep(.drag-icon),
  :deep(.thumb-icon) {
    color: var(--easy-tip-font-color, #a7a9ad);
    cursor: pointer;
  }
  :deep(.thumb-icon) {
    &.actived {
      color: var(--easy-primary-color, rgb(47, 127, 244));
    }
    &.to-left {
      transform: scale(-1, 1) rotateZ(0deg);
      margin-right: 10px;
    }
    &.to-right {
      transform: scale(-1, 1) rotateZ(180deg);
    }
  }
  :deep(.drag-icon.hide + .thumb-icon) {
    margin-left: auto;
  }
}
</style>
