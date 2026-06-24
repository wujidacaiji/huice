<!-- eslint-disable vue/no-mutating-props -->
<!--操作配置界面-->
<template>
  <el-input
    v-model="filterWord"
    :prefix-icon="Search"
    :placeholder="$t('输入按钮名(或拼音)搜索')"
    clearable
    class="filter-kw"
  />

  <el-scrollbar height="100%">
    <div class="shower-container">
      <div class="title">{{ $t('显示列') }}</div>
      <draggable
        :list="cmds"
        item-key="id"
        @change="onOrderChange"
        drag-class="draging"
        :force-fallback="true"
        :disabled="filterWord"
      >
        <template #item="{ element }">
          <div v-show="checkIsShow(element)" class="cmd-op-item">
            <el-checkbox
              v-model="visibles[element.id]"
              @change="setColumnVisible(element.id)"
            >
              {{ $t(element.label) }}
            </el-checkbox>
            <div class="cmd-op-tip">{{ element.info }}</div>
            <el-icon
              v-show="!filterWord"
              :class="`drag-icon ${filterWord ? 'hide' : ''}`"
              @mouseover="(e: MouseEvent) => showTip(e.currentTarget as HTMLElement, '拖拽排序')"
              @mouseout="hideTip"
            >
              <Icons.easyDraggable />
            </el-icon>
          </div>
        </template>
      </draggable>
    </div>
    <div class="hidder-container">
      <div class="title">{{ $t('隐藏列') }}</div>
      <div
        v-for="element of cmds"
        v-show="checkIsHide(element)"
        class="cmd-op-item"
      >
        <el-checkbox
          v-model="visibles[element.id]"
          @change="setColumnVisible(element.id)"
        >
          {{ $t(element.label) }}
        </el-checkbox>
      </div>
    </div>
  </el-scrollbar>
  <el-tooltip
    ref="tooltipRef"
    :visible="tipVisible"
    :virtual-ref="iconRef"
    virtual-triggering
    :content="tip"
    placement="top"
  />
</template>

<script setup lang="ts">
import { ref } from 'vue';
import {
  ElInput,
  ElCheckbox,
  ElIcon,
  ElScrollbar,
  ElTooltip
} from 'element-plus';
import { Search } from '@element-plus/icons-vue';
import Draggable from 'vuedraggable';
import { CmdbarApi } from '../types';
import { pinyinMatch } from '../../core/CommonInternal';
import { $t } from '../../core/i18n';
import { Icons } from '../../common/Icons';
import { arrayMove } from '../../core/Common';

const props = defineProps<{
  visibles: Record<string, boolean>; // name => visible映射
  setting: CmdbarApi;
}>();

type CMDItem = {
  id: string;
  info?: string;
  label: string;
  show?: boolean;
};

const cmdLabelMap = props.setting.cmdLabelMap();

function sortColumnByVisible() {
  const visibleColumns = [];
  const hiddenColumns = [];
  for (const item of cmdLabelMap) {
    if (item.show) {
      visibleColumns.push(item);
    } else {
      hiddenColumns.push(item);
    }
  }
  return [...visibleColumns, ...hiddenColumns];
}
const sortedCmdLabelList = sortColumnByVisible();

for (let item of sortedCmdLabelList) {
  // eslint-disable-next-line vue/no-mutating-props
  props.visibles[item.id] = item.show;
}

const cmds = ref(sortedCmdLabelList);

// watch(
//   cmds,
//   () => {
//     console.log('1111a', cmds);
//   },
//   {
//     deep: true
//   }
// );

const findLastShowIndex = (currentId: string) => {
  let result = -1;
  for (let i = 0; i < cmds.value.length; i++) {
    const item = cmds.value[i];
    const id = item.id;
    if (id == currentId) {
      continue;
    }
    if (props.visibles[id]) {
      result = i;
    }
  }
  return result;
};

function setColumnVisible(id: string) {
  props.setting.setVisible(id, props.visibles[id], false);

  /**
   * 隐藏/显示要对列的顺序做出调整
   * 每一次操作都会对将新操作的列放入同类列中的最后一项
   * 插入到最后一项涉及到从前往后插和从后往前插两种情况
   * 从后往前插需将toIndex + 1，从前往后不需要
   * eg
   *  arrayMove([0,1,2], 0, 2) => [1,2,0] 符合预期
   *  arrayMove([0,1,2], 2, 0) => [2,0,1] 预期为 [0,2,1]
   */
  let newIndex = -1;
  const currentIndex = cmds.value.findIndex((item) => item.id == id);
  const visible = props.visibles[id];
  if (visible == false) {
    newIndex = cmds.value.length - 1;
  } else {
    const result = findLastShowIndex(id);
    newIndex = result + 1;
  }
  arrayMove(cmds.value, currentIndex, newIndex);
  const evt = {
    moved: {
      element: {
        id
      },
      newIndex
    }
  };
  onOrderChange(evt);
}

// 移动菜单
function onOrderChange(evt: any) {
  props.setting.moveCmd?.(evt.moved.element.id, evt.moved.newIndex);
}

const filterWord = ref('');

const checkIsShow = (element: CMDItem) => {
  const isInSearched = pinyinMatch($t(element.label), filterWord.value);
  if (!isInSearched) {
    return false;
  }
  return props.visibles[element.id];
};

const checkIsHide = (element: CMDItem) => {
  const isInSearched = pinyinMatch($t(element.label), filterWord.value);
  if (!isInSearched) {
    return false;
  }
  return !props.visibles[element.id];
};

const tipVisible = ref(false);
const tooltipRef = ref();
const iconRef = ref();
const tip = ref('');
const showTip = (target: HTMLElement, content: string) => {
  iconRef.value = target;
  tip.value = content;
  tipVisible.value = true;
};
const hideTip = () => {
  tipVisible.value = false;
};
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

.cmd-op-item {
  padding: 2px var(--tabbed-drawer-padding);
  display: flex;
  align-items: center;

  &:hover {
    background-color: var(--easy-hover-bg-color, #f3f4f6);
  }
}

.cmd-op-tip {
  color: #8f959e;
  padding-left: 22px;
}

.drawer-tips {
  padding: 16px;
  font-size: 12px;
  font-weight: 500;
  color: #8f959e;
  display: flex;
  align-items: center;

  .el-icon {
    margin-right: 4px;
    transform: rotate(180deg);
  }
}
.title {
  padding: 16px;
  font-size: 12px;
  font-weight: 500;
  color: #8f959e;
  position: sticky;
  left: 0;
  top: 0;
  background-color: #fff;
  z-index: 2;
}

:deep(.drag-icon) {
  margin-left: auto;
  margin-right: 10px;
  color: var(--easy-tip-font-color, #a7a9ad);
  cursor: pointer;
}
</style>
