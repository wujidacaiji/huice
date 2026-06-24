<template>
  <div class="options-editor-container">
    <div class="search">
      <ElButton @click="addHandle" link type="primary">+ 添加选项</ElButton>
      <div class="search-input">
        <ElInput
          ref="filterInput"
          v-model="filterInputText"
          @input="filter"
          clearable
          placeholder="搜索目标"
          :prefix-icon="Icons.easySearchSearch"
        />
      </div>
    </div>
    <div class="item-container">
      <DataTable
        :data="optionList"
        :column-defs="OptionClass"
        :row-height="40"
        name="easy_options_editor_item"
        free-select-text
        :seq="false"
      />
    </div>
  </div>
</template>

<script lang="ts" setup>
import { ref, reactive } from 'vue';
import { ElInput } from 'element-plus';
import PinyinMatch from 'pinyin-match';
import { Icons } from '../Icons';
import DataTable from '../DataTable.vue';
import { ColInfo, RowId } from '../../core/TableUtil';
import type { OpFunction } from './type';
import { IdLabelList } from '../../core/types';
import Operator from './Operator.vue';
import { PopupCtx, usePopup } from '../../core/EasyPopup';
import { TipError } from '../../core/Errors';

const props = withDefaults(
  defineProps<{
    getOptionList: () => IdLabelList;
    createItem?: () => Promise<void>;
    editItem?: OpFunction;
    deleteItem?: OpFunction;
    receivePort: MessagePort;
    popupCtx?: PopupCtx<boolean>; // popup支持
  }>(),
  {
    getOptionList: () => []
  }
);

const popup = usePopup(props);
popup.resultDef(() => {
  popup.done(true);
});

const addHandle = async () => {
  await props.createItem?.();
};

props.receivePort.addEventListener('message', (data) => {
  if (data.data.type == 'refreshList') {
    filterInputText.value = '';
    filter(filterInputText.value);
  }
});

const filterInputText = ref('');
const optionList = ref([...props.getOptionList()]);

const filter = (value: string) => {
  const options = props.getOptionList();
  if (!value.trim()) {
    optionList.value = [...options];
    return;
  }
  optionList.value = options.filter((item) => {
    return !!PinyinMatch.match(item.label, value);
  });
};

const status = reactive<Record<string, boolean | undefined>>({});

class OptionClass {
  @RowId()
  id = '';

  @ColInfo('选项名称', {
    width: 100,
    flex: 1,
    sortable: false,
    mode: 'textEdit',
    cellRendererParams: {
      valueChange: async (params: any, newValue: string) => {
        if (!newValue.trim().length) {
          throw new TipError('名称不能为空');
        }
        status[params.data.id] = false;
        await props.editItem?.({
          ...params.data,
          newValue: newValue.trim()
        });
        return;
      },
      disabled: (row: any) => {
        return status[row.data.id] !== true;
      }
    }
  })
  label = '';

  @ColInfo('操作', {
    width: 100,
    sortable: false,
    cellRenderer: Operator,
    cellRendererParams: {
      deleteItem: props.deleteItem,
      editItem: props.editItem,
      getEditStatus() {
        return status;
      }
    },
    forceHide: ref(!props.deleteItem && !props.deleteItem)
  })
  opator = '';
}
</script>

<style lang="scss" scoped>
.options-editor-container {
  height: 100%;
  display: flex;
  flex-direction: column;
  .search {
    display: flex;
    .search-input {
      width: 240px;
      margin-left: auto;
    }
  }
  .item-container {
    margin-top: 8px;
    flex: 1;
    display: flex;
    :deep(.easy-table) {
      padding: 0;
    }
  }
}
</style>
