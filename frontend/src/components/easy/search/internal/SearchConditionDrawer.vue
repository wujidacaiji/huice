<template>
  <PopupContainer>
    <div class="sc-drawer-cont">
      <el-input
        v-model="filterWord"
        :prefix-icon="Search"
        :placeholder="$t('输入条件名(或拼音)搜索')"
        clearable
        class="filter-kw"
      />

      <el-scrollbar>
        <div class="sc-drawer-tips">{{ $t('显示项(拖拽可排序)') }}</div>
        <draggable
          :list="nameToLabelList"
          item-key="name"
          drag-class="draging"
          :force-fallback="true"
          :disabled="filterWord"
          @change="onOrderChange"
        >
          <template #item="{ element }">
            <div
              v-show="
                pinyinMatch($t(element.label)!, filterWord) &&
                visibleItems[element.name]
              "
              class="sc-cond-item"
            >
              <el-checkbox
                v-model="visibleItems[element.name]"
                @change="setItemVisible(element.name)"
              >
                {{ $t(element.label) }}
              </el-checkbox>
              <el-icon v-show="!filterWord" class="icon">
                <Icons.easyDraggable />
              </el-icon>
            </div>
          </template>
        </draggable>
        <div class="sc-drawer-tips">{{ $t('隐藏项') }}</div>

        <div
          v-for="element of nameToLabelList"
          v-show="
            pinyinMatch($t(element.label)!, filterWord) &&
            !visibleItems[element.name]
          "
          :key="element.name"
          class="sc-cond-item"
        >
          <el-checkbox
            v-model="visibleItems[element.name]"
            @change="setItemVisible(element.name)"
          >
            {{ $t(element.label) }}
          </el-checkbox>
        </div>
      </el-scrollbar>
    </div>

    <template #footer>
      <div class="sc-drawer-footer">
        <el-checkbox
          v-model="checkAll"
          :indeterminate="isIndeterminate"
          @change="handleCheckAllChange"
        >
          {{ $t('全选') }}
        </el-checkbox>
        <el-checkbox
          v-if="fixedConPositionHandle"
          v-model="fixedConditionPosition"
          class="fixed-position-switch"
        >
          {{ $t('筛选区域位置固定') }}
        </el-checkbox>
        <div>
          <el-button @click="restoreDefault">{{ $t('恢复默认') }}</el-button>
          <el-button type="primary" @click="popup.done(true)">
            {{ $t('确定') }}
          </el-button>
        </div>
      </div>
    </template>
  </PopupContainer>
</template>

<script lang="ts" setup>
import { reactive, ref, computed, nextTick } from 'vue';
import {
  ElButton,
  ElCheckbox,
  ElScrollbar,
  ElInput,
  ElIcon
} from 'element-plus';
import { Search } from '@element-plus/icons-vue';
import { usePopup, PopupCtx } from '../../core/EasyPopup';
import Draggable from 'vuedraggable';
import { pinyinMatch } from '../../core/CommonInternal';
import PopupContainer from '../../common/popup/PopupContainer.vue';
import { Icons } from '../../common/Icons';
import { arrayMove } from '../../core/Common';
import { findLastIndex } from 'lodash-es';
import { $t } from '../../core/i18n';

const props = defineProps<{
  layout: () => any;
  popupCtx?: PopupCtx<true>;
}>();

const popup = usePopup(props);

const layout = props.layout();
// 列的name => title映射
const sortedItems = layout.control.sorted;

const isHidden = layout.isHidden;
const showItem = layout.showItem;
const moveItem = layout.moveItem;
const restore = layout.restore;
const fixedConPositionHandle = layout.control.fixedPosition;
const getFixedPosition = layout.control.getFixedPosition;

// 列的name => visible映射
const visibleItems = reactive<Record<string, boolean>>({});

const fixedPosition = getFixedPosition?.();
const fixedConditionPosition = ref(!!fixedPosition);
watch(fixedConditionPosition, (newValue) => {
  fixedConPositionHandle?.(newValue);
});

type LabelItem = {
  name: string;
  label: string;
};
const nameToLabelList = ref<LabelItem[]>(createListByVisible());

// nameToLabelList.value?.forEach(
//   (e) => (visibleItems[e.name] = !isHidden(e.name))
// );

function setItemVisible(name: string) {
  const visible = visibleItems[name];
  showItem(name, visible, false);
  sortListByVisible(name, visible);
  popup.call('fieldChange');
}

// 创建设置初始数据 显示在前隐藏在后
function createListByVisible() {
  const items: LabelItem[] = sortedItems();
  const showItems: LabelItem[] = [];
  const hideItems: LabelItem[] = [];
  items.forEach((e) => {
    const isShow = !isHidden(e.name);
    visibleItems[e.name] = isShow;
    if (isShow) {
      showItems.push(e);
    } else {
      hideItems.push(e);
    }
  });
  return [...showItems, ...hideItems];
}

// 排序元素 将取消掉的元素放到最后边 将勾选上的元素放到已勾选项的最后一个位置
function sortListByVisible(name: string, isShow: boolean) {
  if (!isShow) {
    appendHideItemToListTail(name);
  } else {
    appendShowItemToShowTail(name);
  }
}

function appendHideItemToListTail(name: string) {
  const index = nameToLabelList.value?.findIndex((item) => {
    return item.name == name;
  });
  if (index != -1) {
    moveItemByName(name, nameToLabelList.value.length - 1);
    arrayMove(nameToLabelList.value, index, nameToLabelList.value.length - 1);
  }
}

function appendShowItemToShowTail(name: string) {
  const index = nameToLabelList.value?.findIndex((item) => {
    return item.name == name;
  });
  if (index == -1) {
    return;
  }
  const lastShowIndex = findLastIndex(
    nameToLabelList.value || [],
    (item: LabelItem) => {
      if (item.name == name) {
        return false;
      }
      return !isHidden(item.name);
    }
  );
  moveItemByName(name, lastShowIndex + 1);
  arrayMove(nameToLabelList.value, index, lastShowIndex + 1);
}

// 移动元素
function onOrderChange(evt: any) {
  /**
   * 采用相对位置
   * 即获取排序后的下一个元素的名称 最终将元素插入到下一个元素之前
   * 通过这样避免因数据不一致导致索引不一致 从而排序出错问题
   */
  moveItemByName(
    evt.moved.element.name,
    evt.moved.newIndex,
    evt.moved.newIndex + 1
  );
  popup.call('fieldChange');
}

function moveItemByName(name: string, newIndex: number, toIndex = newIndex) {
  let newItem = nameToLabelList.value[toIndex];
  let newName = newItem?.name;
  // 当点击第一个未选中项时 最后一个选中项和第一个未选中项为同一项 此时取第二个未选中项
  if (name == newName) {
    newItem = nameToLabelList.value[toIndex + 1];
    newName = newItem?.name;
  }
  moveItem(name, newIndex, newName);
}

/// 全选等操作
const checkAll = computed({
  // 是否全选
  get: () => !Object.values(visibleItems).includes(false),
  set: (val) => val
});

const isIndeterminate = computed({
  // 是否有选择项
  get: () => {
    const values = Object.values(visibleItems);
    return values.includes(true) && values.includes(false);
  },
  set: (val) => val
});

const handleCheckAllChange = (show: any) => {
  for (let name in visibleItems) {
    visibleItems[name] = show;
    showItem(name, show, false); // 不立即保存
  }

  showItem('', false);

  popup.call('fieldChange');
};

const restoreDefault = () => {
  restore?.();
  popup.call('fieldChange');

  nextTick(() => popup.done(true));
};

const filterWord = ref('');
</script>

<style lang="scss" scoped>
.sc-drawer-cont {
  height: 100%;
  display: flex;
  flex-direction: column;
}

.filter-kw {
  padding: 12px 16px 0px 16px;

  // fix erp2
  :deep(.el-input__wrapper) {
    box-shadow: 0 0 0 1px var(--el-input-border-color, var(--el-border-color))
      inset;
  }
}

.sc-cond-item {
  box-sizing: border-box;
  height: 36px;
  padding: 0 16px;
  margin-top: 2px;
  display: flex;
  background-color: #fff !important;
  align-items: center;
  &:hover {
    background-color: var(--easy-hover-bg-color, #f3f4f6);
  }
  &.draging {
    background: #fff !important;
    box-shadow: 0px 10px 5px var(--easy-hover-bg-color, #f3f4f6);
    opacity: 1 !important;
  }
  .icon {
    margin-left: auto;
    margin-right: 10px;
  }
}

.sc-drawer-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;

  .el-checkbox__input {
    padding-top: 2px;
  }

  .el-button {
    height: 32px;
    border: var(--el-border);
    border-color: var(--el-button-border-color);
  }
}

:deep(.el-drawer__body) {
  padding: 0;
  overflow: hidden;
}

.sc-drawer-tips {
  box-sizing: border-box;
  padding: 16px;
  font-size: 12px;
  font-weight: 500;
  color: #8f959e;
  position: sticky;
  left: 0;
  top: 0;
  background-color: #fff;
  z-index: 2;
  max-width: calc(100% - 16px);

  .el-icon {
    top: 2px;
    margin-right: 4px;
    transform: rotate(180deg);
  }
}
.fixed-position-switch {
  margin-inline-end: auto;
}
</style>
