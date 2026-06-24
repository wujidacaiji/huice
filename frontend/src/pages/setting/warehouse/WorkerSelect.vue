<template>
  <EasyPage>
    <SearchPanel
      ref="searchPanel"
      :name="name"
    >
      <SearchCondition>

        <sf-input
          name="workerNo"
          label="编号"

        ></sf-input>
        
        <sf-input
          name="workerName"
          label="名称"
        ></sf-input>
      </SearchCondition>

      <SearchTable
          ref="searchTable"
          style="height: 100%"
          :url="'/api/setting/warehouse/worker/page'"
          :column-defs="WorkerSelectClass"
          :row-height="40"
          :row-selection="props?.rowSelection"
          :row-multi-select-with-click="true"
          :free-select-text="true"
          :page-sizes="[50, 100, 200, 500, 1000]"
          :seq="false"
          :show-config="false"
        />
    </SearchPanel>
  </EasyPage>
</template>
<script lang="tsx" setup>
/**
 * ### 系统规格
 */
import { ColInfo } from '@/components/easy';
import * as easy from '@/components/easy';
import { ref, onMounted } from 'vue';
import { WorkerSelectClass } from './WorkerClass';

const props = withDefaults(
  defineProps<{
    rowSelection: 'single' | 'multiple'; // 表格单选/多选
    popupCtx?: easy.PopupCtx<any[]>;
    url?: string;
  }>(),
  {
    rowSelection: 'multiple'
  }
);

const searchTable = ref<easy.ISearchTable<WorkerSelectClass>>();
const popup = easy.usePopup(props);
popup.resultDef(() => {
  const workers = searchTable.value?.api().getSelectedRows();
  console.log(workers)
  if (!workers?.length) {
    return easy.notifyError('请选择作业人员')
  };

  popup.done(workers)
});

</script>
