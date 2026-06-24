<!-- eslint-disable @typescript-eslint/no-non-null-assertion -->
<template>
  <div
    ref="siderRef"
    class="layout-sider"
    :style="{ width: sideMenuWidth }"
    onclick="{(e) => e.stopPropagation()}"
  >
    <div
      class="layout-sider-content"
      :class="{ 'active-menu': activeSideMenu, 'inactive-menu': !activeSideMenu }"
    >
      <el-divider class="layout-divider" />
      <!--一级菜单-->
      <ul v-if="activeSideMenu" class="menu">
        <template v-for="menu in rootMenus" :key="menu.key">
          <li
            v-if="!menu.hidden"
            class="menu-item"
            :class="{
              open: openedRootMenu == menu.key,
              active: menu.key == menuTabContext.activeRootMenuKey.value,
            }"
            tabindex="-1"
            @click="clickRootMenu(menu)"
            @mouseenter="mouseEnterMenu(menu)"
            @mouseleave="mouseLeaveMenu"
          >
            <span
              class="menu-item-content"
              :style="{
                gap: activeSideMenu ? '0' : '10px',
                marginLeft: activeSideMenu ? '0' : '10px',
              }"
            >
              <el-icon v-if="menu.icon" class="menu-icon">
                <component :is="iconMap[menu.icon]" />
              </el-icon>
              <span class="menu-item-title">{{ menu.title }}</span>
            </span>
          </li>
        </template>
      </ul>
    </div>

    <!--二级弹出菜单-->
    <el-drawer
      ref="subMenuOverlayRef"
      v-model="subMenuVisible"
      :with-header="false"
      :size="238"
      :modal="true"
      direction="ltr"
      class="side-menu-drawer"
      modal-class="side-menu-modal"
      @closed="
        () => {
          subMenus = []
        }
      "
      @mouseleave="onMouseLeaveDrawer"
      @mouseenter="onMouseEnterDrawer"
    >
      <el-menu
        :key="subMenuVueKey"
        :default-openeds="subMenus.map(e => e.key)"
        :default-active="defaultActiveMenu"
        @select="selectMenuItem"
      >
        <SubMenuVue :sub-menus="subMenus" :menu-tab-context="menuTabContext" :deep="0" />
      </el-menu>
    </el-drawer>
  </div>
</template>

<script lang="ts" setup>
import { useElementBounding } from '@vueuse/core';
import { HomeFilled, Setting, House, OfficeBuilding } from '@element-plus/icons-vue';
import SubMenuVue from './sub-menu.vue';
import { MenuTabContext } from '../../hooks/menu-tab';
import { IMenu } from '../types';

const iconMap: Record<string, any> = {
  HomeFilled,
  Setting,
  House,
  OfficeBuilding,
};

const props = defineProps<{
  menuTabContext: MenuTabContext;
}>();

const menuTabContext = props.menuTabContext;
const rootMenus = menuTabContext.rootMenus as any;
const defaultActiveMenu = menuTabContext.activeMenuKey as any;
const siderRef = ref<HTMLDivElement | null>();
const subMenuOverlayRef = ref();
const { right: siderRight, top: siderTop } = useElementBounding(siderRef);

const openedRootMenu = ref('');
const subMenus = ref<IMenu[]>([]);
const subMenuVueKey = ref(0);
let delayOpenTimer = 0;
let delayCloseTimer = 0;

const activeSideMenu = ref(true);
const sideMenuWidth = ref('48px');

watch([siderRight, siderTop], ([right, top]) => {
  nextTick(() => {
    let el = subMenuOverlayRef.value?.$refs?.drawerRef as HTMLElement | null;
    if (!el) return;
    el = el.parentElement!;
    el.style.left = right + 'px';
    el.style.top = top + 'px';
    el.style.height = `calc(100% - ${right}px)`;
  });
});

const subMenuVisible = computed({
  get: () => !!openedRootMenu.value,
  set(v: boolean) {
    if (!v) openedRootMenu.value = '';
  },
});

watch(props.menuTabContext.activeMenuKey, () => {
  closeSubMenuDrawer();
});

const handleClickOutside = (event: MouseEvent) => {
  const target = event.target as HTMLElement;
  if (
    siderRef.value &&
    !siderRef.value.contains(target) &&
    (target.tagName === 'DIV' || target.tagName === 'UL') &&
    !activeSideMenu.value
  ) {
    SwitchSideMenu();
  }
};

const closeSubMenuDrawer = () => {
  subMenuVisible.value = false;
};

function switchRootMenuTo(menu: IMenu) {
  subMenus.value = menu.children || [];
  openedRootMenu.value = menu.key;
  subMenuVueKey.value++;
  delayOpenTimer = 0;
}

function clickRootMenu(menu: IMenu) {
  // 判断rootMenu下是否只有一条菜单（没有子菜单的叶子节点）
  const onlySubMenu = !menu.children ? menu : undefined;
  if (onlySubMenu) {
    // 只有一个菜单, 直接点击
    props.menuTabContext.openMenuInTab(onlySubMenu.key);
    return;
  }
}

function clearOpenTimer() {
  if (delayOpenTimer) {
    window.clearTimeout(delayOpenTimer);
    delayOpenTimer = 0;
  }
}

function delayCloseDrawer() {
  delayCloseTimer = window.setTimeout(() => {
    closeSubMenuDrawer();
  }, 250);
}

function mouseEnterMenu(menu: IMenu) {
  clearOpenTimer();
  delayCloseTimer && window.clearTimeout(delayCloseTimer);

  const isOnlySubmenu = !menu.children;
  if (isOnlySubmenu) {
    delayCloseDrawer();
    return;
  }
  delayOpenTimer = window.setTimeout(() => switchRootMenuTo(menu), 0);
}

function mouseLeaveMenu(evt: MouseEvent) {
  clearOpenTimer();
  delayCloseTimer && window.clearTimeout(delayCloseTimer);
  const toEl = evt.relatedTarget as Element;
  if (!toEl || (!toEl?.closest('.menu') && !toEl.closest('.side-menu-modal'))) {
    delayCloseDrawer();
  }
}

function SwitchSideMenu() {
  activeSideMenu.value = !activeSideMenu.value;
  const menuItems = document.querySelectorAll('.menu .menu-item .menu-item-content');
  if (activeSideMenu.value) {
    sideMenuWidth.value = '48px';
    menuItems.forEach((item: any) => {
      item.style.setProperty('--el-menu-content-direction', 'column');
      document.removeEventListener('click', handleClickOutside);
    });
  } else {
    sideMenuWidth.value = '260px';
    menuItems.forEach((item: any) => {
      item.style.setProperty('--el-menu-content-direction', 'row');
      document.addEventListener('click', handleClickOutside);
    });
  }
}

function onMouseLeaveDrawer(evt: MouseEvent) {
  const toEl = evt.relatedTarget as HTMLElement;
  if (!toEl || !toEl.closest('.menu')) {
    delayCloseDrawer();
  }
}

function onMouseEnterDrawer() {
  delayCloseTimer && window.clearTimeout(delayCloseTimer);
}

function selectMenuItem(key: string) {
  const current = subMenus.value?.filter((e) => e.key === key);
  if (current[0]?.windowOpenUrl) {
    window.open(current[0]?.route);
    return;
  }
  props.menuTabContext.openMenuInTab(key);
}
</script>

<style lang="scss" scoped>
.layout-sider {
  --menu-item-color: #7c7f85;
  --menu-highlight-color: #2772fa;
  --menu-highlight-bg: #d4e3ff;
  --menu-item-active-bg: #d4e3ff;
  --menu-active-bg: #d4e3ff;
  --menu-active-color: black;
  height: 100%;
  border-top: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  user-select: none;
  border-right: 1px solid #f0f0f0;
  background: #fff;
  transition: all 0.3s ease;
  border-radius: 0 0 5px 0;
  z-index: 1000;

  .layout-sider-content {
    height: 65%;
    min-height: 90%;
    width: 90%;
  }

  .active-menu {
    overflow-y: auto;
  }

  .inactive-menu {
    overflow-y: hidden;
  }

  .layout-divider {
    padding: 0;
    margin: 0;
  }
}

.menu {
  box-sizing: border-box;
  margin: 0;
  padding: 0;
  width: 100%;
  font-size: 14px;
  text-align: left;
  list-style: none;
  background: #fff;
  outline: none;
  box-shadow: none;
  transition: width 0.3s cubic-bezier(0.2, 0, 0, 1) 0s;

  :deep(*) {
    box-sizing: border-box;
  }
}

.menu-item {
  height: fit-content !important;
  line-height: 5px;
  padding: 1px 0;
  text-align: center;
  color: #7c7f85;
  font-size: 13px;
  font-weight: 400;
  margin-bottom: 4px;
  margin-top: 4px;
  text-decoration: none;
  overflow: hidden;
  white-space: nowrap;
  border-radius: 5px;
  text-overflow: ellipsis;

  &:first-child {
    margin-top: 4px;
    border-radius: 5px;
  }

  &.open {
    color: var(--menu-active-color);
    border-radius: 5px;
    margin-bottom: 4px;
    margin-top: 4px;
    background-color: var(--menu-active-bg);
  }

  &:hover {
    color: var(--menu-item-color) !important;
    border-radius: 5px;
    margin-bottom: 4px;
    margin-top: 4px;
    background-color: var(--menu-active-bg);
  }

  &.active {
    color: var(--menu-highlight-color);
    background-color: var(--menu-highlight-bg);
    margin-bottom: 4px;
    margin-top: 4px;
    font-weight: 550;
  }
}

:deep(.el-overlay) {
  .el-drawer__body {
    box-sizing: border-box;
    padding: 8px 0;
  }

  --el-menu-item-height: 40px;
  --el-menu-item-font-size: 14px;
  --el-menu-sub-item-height: 40px;
  --el-menu-sub-item-font-size: 14px;
  --el-menu-base-level-padding: 16px;
  --el-menu-level-padding: 16px;
  --el-menu-border-color: transparent;
  --el-menu-hover-bg-color: #f4f8fe;
  --el-menu-hover-text-color: #ffffff;
  --el-menu-active-color: #327de8;
  --el-menu-text-color: #242933;

  background-color: transparent;

  .el-sub-menu__title {
    color: #a0a7b8;
  }

  .el-menu-item:not(.is-disabled).active {
    color: var(--el-menu-active-color);
  }

  .el-menu-item.is-active {
    background-color: var(--menu-item-active-bg);
    border-radius: 5px;
    font-weight: 800;
  }

  .el-menu-item:hover {
    background-color: #d4e3ff;
    border-radius: 5px;
  }

  .el-menu-item {
    background-color: #ffffff;
    transition: none;
  }
}

:deep(.side-menu-drawer) {
  box-shadow: 0 16px 48px 16px rgba(36, 41, 51, 0.04), 0 12px 32px rgba(36, 41, 51, 0.08),
    0 8px 16px -8px rgba(36, 41, 51, 0.12);
  border: solid 1px #eeeeee;
  border-radius: 5px;
}

.menu-item-content {
  --el-menu-content-direction: column;
  display: flex;
  flex-direction: var(--el-menu-content-direction);
  align-items: center;
  cursor: pointer;
  line-height: 25px;
  text-align: center;
  margin-top: 4px;
  margin-bottom: 4px;
  transition: color 0.3s;

  .menu-icon {
    font-size: 20px;
  }
}

.logo {
  height: 40px;
  width: 100%;
  font-size: 16px;
  flex-shrink: 0;
  line-height: 40px;
  text-align: center;
  color: #327de8;
  font-weight: 600;
}

.logo-default {
  /* logo placeholder */
}

.logo-expand {
  /* logo placeholder */
}

.icon-arrow {
  color: #dddfe6;
  float: right;
  right: -9px;
  border: solid 1px #dddfe6;
  border-radius: 50%;
  z-index: 10000;
  margin: 0;
  background: #151c2f;
  cursor: pointer;
}
</style>