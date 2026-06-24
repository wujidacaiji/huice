<template>
  <el-tab-pane :label="label" :name="name" lazy>
    <SearchPanel v-if="search" :ref="searchRef" :name="name">
      <slot />
    </SearchPanel>
    <slot v-else />
  </el-tab-pane>
</template>
<script setup lang="ts">
import { ElTabPane } from 'element-plus';
import SearchPanel from '../search/SearchPanel.vue';

defineProps<{
  label: string;
  name: string;
  search?: boolean; // 自动带search
  searchRef?: string;
}>();
</script>
