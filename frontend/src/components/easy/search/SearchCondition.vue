<template>
  <component
    :is="CurrentComp"
    :no-setting="noSetting"
    :no-shortcut="noShortcut"
    :show-shortcut-num="showShortcutNum"
    :searchButtonText="searchButtonText"
  >
    <template #top>
      <slot name="top" />
    </template>
    <slot />
    <template #bottom>
      <slot name="bottom" />
    </template>
    <template #shortcuts-top="{ searchIndex }">
      <slot name="shortcuts-top" :searchIndex="searchIndex" />
    </template>
    <template #shortcuts>
      <slot name="shortcuts" />
    </template>
  </component>
</template>

<script lang="ts" setup>
import CommonSearchCondition from './condition/CommonSearchCondition.vue';
import AdvancedSearchCondition from './condition/AdvancedSearchCondition.vue';
import { getUiTheme } from '../core/uiTheme';

// 属性
defineProps<{
  noSetting?: boolean; // 是否显示设置按钮
  noShortcut?: boolean; // 是否支持快捷筛选
  searchButtonText?: string;
  showShortcutNum?: boolean; // 是否展示 快捷筛选的更新统计及统计后的数量
}>();
const searchConditionMode = getUiTheme('searchConditionMode');
const CurrentComp =
  searchConditionMode == 'popup'
    ? AdvancedSearchCondition
    : CommonSearchCondition;
</script>

<style lang="scss">
.easy-page {
  :deep(.sp-cont) {
    padding-inline: 0 !important;
  }
}
</style>
