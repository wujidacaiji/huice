<template>
  <div class="summary-subtotal-container">
    {{ params.value }} <Icons.easyCopyDocument @click="copyHandle" />
  </div>
</template>

<script lang="ts" setup>
/**
 * 合计列中 合计 单元格组件
 */

import { Icons } from '../Icons';
import { useClipboard } from '../../core/Common';
import { notifyError, notifySuccess } from '../../core/EasyPopup';

const props = defineProps<{
  params: {
    value: string | number;
    data: Record<string, any>;
    api: any;
    columnApi: any;
  };
}>();

const { copy: copyClipboard } = useClipboard();

const copyHandle = async () => {
  const columnApi = props.params.columnApi;
  const colums = columnApi.getColumnState();
  const showColumns = colums.filter((item: any) => {
    return !item.hide && !item.colId.startsWith('__');
  });
  const list = showColumns.map((item: any) => {
    const key = item.colId;
    return props.params.data[key];
  });
  const str = list
    .filter((str: string | number) => {
      if (str == undefined) {
        return false;
      }
      const trimStr = `${str}`.trim();
      if (!trimStr) {
        return false;
      }
      return true;
    })
    .join('\t');
  try {
    await copyClipboard(str);
    notifySuccess('复制成功');
  } catch (e) {
    notifyError('复制失败');
  }
};
</script>

<style lang="scss" scoped>
.summary-subtotal-container {
  display: flex;
  align-items: center;
  :deep(.easy-icon) {
    min-width: 14px;
    cursor: pointer;
    margin-left: 0px;
    margin-top: 3px;
  }
}
</style>

<style lang="scss" data-role="global-style">
.easy-summary-row {
  :is([col-id='__checkbox'], [col-id='__seq'], #addweight) {
    padding-inline: 2px !important;
  }
  [col-id='__checkbox'] ~ [col-id='__seq'] > .summary-subtotal-container {
    display: none;
  }
}
</style>
