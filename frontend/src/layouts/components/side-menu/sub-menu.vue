<!--子菜单组件递归, 实现多级菜单-->
<template>
  <template v-for="sm in subMenus">
    <!--子菜单-->
    <el-sub-menu
      v-if="sm.children && sm.children.length"
      :key="sm.key"
      :index="sm.key"
    >
      <template #title>
        <span :style="{
        fontSize: `${20 - 4 * deep}px`,
        fontWeight: `${600 - 50 * deep}`,
        color: '#616366'}">{{ sm.title }}</span>
      </template>
      <SubMenu :sub-menus="sm.children" :menu-tab-context="menuTabContext" :deep="deep + 1"/>
    </el-sub-menu>

    <!--菜单项(不包含子菜单)-->
    <el-menu-item
      v-else-if="!sm.hidden"
      :key="sm.key + '0'"
      :index="sm.key"
      :class="{ active: sm.key == menuTabContext.activeMenuKey.value }"
      >{{ sm.title }}</el-menu-item
    >
  </template>
</template>

<script lang="ts">
export default {
  name: 'SubMenu'
};
</script>
<script lang="ts" setup>
import { MenuTabContext } from '../../hooks/menu-tab';
import { IMenu } from "@/layouts/components/types.ts";

defineProps<{
  subMenus: IMenu[];
  menuTabContext: MenuTabContext;
  deep: number;
}>();
</script>
