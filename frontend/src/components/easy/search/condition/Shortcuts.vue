<template>
  <div v-if="!noShortcut" class="command">
    <div v-if="showShortcutNum" class="top-shortcuts-container">
      <el-button
        v-if="canGetShortcutsNumStatus"
        link
        type="primary"
        :icon="Icons.easyRefresh"
        :loading-icon="Icons.easyRefresh"
        :loading="refreshBtnLoading"
        @click="getShortcutsNum"
      >
        更新统计
      </el-button>
      <slot :searchIndex="shortcutsSlotKey" name="shortcuts-top" />
    </div>

    <template
      v-if="
        shortcutList.length ||
        sharedShortcutDatas.length ||
        hasShortcutsSlotContent
      "
    >
      <span class="label">已保存筛选条件：</span>

      <div ref="shortcutsRef" class="shortcuts">
        <ShortcutsItem
          :shortcutNums="shared"
          :shortcut-list="sharedShortcutDatas"
          :active-name="activeName"
          :shortcut-order-change-handle="shortcutOrderChangeHandle"
          :shortcut-order-start-handle="shortcutOrderStartHandle"
          :query-shortcut="queryShortcut"
          :del-shortcut="delShortcut"
          :is-share-type="true"
          :active-share-type="activeShareType"
          :can-edit="editSharedShortcutsRight"
        />
        <ShortcutsItem
          :shortcutNums="common"
          :shortcut-list="shortcutList"
          :active-name="activeName"
          :shortcut-order-change-handle="shortcutOrderChangeHandle"
          :shortcut-order-start-handle="shortcutOrderStartHandle"
          :query-shortcut="queryShortcut"
          :del-shortcut="delShortcut"
          :is-share-type="false"
          :active-share-type="activeShareType"
          :can-edit="true"
        />
      </div>
      <div :key="shortcutsSlotKey" class="shortcuts">
        <slot name="shortcuts" />
      </div>
    </template>
  </div>
</template>

<script lang="ts" setup>
import { ref, useSlots, computed } from 'vue';
import { Icons } from '../../common/Icons';
import { ShortcutItem } from './type';
import ShortcutsItem from './ShortcutsItem.vue';
import {
  canCheckShortcutsNum,
  refreshShortcutsNum
} from '../../core/shortcuts';
import { useShareData } from '../../core/SharedData';
import { PlainObject } from '../../core/types';
import { COMPLEX_VALUE_SIGN } from '../types';

const props = defineProps<{
  /**
   * ### 是否不显示快捷搜索
   */
  noShortcut?: boolean;
  /**
   * ### 快捷搜索拖拽排序回调
   */
  shortcutOrderChangeHandle: (isShareType?: boolean) => void;
  /**
   * ### 快捷搜索拖拽排序开始回调
   */
  shortcutOrderStartHandle: (isShareType?: boolean) => void;
  /**
   * ### 当前选中快捷筛选项名称
   */
  activeName: string;
  /**
   * ### 快捷筛选点击回调
   */
  queryShortcut: (name: string, isShareType?: boolean) => void;
  /**
   * ### 删除快捷筛选回调
   */
  delShortcut: (name: string, isShareType?: boolean) => void;
  /**
   * ### 快捷筛选数据
   */
  shortcutList: ShortcutItem[];
  /**
   * ### 共享的快捷筛选数据
   */
  sharedShortcutDatas: ShortcutItem[];
  /**
   * ### 当前激活项是否为共享快捷筛选项
   */
  activeShareType: boolean;
  /**
   * ### 是否有编辑共享快捷晒先项权限
   */
  editSharedShortcutsRight?: boolean;
  /**
   * ### 是否展示 快捷筛选的更新统计及统计后的数量
   */
  showShortcutNum?: boolean;
}>();

const shortcutsSlotKey = ref(1);

const canGetShortcutsNumStatus = ref(false);

const getCanShortcutsNum = async () => {
  try {
    canGetShortcutsNumStatus.value =
      (await canCheckShortcutsNum()) && props?.showShortcutNum;
  } catch (e) {
    canGetShortcutsNumStatus.value = false;
  }
};
getCanShortcutsNum();

const refreshBtnLoading = ref(false);
type NumItem = {
  name?: string;
  leftMillSeconds?: string;
  recordNum?: number;
};
const common = ref<NumItem[]>([]);
const shared = ref<NumItem[]>([]);
let channel: MessagePort | undefined = undefined;

type NumChangeData = {
  type: 'appendNum' | 'start' | 'done';
  commonData: NumItem[];
  sharedData: NumItem[];
};

const listenerChannel = (e: MessageEvent<NumChangeData>) => {
  const data = e.data;
  if (data.type === 'appendNum') {
    const { commonData, sharedData } = data;
    common.value = [...common.value, ...commonData];
    shared.value = [...shared.value, ...sharedData];
  }
  if (data.type === 'start') {
    refreshBtnLoading.value = true;
  }
  if (data.type === 'done') {
    refreshBtnLoading.value = false;
  }
};

const removeChannelListener = () => {
  if (channel) {
    channel.removeEventListener('message', listenerChannel);
  }
};

const layout = useShareData('search', 'layout');
const fieldInterfaceMap = layout.fieldInterfaceMap;

const transformQueryValue = (shortcutParams: PlainObject) => {
  const hasSettedComplexKeys: string[] = [];
  const transformedValue = Object.keys(shortcutParams).reduce((result, key) => {
    const valueGetter = fieldInterfaceMap?.[key]?.valueGetter;
    if (!valueGetter) {
      if (!hasSettedComplexKeys.includes(key)) {
        result[key] = shortcutParams[key];
      }
      return result;
    }
    const value = valueGetter(shortcutParams[key], shortcutParams);
    if (value?.[COMPLEX_VALUE_SIGN]) {
      const keys = Object.keys(value);
      for (const key of keys) {
        result[key] = value[key];
        hasSettedComplexKeys.push(key);
      }
    } else {
      result[key] = value;
    }
    return result;
  }, {} as PlainObject);
  return transformedValue;
};
const transformQueryValueList = (
  shortcutList: { name: string; params: PlainObject }[] = []
) => {
  const transformedList = shortcutList.map((item) => {
    return {
      name: item.name,
      params: transformQueryValue(item.params)
    };
  });
  return transformedList;
};

const getShortcutsNum = async () => {
  shortcutsSlotKey.value = shortcutsSlotKey.value + 1;
  if (!canGetShortcutsNumStatus.value) return;
  try {
    const shortcutDatas = {
      shared: transformQueryValueList(props.sharedShortcutDatas),
      common: transformQueryValueList(props.shortcutList)
    };
    common.value = [];
    shared.value = [];
    removeChannelListener();
    // 每个请求回来后，立刻更新该部分的数量
    channel = refreshShortcutsNum(shortcutDatas);
    if (channel === undefined) return;
    channel.addEventListener('message', listenerChannel);
  } finally {
    refreshBtnLoading.value = false;
  }
};

const slots = useSlots();

const nodeCheck = (node: any) => {
  if (typeof node.type === 'symbol') {
    const children = node.children;
    if (Array.isArray(children)) {
      for (const child of children) {
        const result = nodeCheck(child);
        if (result) {
          return true;
        }
      }
    } else {
      return nodeCheck(children);
    }
  }
  if (typeof node.type === 'string') {
    return true;
  }
  if (node.type && typeof node.type === 'object') {
    return true;
  }

  if (node.children && typeof node.children === 'string') {
    return node.children && node.children.trim() !== '';
  }
  return false;
};

const hasShortcutsSlotContent = computed(() => {
  if (!slots.shortcuts) return false;

  const vnodes = slots.shortcuts?.();
  if (!vnodes || vnodes.length === 0) {
    return false;
  }
  return vnodes.some((node) => {
    return nodeCheck(node);
  });
});

onUnmounted(() => {
  removeChannelListener();
});
</script>

<style lang="scss">
.command {
  display: flex;
  align-items: center;
  box-sizing: border-box;
  margin: 0 var(--easy-page-padding-x);
  margin-left: 0px;
  margin-bottom: 2px;
  padding-top: 12px;
  font-size: 14px;
  flex-wrap: wrap;
  gap: 8px 0;

  .top-shortcuts-container {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    column-gap: 4px;

    &:has(:nth-child(2)) {
      min-width: 100%;
    }
  }

  .label {
    color: var(--easy-secondary-font-color, #7c7f85);
    white-space: nowrap;
  }

  .shortcuts {
    display: contents;
    align-items: center;
    overflow: visible;
    overflow-x: clip;
    .shortcuts-container {
      display: contents;
    }

    li {
      position: relative;
      list-style: none;
      flex-shrink: 0;
      padding: 2px 4px;
      background: var(--easy-area-bg-color, #f8f8f9);
      border-radius: 2px;
      border: 1px solid var(--easy-dividing-line-bg-color, #e9e9ea);
      color: var(--easy-font-color, #242933);
      margin-right: 8px;
      &.share:not(.active) {
        color: var(--easy-warning-tip-font-color);
        border: 1px solid #fbe1ce;
        background: #fef8f3;
      }

      .deleteIcon {
        position: absolute;
        top: -7px;
        right: -7px;
        display: none;
        font-size: 16px;
      }
    }

    li {
      cursor: pointer;
    }
    span {
      cursor: pointer;
      &:hover {
        background-color: var(--easy-default-selected-bg-color, #eaf2fc);
      }
    }

    li:hover .deleteIcon {
      display: block;
    }

    .active {
      color: var(--easy-primary-color, #327de8) !important;
      background: #f4f8fe !important;
      border: 1px solid currentColor;
    }
  }

  .more {
    flex-shrink: 0;
    line-height: 20px;
    border-radius: 2px;
    padding: 4px 5px;
    background: #eef0f5;
    color: #130f3c;
    cursor: pointer;
    //@include normalFont;
    &:hover {
      color: #2f7ff4;
    }
  }

  .txt-btn {
    color: #2f7ff4;
    font-size: 12px;
  }

  .txt-btn:hover {
    background-color: #eaf2fd;
  }

  :deep(.more-popover) {
    width: 180px !important;
    padding: 12px 0 !important;

    .innerbox {
      max-height: 200px;
      overflow-x: hidden;
      overflow-y: scroll;

      .moreItem {
        height: 32px;
        padding: 0 8px;
        display: flex;
        justify-content: space-between;
        align-items: center;
        flex: 1;

        &:hover {
          background: var(--easy-hover-bg-color, #f3f4f6);
        }
      }

      .activeItem {
        color: #1656d9;
      }

      .more-pointer {
        cursor: pointer !important;
        //@include normalFont;
      }

      .deleteIcon:first-child {
        margin-right: 5px;
      }

      .operate {
        visibility: hidden;
      }

      .moreItem:hover .operate {
        visibility: visible;
      }
    }

    /**   滚动条样式  **/
    .innerbox::-webkit-scrollbar {
      width: 4px;
      height: 4px;
    }

    .innerbox::-webkit-scrollbar-thumb {
      border-radius: 5px;
      box-shadow: inset 0 0 5px rgba(0, 0, 0, 0.2);
      background: rgba(0, 0, 0, 0.2);
    }

    .innerbox::-webkit-scrollbar-track {
      box-shadow: inset 0 0 5px rgba(0, 0, 0, 0.2);
      border-radius: 0;
      background: rgba(0, 0, 0, 0.1);
    }
  }
}
</style>
