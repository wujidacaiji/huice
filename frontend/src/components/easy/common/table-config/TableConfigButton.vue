<!--表格的配置, 包含列配置、操作按钮配置-->
<template>
  <IgnoreFormDisabled>
    <ElButton :icon="IconSetting" class="setting-btn" @click="showTableConfig">
      {{ $t(title) }}
    </ElButton>
  </IgnoreFormDisabled>
</template>

<script setup lang="ts">
import { ElButton } from 'element-plus';
import { TableCtx, CmdbarApi } from '../types';
import { useShareData } from '../../core/SharedData';
import { showDrawer } from '../../core/EasyPopup';
import { IconSetting } from '../Icons';
import TableConfigDrawer from './TableConfigDrawer.vue';
import { $t } from '../../core/i18n';
import IgnoreFormDisabled from '../IgnoreFormDisabled.vue';
const props = defineProps<{
  showCmdConfig?: boolean; // 是否显示命令配置
}>();

const tableCtx = useShareData('table', 'ctx') as TableCtx;

// 标记有列表配置, 用于控制列是否可调整
useShareData('table', 'setting').$('showColumnConfig')(true);

const cmdbarApi = useShareData('cmdbar', 'setting') as CmdbarApi;

// 是否有菜单按钮
const hasCmds = cmdbarApi.cmdLabelMap().length > 0;

// 按钮文字
const title = '列设置'; //props.showCmdConfig && hasCmds ? '列表设置' : '列设置';

async function showTableConfig() {
  const size = tableCtx.columnGroupConfig?.length ? '60%' : '30%';
  await showDrawer(
    TableConfigDrawer,
    {
      showCmdConfig: props.showCmdConfig,
      tableCtx,
      cmdbarApi
    },
    { defaultFooter: false, title, closeOnClickModal: true, size }
  );
}
</script>

<style lang="scss" scoped>
.setting-btn {
  border: none;
  background-color: transparent;
  // color: var(--easy-font-color, #606266);
  // padding: var(--easy-setting-button-padding);
  // border-radius: var(
  //   --easy-setting-button-border-radius,
  //   --el-border-radius-base
  // );
}

// .setting-btn:hover {
//   background-color: var(----easy-area-bg-color, #f4f6f9);
// }
</style>
