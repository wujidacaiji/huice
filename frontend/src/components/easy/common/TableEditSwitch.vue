<!--切换table中edit单元格式是否可编辑-->
<template>
  <ElTooltip
    :content="editable ? '切换到不可编辑模式' : '切换到可编辑模式'"
    placement="top"
    effect="light"
  >
    <ElSwitch
      v-model="editable"
      inline-prompt
      active-text="编辑"
      inactive-text="查看"
      @change="changeValue"
    />
  </ElTooltip>
</template>

<script lang="ts" setup>
import { computed } from 'vue';
import { ElSwitch, ElTooltip } from 'element-plus';
import { useShareData } from '../core/SharedData';
import { getLayout, saveLayout } from '../core/LayoutPersistent';

const emits = defineEmits<{
  (e: 'changeEditStatus', val: boolean): void;
}>();
const props = withDefaults(
  defineProps<{
    defaultValue?: boolean;
  }>(),
  {
    defaultValue: false
  }
);

const tableName = useShareData('table', 'name');
const tableSetting = useShareData('table', 'setting');
const disabledEditWriter = tableSetting.$('disabledEdit');

// 从配置中读取, 并初始化
const disabledEdit = getLayout(
  'table',
  ['cellEditable', tableName],
  props.defaultValue
);
disabledEditWriter(disabledEdit);

const editable = computed({
  get: () => !tableSetting.disabledEdit,
  set: (v: boolean) => {
    disabledEditWriter(!v);

    // 保存配置
    saveLayout('table', ['cellEditable', tableName], !v);
  }
});
const changeValue = (val: string | number | boolean) => {
  emits('changeEditStatus', !!val);
};
</script>
