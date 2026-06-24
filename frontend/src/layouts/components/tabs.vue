<template>
  <div class="tabs-wrapper">
    <div ref="tabContRef" class="tab-cont">
      <draggable
        ref="tabNavRef"
        :model-value="openedMenus"
        role="tablist"
        tag="div"
        draggable=".draggbale-cls"
        class="tab-nav-list"
        :style="{
          transform: `translate(${transformLeft}px, 0px)`,
          transition: clearAnimation ? 'none' : undefined,
        }"
        v-bind="{
          animation: 150,
          group: 'tabNav',
        }"
        :item-key="(key: string) => key"
        :move="dragMoveCallback"
        @change="onDragChange"
      >
        <template #item="{ element: tabKey }">
          <div
            :ref="(el: any) => setTabNavRef(tabKey)(el)"
            :key="tabKey"
            :data-key="tabKey"
            :data-pinned="!isMenuPinned(tabKey)"
            role="tab"
            class="tab-item"
            :class="{
              active: tabKey == activeMenuKey,
              'draggbale-cls': !menuMap[tabKey]?.hideTabMenu,
            }"
            @click="handleActivateTab(tabKey)"
            @contextmenu.prevent="!menuMap[tabKey]?.hideTabMenu && showContextMenu(tabKey)"
          >
            <el-icon class="prefix-icon">
              <Document />
            </el-icon>
            <span class="title">{{ menuMap[tabKey]?.title || 'hello' }}</span>

            <button class="append-btn">
              <el-icon
                v-if="!menuMap[tabKey]?.hideTabMenu"
                @click.stop="handleTabClose(tabKey)"
              >
                <Close />
              </el-icon>
            </button>
          </div>
        </template>
      </draggable>
    </div>

    <el-dropdown
      ref="moreDropdownRef"
      placement="bottom-start"
      class="tab-dropdown tab-more"
      :teleported="false"
      :hide-on-click="true"
      :style="{ visibility: hiddenTabs.length ? 'visible' : 'hidden' }"
      @command="handleMoreMenuClick"
    >
      <button class="more-tab-btn">
        <el-icon><ArrowDown /></el-icon>
      </button>
      <template #dropdown>
        <el-dropdown-menu>
          <template v-for="item in openedMenus" :key="item">
            <el-dropdown-item
              v-if="hiddenTabs.includes(item)"
              :command="item"
              :class="{ active: item == activeMenuKey }"
            >
              {{ menuMap[item]?.title }}
              <el-icon v-if="!menuMap[item]?.hideTabMenu" @click.stop="handleTabClose(item)">
                <Close />
              </el-icon>
            </el-dropdown-item>
          </template>
        </el-dropdown-menu>
      </template>
    </el-dropdown>

    <el-dropdown
      ref="contextMenuRef"
      split-button
      class="tab-dropdown tab-contextmenu"
      trigger="contextmenu"
      placement="bottom-start"
      :teleported="false"
      @command="handleContextMenu"
    >
      <span />
      <template #dropdown>
        <el-dropdown-menu>
          <el-dropdown-item command="close">关闭当前</el-dropdown-item>
          <el-dropdown-item command="closeOther">关闭其他</el-dropdown-item>
          <el-dropdown-item command="switchPin">
            {{ isMenuPinned(contextClickTab ?? '') ? '取消固定' : '固定到顶栏' }}
          </el-dropdown-item>
        </el-dropdown-menu>
      </template>
    </el-dropdown>
  </div>
</template>
<script setup lang="ts">
import { ref, Ref } from 'vue';
import { Document, Close, ArrowDown } from '@element-plus/icons-vue';
import { MenuTabContext } from '../hooks/menu-tab';
import draggable from 'vuedraggable';
import { useResizeObserver } from '@vueuse/core';
import useTouchMove from './use-touch-move';

const props = defineProps<{
  menuTabContext: MenuTabContext;
}>();

const menuTabContext = props.menuTabContext;
const menuMap = menuTabContext.menuMap as any;
const openedMenus = menuTabContext.openedMenus as any;
const activeMenuKey = menuTabContext.activeMenuKey as any;
const isMenuPinned = menuTabContext.isMenuPinned;

const tabContRef = ref<HTMLDivElement>();
const [setTabNavRef, tabsRef] = useRefs();

const tabNavRef = ref<any>();
const tabSizeMap = ref<
  Map<
    string,
    {
      width: number;
      left: number;
    }
  >
>(new Map());
const transformLeft = ref(0);
const wrapperWidth = ref(0);
const wrapperScrollWidth = ref(0);
const visibleStart = ref(0);
const visibleEnd = ref(0);

const hiddenTabs = computed(() => [
  ...openedMenus.value.slice(0, visibleStart.value),
  ...openedMenus.value.slice(visibleEnd.value + 1),
]);

const moreDropdownRef = ref();
const contextMenuRef = ref();
let triggeringElementRef: Ref<HTMLElement | undefined>;
const contextClickTab = ref<string>();

function dragMoveCallback(evt: {
  draggedContext: { element: any; index: number; futureIndex: number };
}) {
  if (
    isMenuPinned(evt.draggedContext.element) &&
    !isMenuPinned(openedMenus.value[evt.draggedContext.futureIndex])
  ) {
    return false;
  }
  if (
    !isMenuPinned(evt.draggedContext.element) &&
    isMenuPinned(openedMenus.value[evt.draggedContext.futureIndex])
  ) {
    return false;
  }
}

function onDragChange({ moved }: { moved: { element: any; oldIndex: number; newIndex: number } }) {
  if (moved) {
    menuTabContext.updateOpenedMenuPosition(moved.element, moved.oldIndex, moved.newIndex);
  }
}

function showContextMenu(key: string) {
  const tab = tabsRef.value.get(key);
  if (tab) {
    contextClickTab.value = key;
    triggeringElementRef.value = tab as HTMLElement;
    contextMenuRef.value?.handleOpen();
  } else {
    contextClickTab.value = undefined;
  }
}

function handleContextMenu(cmd: string) {
  if (!contextClickTab.value) return;
  switch (cmd) {
    case 'close':
      menuTabContext.removeMenuFromTab(contextClickTab.value);
      break;
    case 'closeOther':
      menuTabContext.removeMenusFromTabExcept(contextClickTab.value);
      break;
    case 'switchPin':
      const pinned = isMenuPinned(contextClickTab.value);
      menuTabContext.changeTabPinnedState(contextClickTab.value, !pinned);
      break;
  }
  contextClickTab.value = undefined;
}

const handleActivateTab = (activeKey: any) => {
  menuTabContext.openMenuInTab(activeKey);
};

const handleMoreMenuClick = (key: string) => {
  moreDropdownRef.value?.handleClose();
  setTimeout(() => {
    handleActivateTab(key);
    scrollToTab();
  }, 50);
};

const handleTabClose = (tabKey: string) => {
  if (isMenuPinned(tabKey)) {
    menuTabContext.changeTabPinnedState(tabKey, false);
  } else {
    menuTabContext.removeMenuFromTab(tabKey);
  }
};

onMounted(() => {
  triggeringElementRef = toRef(contextMenuRef.value, 'triggeringElementRef');
});

watchEffect(() => {
  let transformSize: number = Math.abs(transformLeft.value);
  const DEFAULT_SIZE = { width: 0, left: 0 };
  const tabsVal = openedMenus.value;
  if (!tabsVal.length) {
    return ([visibleStart.value, visibleEnd.value] = [0, 0]);
  }

  const len = tabsVal.length;
  let endIndex = len;
  for (let i = 0; i < len; i += 1) {
    const offset = tabSizeMap.value.get(tabsVal[i]) || DEFAULT_SIZE;
    if (offset.left + offset.width > transformSize + wrapperWidth.value) {
      endIndex = i - 1;
      break;
    }
  }
  let startIndex = 0;
  for (let i = len - 1; i >= 0; i -= 1) {
    const offset = tabSizeMap.value.get(tabsVal[i]) || DEFAULT_SIZE;
    if (offset.left < transformSize) {
      startIndex = i + 1;
      break;
    }
  }

  return ([visibleStart.value, visibleEnd.value] = [startIndex, endIndex]);
});

const alignInRange = (value: number) => {
  const transformMin = Math.min(0, wrapperWidth.value - wrapperScrollWidth.value);
  const transformMax = 0;
  if (value < transformMin) {
    return transformMin;
  }
  if (value > transformMax) {
    return transformMax;
  }
  return value;
};

const activeTabOffset = computed(
  () =>
    tabSizeMap.value.get(activeMenuKey.value || '') || {
      width: 0,
      left: 0,
    }
);

const touchMovingRef = ref<any>();
const clearAnimation = ref(0);
const clearTouchMoving = () => {
  clearTimeout(touchMovingRef.value);
};
watch(clearAnimation, () => {
  clearTouchMoving();
  if (clearAnimation.value) {
    touchMovingRef.value = setTimeout(() => {
      clearAnimation.value = 0;
    }, 100);
  }
});

const onListHolderResize = () => {
  wrapperScrollWidth.value = tabNavRef.value?.targetDomElement?.offsetWidth || 0;
  wrapperWidth.value = tabContRef.value?.offsetWidth || 0;

  const newSizes: Map<
    string,
    {
      width: number;
      left: number;
    }
  > = new Map();
  openedMenus.value.forEach((key: string) => {
    const tabNode = tabsRef.value.get(key) as HTMLElement;
    if (tabNode) {
      newSizes.set(key, {
        width: tabNode.offsetWidth,
        left: tabNode.offsetLeft,
      });
    }
  });
  tabSizeMap.value = newSizes;
};

useTouchMove(tabContRef, (offsetX) => {
  if (wrapperWidth.value >= wrapperScrollWidth.value) {
    return false;
  }
  contextMenuRef.value?.handleClose();
  const newTransformLeft = transformLeft.value + offsetX;
  transformLeft.value = alignInRange(newTransformLeft);
  clearTouchMoving();
  clearAnimation.value = Date.now();
  return true;
});

useResizeObserver(tabContRef, onListHolderResize);

const scrollToTab = (key: string = activeMenuKey.value || '') => {
  const tabOffset = tabSizeMap.value.get(key) || {
    width: 0,
    left: 0,
  };
  let newTransform = transformLeft.value;
  if (tabOffset.left < -transformLeft.value) {
    newTransform = -tabOffset.left;
  } else if (tabOffset.left + tabOffset.width > -transformLeft.value + wrapperWidth.value) {
    newTransform = -(tabOffset.left + tabOffset.width - wrapperWidth.value);
  }
  transformLeft.value = alignInRange(newTransform);
};

watch(
  [() => activeMenuKey.value, activeTabOffset, tabSizeMap],
  () => {
    scrollToTab();
  },
  { flush: 'post' }
);

watch(
  [activeMenuKey, openedMenus],
  () => {
    onListHolderResize();
  },
  { flush: 'post' }
);
</script>
<script lang="ts">
type RefType = Element;
export type RefsValue = Map<string, RefType>;
type UseRef = [(key: string) => (el: Element) => void, Ref<RefsValue>];
export const useRefs = (): UseRef => {
  const refs = ref<RefsValue>(new Map());
  const setRef = (key: string) => (el: RefType) => {
    refs.value.set(key, el);
  };
  onBeforeUpdate(() => {
    refs.value = new Map();
  });
  return [setRef, refs];
};
</script>
<style lang="scss" scoped>
.tabs-wrapper {
  box-sizing: border-box;
  height: 44px;
  display: flex;
  flex-direction: row;
  white-space: nowrap;
  align-items: center;
  font-size: 12px;

  .tab-cont {
    display: flex;
    flex: auto;
    align-self: stretch;
    overflow: hidden;
    white-space: nowrap;
    transform: translate(0);
    padding-top: 6px;
    color: #242933;

    .tab-nav-list {
      display: flex;
    }

    .tab-item {
      box-sizing: border-box;
      padding: 6px 8px 6px 12px;
      border-radius: 6px 6px 0 0;
      line-height: 24px;
      position: relative;
      user-select: none;
      cursor: pointer;
      display: inline-flex;
      align-items: center;
      margin-left: 2px;

      &::before {
        content: '';
        position: absolute;
        top: 50%;
        left: 0;
        transform: translateY(-50%);
        width: 1px !important;
        height: 20px;
        background-color: #fff;
      }

      &:first-child::before {
        display: none;
      }

      &:last-child::after {
        content: '';
        position: absolute;
        top: 50%;
        right: 0;
        transform: translateY(-50%);
        width: 1px !important;
        height: 20px;
        background-color: #fff;
      }

      .prefix-icon {
        margin-right: 4px;
      }

      .title {
        font-weight: 400;
      }

      .append-btn {
        visibility: hidden;
        margin-left: 12px;
        background: transparent;
        border: none;
        outline: none;
        cursor: pointer;
        font-size: 12px;
        padding: 2px;
        flex: none;
        line-height: 0;
        border-radius: 50%;
        color: #eaf1fe;
        transition: all 0.2s;
      }

      &.active {
        background-color: #ffffff;
        color: #327de8;

        .title {
          font-weight: 600;
        }

        .prefix-icon {
          color: #327de8;
        }

        .append-btn {
          visibility: visible;
        }
      }

      &:hover,
      &.active {
        &:hover {
          .append-btn:hover {
            background-color: #e9e9ea;
          }
        }
      }

      &:not(.active) {
        color: #fff;
        &:hover {
          .append-btn {
            visibility: visible;
            color: #7c7f85;

            &:hover {
              background-color: #e9e9ea;
            }
          }
        }
      }
    }

    .tab-item:hover + .tab-item {
      &::before {
        border-left: none !important;
      }
    }

    .tab-item.active + .tab-item::before {
      display: none;
    }
  }

  .tab-dropdown {
    --el-font-size-base: 12px;
    --el-dropdown-menuItem-hover-fill: #f8f8f9;
    --el-dropdown-menuItem-hover-color: #242933;

    margin-top: 5px;
    cursor: pointer;

    :deep(.el-popper__arrow) {
      display: none !important;
    }

    :deep(.el-dropdown__popper) {
      transform: translateY(-10px);

      .el-popper__arrow {
        display: none !important;
      }
    }

    :deep(.el-dropdown-menu__item) {
      --el-dropdown-menuItem-hover-fill: #f8f8f9;
      --el-dropdown-menuItem-hover-color: #242933;

      &.active {
        color: #2772fa;
      }
    }
  }

  .tab-contextmenu {
    :deep(.el-button-group) {
      display: none;
    }
  }

  .tab-more {
    .more-tab-btn {
      padding: 6px 10px;
      background: transparent;
      border: 0;
      outline: none;
      font-size: 16px;
      padding-top: 6px;
      line-height: 24px;
      color: #8f8f8f;
      cursor: pointer;
    }

    &::before,
    &::after {
      content: ' ';
      height: 14px;
      border-left: 1px solid #e9e9ea;
      position: absolute;
      top: 50%;
      transform: translateY(-50%);
    }

    &::before {
      left: 0;
    }

    &::after {
      right: 0;
    }

    :deep(.el-dropdown-menu__item) {
      padding-right: 40px;
      position: relative;
    }

    :deep(.el-dropdown-menu__item .el-icon) {
      position: absolute;
      right: 4px;
      top: 50%;
      transform: translateY(-50%);
    }

    :deep(.el-dropdown-menu__item:not(:hover) .el-icon) {
      display: none;
    }
  }

  .tab-item.main {
    display: flex;
    align-items: center;
    box-sizing: border-box;
    padding: 6px 12px;
    line-height: 25px;
    user-select: none;
    cursor: pointer;
    transform: translateY(2px);
    border-radius: 6px 6px 0 0;
  }

  .tab-item.main.active {
    background-color: #2772fa;
    color: #fff;
  }

  .more-tab-icon {
    width: 38px;
    height: 38px;
    outline: none;
  }
}
</style>