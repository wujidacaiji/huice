import { IMenu } from './../components/types';
import { computed, Ref, readonly } from 'vue';
import { useRouter } from 'vue-router';
import { remove, uniq } from 'lodash-es';
import { useSessionStorage, useLocalStorage } from '@vueuse/core';
import { menuConfig } from '@/router';

export function useMenuTab(
  userRights?: Ref<string[]>
) {
  const canAccess = (right?: string) => {
    if (!right || !userRights) {
      return true;
    }
    return userRights.value.some((ur) => ur === right);
  };

  const menuMap: Record<string, IMenu> = {};
  const leafRootMap: Record<string, string> = {};
  const travelMenu = (menu: IMenu, root: string) => {
    menuMap[menu.key] = menu;
    if (menu.children && menu.children.length) {
      menu.children.forEach((menu) => travelMenu(menu, root));
    } else {
      leafRootMap[menu.key] = root!;
    }
  };
  menuConfig.forEach((menu) => {
    travelMenu(menu, menu.key);
  });

  const calcCanAccessMenus = (menus: IMenu[]): IMenu[] => {
    const accessableMenus: IMenu[] = [];
    for (const menu of menus) {
      if (menu.children && menu.children.length) {
        const childAccessables = calcCanAccessMenus(menu.children);
        if (childAccessables.length) {
          accessableMenus.push({
            ...menu,
            children: childAccessables
          });
        }
        continue;
      }
      if (canAccess(menu.key)) {
        accessableMenus.push(menu);
      }
    }
    return accessableMenus;
  };

  const rootMenus = computed(() => calcCanAccessMenus(menuConfig));

  const tenantId = 'default';
  const userId = 'default';
  const menuStorageKey = `main-menus`;

  const openedMenus = useSessionStorage<string[]>(menuStorageKey, []);
  const pinnedMenus = useLocalStorage<string[]>(`${menuStorageKey}-pinned`, []);

  const tmpMenuRouteMap: Record<string, string> = {};
  const excludePages = ref<string[]>([]);

  const isMenuPinned = (key: string) => {
    return pinnedMenus.value.findIndex((e) => e == key) >= 0;
  };

  const setMenuPinned = (key: string, pinned: boolean) => {
    if (pinned) {
      if (!isMenuPinned(key)) pinnedMenus.value.push(key);
    } else {
      remove(pinnedMenus.value, (e) => e == key);
    }
  };

  const activeMenuKey = ref<string>();
  const activeRootMenuKey = ref<string>();

  const openMenuInTab = (key: string) => {
    if (!leafRootMap[key]) return;

    const index = openedMenus.value.findIndex((e) => e === key);
    if (index > -1) {
      activateTabMenu(key, true);
      return;
    }

    const activeKey = activeMenuKey.value;
    const activeIndex = openedMenus.value.findIndex((e) => e === activeKey);

    if (activeIndex === -1) {
      openedMenus.value = [...openedMenus.value, key];
    } else {
      const left = openedMenus.value.slice(0, activeIndex + 1);
      const right = openedMenus.value.slice(activeIndex + 1);
      openedMenus.value = [...left, key, ...right];
    }
    activateTabMenu(key, true);
  };

  const removeMenusFromTabExcept = (key: string) => {
    if (openedMenus.value.length <= 1) return;
    const index = openedMenus.value.findIndex((e) => !isMenuPinned(e));
    if (index < 0) {
      return;
    }
    const removableKeys = openedMenus.value
      .slice(index)
      ?.filter((k) => k !== key && !menuMap[key]?.hideTabMenu);

    while (removableKeys?.length > 0) {
      removeMenuFromTab(removableKeys[removableKeys.length - 1]);
      removableKeys.splice(removableKeys.length - 1, 1);
    }
  };

  const removeMenuFromTab = (key: string) => {
    if (openedMenus.value.length <= 1) return;

    const index = openedMenus.value.findIndex(
      (e) => e === key && !menuMap[key]?.hideTabMenu
    );
    if (index < 0) {
      return;
    }

    Reflect.deleteProperty(tmpMenuRouteMap, key);
    openedMenus.value.splice(index, 1);
    setMenuPinned(key, false);

    setTimeout(() => {
      if (!openedMenus.value?.length) {
        goToHomePage();
      } else {
        if (activeMenuKey.value === key) {
          const nextActiveItem =
            openedMenus.value[index] ||
            openedMenus.value[openedMenus.value.length - 1];
          if (nextActiveItem) {
            activateTabMenu(nextActiveItem, true);
          }
        }
      }
    }, 0);
  };

  function movePinnedTabItem(index: number) {
    const tabs = openedMenus.value;
    const toMoved = tabs[index];
    if (index === 0) {
      setMenuPinned(toMoved, true);
      return tabs;
    }
    for (let i = index; i > 0; i--) {
      if (!isMenuPinned(tabs[i - 1])) {
        const t = tabs[i];
        tabs[i] = tabs[i - 1];
        tabs[i - 1] = t;
      } else {
        break;
      }
    }
    setMenuPinned(toMoved, true);
    return tabs;
  }

  function moveUnpinnedTabItem(index: number) {
    const tabs = openedMenus.value;
    const toMoved = tabs[index];
    if (index === tabs.length - 1) {
      setMenuPinned(toMoved, false);
      return tabs;
    }
    for (let i = index; i < tabs.length - 1; i++) {
      if (isMenuPinned(tabs[i + 1])) {
        const t = tabs[i];
        tabs[i] = tabs[i + 1];
        tabs[i + 1] = t;
      } else {
        break;
      }
    }
    setMenuPinned(toMoved, false);
    return tabs;
  }

  const changeTabPinnedState = (key: string, pinned: boolean) => {
    const index = openedMenus.value.findIndex((e) => e === key);
    if (index < 0) return;

    if (pinned) {
      openedMenus.value = movePinnedTabItem(index);
    } else {
      openedMenus.value = moveUnpinnedTabItem(index);
    }
  };

  const updateOpenedMenuPosition = (
    key: string,
    oldIndex: number,
    newIndex: number
  ) => {
    if (openedMenus.value.findIndex((v) => v === key) === oldIndex) {
      openedMenus.value.splice(
        newIndex,
        0,
        openedMenus.value.splice(oldIndex, 1)[0]
      );
    }
  };

  const router = useRouter();

  const activateTabMenu = (key: string, replace?: boolean) => {
    const route = tmpMenuRouteMap[key] || menuMap[key]?.route;
    if (route) {
      if (replace === true) {
        if (router.currentRoute.value.meta.forceRefresh && !excludePages.value.includes(String(router.currentRoute.value.name))) {
          excludePages.value.push(String(router.currentRoute.value.name))
        }
        router.replace(route);
      } else {
        router.push(route);
      }
    }
  };

  const goToHomePage = () => {
    router.replace('/').then(() => {});
  };

  onBeforeMount(() => {
    openedMenus.value = uniq([
      ...pinnedMenus.value,
      ...openedMenus.value
    ]);
  });

  watch(
    () => router.currentRoute.value?.fullPath,
    (toPath) => {
      if (!router.currentRoute.value.meta) return;
      const key = (router.currentRoute.value.meta as any).key!;
      activeMenuKey.value = key;
      activeRootMenuKey.value = key && leafRootMap[key];

      if (key) {
        if (menuMap[key]?.route != toPath) {
          tmpMenuRouteMap[key] = toPath;
        } else {
          Reflect.deleteProperty(tmpMenuRouteMap, key);
        }
      }

      if (key) {
        const menu = openedMenus.value.find((e) => e == key);
        if (!menu) {
          openedMenus.value.push(key);
        }
      }
    },
    {
      deep: true,
      immediate: true,
      flush: 'post'
    }
  );

  watch(router.currentRoute, (route) => {
    const componentName = route.name;
    if (!route.meta.forceRefresh)
      remove(excludePages.value, (e) => e == componentName);
  })

  const isRouteAllow = computed(() => {
    return canAccess(activeMenuKey.value);
  });

  return {
    menuMap: readonly(menuMap),
    rootMenus: readonly(rootMenus) as Readonly<Ref<IMenu[]>>,
    openedMenus: readonly(openedMenus),
    activeRootMenuKey: readonly(activeRootMenuKey),
    activeMenuKey: readonly(activeMenuKey),
    excludePages,
    isMenuPinned,
    isRouteAllow,
    openMenuInTab,
    removeMenuFromTab,
    removeMenusFromTabExcept,
    updateOpenedMenuPosition,
    changeTabPinnedState,
    canAccess
  };
}

export type MenuTabContext = ReturnType<typeof useMenuTab>;