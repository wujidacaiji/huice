<template>
  <CFormItem :prop="name" :field-value="value">
    <ElDatePicker
      v-model="value"
      class="cell-date-edit"
      :disabled="disabled"
      @change="valueChange"
      @keydown.stop="noop"
      @click.stop="noop"
      :value-format="params.valueFormat"
      :format="params.format"
    />
  </CFormItem>
</template>

<script lang="ts" setup>
import { ref, computed } from 'vue';
import { ElDatePicker } from 'element-plus';
import { ICellRendererParams } from 'ag-grid-community';
import { useShareData } from '../../core/SharedData';
import { noop, isFunction, isString } from 'lodash-es';
import CFormItem from './CFormItem.vue';

const props = defineProps<{
  params: ICellRendererParams<any> & {
    fieldName?: string; // 字段名

    /*编辑框是否禁用 */
    disabled?: boolean | string | ((ps: ICellRendererParams<any>) => boolean);

    // 点击自动选中文字
    autoSelect?: boolean;

    thin?: boolean; // 比较窄的模式

    valueChange?: (
      params: ICellRendererParams<any>,
      newValue: any,
      oldValue: string
    ) => void;
    valueFormat?: string;
    format?: string;
  };
}>();

// 字段名
// eslint-disable-next-line @typescript-eslint/no-non-null-asserted-optional-chain
const name = props.params.fieldName || props.params.colDef?.field!;

const tableSetting = useShareData('table', 'setting');

const disabled = computed(() => {
  // table全局禁止edit
  if (tableSetting?.disabledEdit) {
    return true;
  }

  const paramsDisabled = props.params.disabled;
  return isString(paramsDisabled)
    ? !!props.params.data[paramsDisabled]
    : isFunction(paramsDisabled)
    ? paramsDisabled(props.params)
    : paramsDisabled;
});

let value = ref(props.params.value);

async function valueChange(val: string) {
  const old = props.params.value;
  try {
    await props.params.valueChange?.(props.params, val, old);
    props.params.node.setDataValue(name, val, 'form'); // 'form'参数用于区分谁触发的
  } catch (e) {
    value.value = old;
    throw e;
  }
}

// 窄模式
const margin = props.params.thin ? '0px' : '8px';
const height = props.params.thin ? '22px' : 'var(--el-input-inner-height)';
const padding = props.params.thin ? '6px' : '11px';
</script>

<style lang="scss">
.cell-date-edit {
  width: calc(100% - v-bind(margin) * 2) !important;
  box-sizing: border-box;
  margin-left: v-bind(margin);
  margin-right: v-bind(margin);
}
</style>
