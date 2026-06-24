<!--
  WarehouseLogDrawer.vue —— 仓库操作日志抽屉面板
  
  这个组件展示如何使用抽屉 Drawer 展示列表数据
-->

<template>
  <EasyPage name="warehouse-log-page">
    <SearchPanel name="warehouse-log">
      <!--
        sf-hidden-param：隐藏参数，不展示在搜索条件中，但会提交到后端
        用于传递固定参数（比如仓库 ID），与后端查询条件一起发送
      -->
      <sf-hidden-param name="warehouseId" :value="warehouseId" />
      <SearchTable
        url="/api/setting/warehouse/log/list"
        :column-defs="WarehouseLogColumn"
        :pagination="false"
        suppress-row-click-selection
        free-select-text
        :seq="false"  
      />
    </SearchPanel>
  </EasyPage>
</template>

<script setup lang="ts">
import { ColInfo } from '@/components/easy';
import * as easy from '@/components/easy';

/*
 * 【知识点：defineProps】
 * 声明组件接收的 props，这里接收从父组件传入的仓库 ID
 * 文档：https://cn.vuejs.org/guide/components/props.html
 */
const props = defineProps<{
  warehouseId: string;
}>();

// 日志表格列定义（比仓库表格简单很多）
class WarehouseLogColumn {
  /*
   * ...easy.datetimef：扩展运算符（Spread Operator）
   * 把 easy.datetimef 内的列配置（时间格式等）合并进来
   * convert 中把 ISO 格式的时间 "2024-01-01T12:00:00" 转为 "2024-01-01 12:00:00"
   */
  @ColInfo('操作时间', {
    ...easy.datetimef,
    width: 180,
    convert: (params: any) => params.value?.split('T').join(' ') || ''
  })
  createTime = '';

  @ColInfo('操作人', { width: 120 })
  operator = '';

  // flex: 1 表示占满剩余宽度，autoHeight 让高度自适应内容，wrapText 文本超长自动换行
  @ColInfo('操作内容', { flex: 1, autoHeight: true, wrapText: true })
  message = '';
}
</script>
