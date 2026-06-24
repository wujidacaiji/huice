<template>
  <CFormItem :prop="name" :field-value="value">
    <el-tooltip
      ref="tooltipRef"
      :visible="tipVisible"
      :virtual-ref="tipVirtualRef"
      virtual-triggering
      popper-class="singleton-tooltip"
      effect="light"
      placement="bottom-start"
      :show-arrow="false"
      :offset="5"
    >
      <template #content>
        <span> {{ tipMsgRef }} </span>
      </template>
    </el-tooltip>
    <ElSelectV2
      ref="selectRef"
      v-model="value"
      :multiple="params.multiple"
      class="cell-dropdown-select-v2"
      :popper-class="`cell-dropdown-select-v2-popper ${
        params?.popperClass ? params.popperClass : ''
      } ${dropListWidth} ${isNoData ? 'empty-list' : ''}`"
      :options="appendSelectionOption"
      value-key="id"
      :remote="true"
      :remote-method="filter"
      :placeholder="params.placeholder"
      :disabled="disabled"
      :clearable="props?.params?.clearable"
      @visible-change="visibleChange"
      @change="valueChange"
      @keydown.stop="noop"
      @click.stop="noop"
      :collapse-tags="true"
      :collapse-tags-tooltip="true"
    >
      <template #default="{ item }">
        <EditableOptionsV2
          :label="item.label"
          :value="item.id"
          :editor="params?.editor"
          :reload="reload"
          :isCreateOption="item.isCreateOption"
          :isEmptyOption="item.isEmptyOption"
          @mouseover="showTip"
          @mouseout="clearShowTip"
          :optionsData="optionsData"
          :editorMode="params.editorMode"
        />
      </template>
    </ElSelectV2>
  </CFormItem>
</template>

<script lang="ts" setup>
import { ref, computed, Ref } from 'vue';
import { ICellRendererParams } from 'ag-grid-community';
import { ElSelectV2 } from 'element-plus';
import { pinyinFilterData } from '../../core/CommonInternal';
import { IdLabelList } from '../../core/types';
import EditableOptionsV2 from '../../common/EditableOptionsV2.vue';
import { DropdownEditor } from '../../common/DropdownEditor';
import { toInteger, isString, isFunction, noop } from 'lodash-es';
import { useShareData } from '../../core/SharedData';
import { getUiTheme, UiTheme } from '../../core/uiTheme';
import useSelectV2Filter from '../../common/useSelectV2Filter';
import CFormItem from './CFormItem.vue';

const props = defineProps<{
  params: ICellRendererParams<any> & {
    fieldName?: string; // 字段名

    /*编辑框是否禁用 */
    disabled?: boolean | string | ((ps: ICellRendererParams<any>) => boolean);

    url?: string; // 通过url接口提供数据源
    transform?: string; // 通过变换提供数据源
    callback?: (
      params: ICellRendererParams<any>,
      abortController: AbortController
    ) => Promise<IdLabelList>; // 通过回调函数提供数据源

    excludes?: number[]; // 从数据源接口中排除特定的ID
    rawId?: boolean; // 保持id原始类型, 默认会转成number
    clearable?: boolean;
    editor?: DropdownEditor; // 下拉列表编辑器

    valueChange?: (
      api: ICellRendererParams<any>,
      newValue: any,
      oldValue: string
    ) => void;

    popperClass?: string;
    editorMode?: UiTheme['selectOptionEditorMode'];
    multiple?: boolean;
    placeholder?: string;
    /**
     * 下拉项宽度
     */
    popperWidth?: string;
    /**
     * ### 将下拉项的某些值置为不可选择
     *  此处的目的在于不修改原数据的方式来控制下拉项不可选择
     *  如动态添加的多个select公用一个transform 但每个select的不可先择项各不相同
     */
    disabledOptionIds?: (
      params: ICellRendererParams<any>
    ) => Ref<(number | string)[]>;
  };
}>();

const tipVisible = ref(false);
const tipMsgRef = ref('');
const tipVirtualRef = ref<HTMLElement>();
let timeHandle: ReturnType<typeof setTimeout> | null = null;
const clearShowTip = () => {
  if (timeHandle) {
    clearTimeout(timeHandle);
    timeHandle = null;
  }
  tipVisible.value = false;
};
const showTip = (target: HTMLElement, value: string) => {
  clearShowTip();
  timeHandle = setTimeout(() => {
    tipVirtualRef.value = target;
    tipMsgRef.value = value;
    tipVisible.value = true;
  }, 1000);
};

// formItem名
// eslint-disable-next-line @typescript-eslint/no-non-null-asserted-optional-chain
const name = props.params.fieldName || props.params.colDef?.field!;

// eslint-disable-next-line vue/no-setup-props-destructure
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

const callback = (() => {
  if (!props.params.callback) {
    return undefined;
  }

  return async (abortController: AbortController) =>
    await props.params.callback!(props.params, abortController);
})();

const { optionsData, filter, clearFilter, reload, hasData, optionsList } =
  pinyinFilterData(
    props.params.url,
    props.params.transform,
    callback,
    undefined,
    true,
    props.params.excludes,
    props.params.rawId
  );

type _Value = string | number | undefined;
type Value = _Value | _Value[];
const data = ref(props.params.value);
const value = computed({
  get() {
    const isMultiple = props.params.multiple;
    if (data.value === undefined || data.value === '') {
      return isMultiple ? undefined : [];
    }

    if (props.params.rawId) {
      return data.value;
    }

    if (!isMultiple) {
      return toInteger(data.value);
    }

    return data.value.map((v: string | number) => toInteger(v));
  },

  set(v: Value) {
    data.value = v;
  }
});

const _valueChangeHandle = async (val: Value) => {
  const old = props.params.value;
  _selectChange();
  try {
    await props.params.valueChange?.(props.params, val, old);
    props.params.node.setDataValue(name, val, 'form'); // 'form'参数用于区分谁触发的
  } catch (e) {
    value.value = old;
    throw e;
  }
};

let isShowDropList = false;
async function valueChange(val: number) {
  /**
   * 多选模式下 每次选择下拉项都会触发valuechange事件
   * 而node.setDataValue会导致每选一次下拉项就导致下拉项消失一次
   * 故在多选模式下将选中值赋值给table的逻辑放到下拉项消失事件中
   * 或者当前下拉选项未显示
   */
  if (props.params.multiple && isShowDropList) {
    return;
  }
  nextTick(() => {
    _valueChangeHandle(val);
  });
}

// 下拉框变更
async function visibleChange(visible: boolean) {
  isShowDropList = visible;
  if (props.params.multiple && !visible) {
    _valueChangeHandle(value.value);
  }
  visibleChangeHandle(visible);
}

// persistent=false导致text显示成id, 下面手动处理
const selectRef = ref();

const config = getUiTheme('multipleSelectFilter');

const setSelectedValue = (_value: number[]) => {
  value.value = _value;
};
const getSelectedValue = () => {
  return value.value as number[];
};

const disabledOptionIds = props.params.disabledOptionIds?.(props.params);

const {
  visibleChangeHandle,
  dropListWidth,
  isNoData,
  appendSelectionOption,
  selectChange: _selectChange
} = useSelectV2Filter(optionsData, {
  editor: !!props.params?.editor,
  clearFilter,
  elSelect: selectRef,
  config,
  filter,
  multiple: props.params.multiple,
  retainFilterWhenSelectChange: false,
  setSelectedValue,
  getSelectedValue,
  optionsList,
  popperWidth: props.params?.popperWidth,
  disabledOptionIds: disabledOptionIds
});
</script>

<style lang="scss">
@import '../../css/common.scss';

.cell-dropdown-select-v2 {
  width: 100% !important;
  margin-left: 8px;
  margin-right: 8px;
  vertical-align: middle !important;

  .el-select-v2__selection {
    flex-wrap: nowrap;
  }

  .el-select-v2__selected-item {
    flex-wrap: nowrap;
  }

  &.is-disabled {
    cursor: default !important;

    .el-input__wrapper {
      --el-disabled-bg-color: transparent;
      --el-disabled-text-color: var(--el-input-text-color);

      border-color: transparent !important;
      box-shadow: none !important;

      input {
        cursor: default;
      }
    }
  }

  .el-input__wrapper {
    border: 1px solid #dcdfe655;
    box-shadow: none;
  }

  .el-input__wrapper:hover,
  .el-input__wrapper.is-focus {
    border-color: #dcdfe6;
    box-shadow: none;
  }
}
.cell-dropdown-select-v2-popper {
  .select-v2-filter-input {
    pointer-events: auto;
  }
  .select-v2-bottom-buttons {
    height: 32px;
    display: flex;
    align-items: center;
    background: #fff;
    z-index: 1;
    padding: 0px 12px;
    white-space: nowrap;
    box-shadow: 0 6px 0 6px #fff;
    display: flex;
    border-top: 1px solid var(--easy-dividing-line-bg-color, #e9e9ea);
    :deep(.el-button + .el-button) {
      margin-left: 8px;
    }
    .reset.el-button {
      margin-left: auto;
    }
    .plain {
      @include plain_button;
    }
    .primary {
      @include primary_button;
    }
  }
  .el-select-dropdown__list {
    min-width: 179px;
  }
  &.empty-list {
    .el-select-dropdown__option-item {
      text-align: center;
      cursor: text;
      user-select: auto;
    }
  }
  .filter-container {
    margin: 5px 10px 0px 10px;
  }
  .buttons-container {
    overflow: hidden;
  }
}
</style>
