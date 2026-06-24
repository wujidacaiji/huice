<!--下拉选择 + 文本-->
<template>
  <div v-if="visible" class="sf-sel-text sf" :double="doubleWidth">
    <span v-if="!hideLabel" class="label">{{ label }}</span>
    <ElSelect
      v-model="sel"
      placeholder=" "
      class="sf-select"
      popper-class="sf-popper"
      :style="selectStyle"
    >
      <slot />
    </ElSelect>

    <component
      :is="history > 0 ? ElAutocomplete : ElInput"
      v-model="text"
      class="sf-input"
      :clearable="clearable"
      :oninput="inputFilter"
      :placeholder="$t(realPlaceholder)"
      :fetch-suggestions="fetchSuggestions"
      @keyup.enter="submit"
    >
      <template v-if="help || $slots.suffix" #suffix>
        <HelpIcon v-if="help" :help="help" />
        <slot name="suffix" />
      </template>
    </component>
  </div>
</template>
<script setup lang="ts">
/**
 * ### 输入文本前置单选下拉组件
 * <warning> 单选下拉选项需通过默认插槽渲染
 */
import { ref, watch, computed, useSlots } from 'vue';
import {
  isString,
  isNumber,
  trim,
  toInteger,
  isEqual,
  isArray
} from 'lodash-es';
import { PlainObject } from '../../../../core/types';
import { useShareData } from '../../../../core/SharedData';
import HelpIcon from '../../../../common/HelpIcon.vue';

import {
  loadCondition,
  saveCondition,
  loadHistory,
  saveHistory
} from '../../SearchField';

import {
  ElInput,
  ElSelect,
  ElAutocomplete,
  AutocompleteFetchSuggestionsCallback
} from 'element-plus';
import { $t } from '../../../../core/i18n';

const props = withDefaults(
  defineProps<{
    /**
     * ### 字段key
     * 其中第一项赋值为单选下拉选中值 第二项为输入框文本值
     */
    name: [string, string];
    /**
     * ### 中文名称
     */
    label: string;
    /**
     * ### 输入框是否可清除
     */
    clearable?: boolean;
    /**
     * ### 输入框输入的值是否需转换为整数
     * <warning> 当输入内容为小数时依旧返回字符串（小数精度问题 转换为数字可能导致精度丢失）
     */
    num?: boolean;
    /**
     * ### 组件是否占两列宽度
     */
    double?: boolean;
    /**
     * ### 是否保存输入框查询过的值
     */
    persist?: boolean;
    /**
     * ### 输入框查询历史信息保存最多条数
     */
    history?: number;
    /**
     * ### 帮助文字
     */
    help?: string;
    /**
     * ### 下拉组件样式
     */
    selectStyle?: string;
    /**
     * ### 输入框描述文字
     * <warning> 若为对象类型则显示下拉组件选中项对应key的value值
     */
    placeholder?: string | Record<number | string, string>;
    //sendDefault?: boolean; // 默认发送(未选择也发送)
    /**
     * ### 是否默认隐藏
     */
    defaultHide?: boolean;
    /**
     * ### 是否不展示label文案
     */
    hideLabel?: boolean;
    /**
     * ### 输入框默认值
     */
    defaultTextValue?: string | number;
  }>(),
  {
    clearable: true,
    history: 0,
    help: undefined,
    placeholder: '',
    selectStyle: 'width: 120px',
    hideLabel: true
  }
);

// 是否隐藏
const visible = ref<boolean>();

// 检查数字有效性的函数
function isValidNumber(val: any): boolean {
  if (!val && val !== 0) return true;

  // 允许输入中的负号
  if (val === '-') return true;

  // 不允许小数点出现在第一位
  if (val === '.' || val === '-.') return false;

  // 检查完整数字的格式（整数或小数）
  return /^-?\d+(\.\d*)?$/.test(String(val));
}

function convert(v: any) {
  if (!visible.value) return undefined;

  if (!v) {
    return props.num ? undefined : '';
  }

  if (!props.num) return v && trim(v);

  // 对于数字，先验证是否合法
  if (!isValidNumber(v)) {
    return undefined;
  }

  if (isString(v) && (v as string).includes('.')) return v;
  return toInteger(v);
}

// searchPanel名
const panelName = useShareData('search', 'name');
// eslint-disable-next-line vue/no-setup-props-destructure
const selName = props.name[0];
// eslint-disable-next-line vue/no-setup-props-destructure
const textName = props.name[1];

let persistValue = props.persist
  ? (loadCondition(panelName, selName, undefined, isArray) as any)
  : undefined;

// 查询历史记录
let historyList = props.history > 0 ? loadHistory(panelName, selName) : [];

// 找一条option的value
const defaultSlot = useSlots().default?.() ?? [];
const firstValue = (defaultSlot[0]?.props as any)?.value;

const initSel = persistValue?.[0] ?? firstValue;
const initText = props.defaultTextValue ?? (props.num ? undefined : '');

const sel = ref(initSel);
const text = ref<string | number | undefined>(initText);

const selParam = useShareData('search', 'params').$(selName);
const textParam = useShareData('search', 'params').$(textName);

// 记录上一个有效数值
const lastValidValue = ref<string | number | undefined>(initText);
// 记录是否手动清空过
const isCleared = ref<boolean>(false);

watch(
  [text, sel, visible],
  ([textValue, selValue]) => {
    // 仅当props.num为true时应用数字校验逻辑
    if (props.num && textValue !== undefined) {
      // 如果当前输入为空，标记已清空
      if (textValue === '' || textValue === undefined) {
        isCleared.value = true;
        lastValidValue.value = ''; // 清空上一个有效值
      }
      // 非空输入需要验证格式
      else if (textValue !== '') {
        if (!isValidNumber(textValue)) {
          // 如果是非法数字格式，并且之前手动清空过，保持空白
          if (isCleared.value) {
            text.value = '';
          } else {
            // 否则恢复到上一个有效值
            text.value = lastValidValue.value;
          }
          return;
        } else {
          // 更新最后一个有效值，并重置清空标记
          lastValidValue.value = textValue;
          isCleared.value = false;
        }
      }
    }

    const value = convert(textValue);

    if (value === undefined) {
      selParam(undefined);
      textParam(undefined);
    } else {
      selParam(selValue);
      textParam(value);
    }
  },
  { immediate: true }
);

// 计算placeholder
const realPlaceholder = computed(() => {
  if (isString(props.placeholder)) return props.placeholder;

  if (isString(sel.value) || isNumber(sel.value)) {
    return props.placeholder[sel.value];
  }

  return '';
});

const layout = useShareData('search', 'layout');

// 注册字段名
layout.fieldInterfaceMap.$(selName)({
  label: props.label,
  hideNotify: (hidden: boolean) => {
    if (hidden) {
      visible.value = false;
      text.value = undefined;
      sel.value = undefined;
    } else {
      visible.value = true;
      text.value = initText;
      sel.value = initSel;
    }
  },
  set: (s: string, ps: PlainObject) => {
    if (visible.value) {
      sel.value = s;
      text.value = ps[textName];
    }
  },
  reset: () => {
    if (visible.value) {
      sel.value = firstValue;
      text.value = initText;
    }
  },
  persist: () => {
    // 保存历史记录
    if (props.history > 0) {
      const textValue = trim(text.value?.toString());
      if (textValue && !historyList.includes(textValue)) {
        historyList.unshift(textValue);
        if (historyList.length > props.history) {
          historyList.pop();
        }

        saveHistory(panelName, selName, historyList);
      }
    }

    const value = [sel.value];
    if (!props.persist || !visible.value || isEqual(value, persistValue)) {
      return;
    }

    const defValue = [firstValue, false];
    const isDefault = isEqual(value, defValue);
    if (isDefault && persistValue === undefined) {
      return;
    }

    persistValue = [sel.value];

    // 保存配置
    saveCondition(panelName, selName, isDefault ? undefined : persistValue);
  },
  name: props.name,
  defaultHide: props.defaultHide
});

// 历史记录下拉提示数据
function fetchSuggestions(
  query: string,
  cb: AutocompleteFetchSuggestionsCallback
) {
  const result = historyList
    .filter((e) => e.includes(query))
    .map((e) => ({ value: e }));

  cb(result);
}

const submitFunction = useShareData('search', 'submit');
const submit = () => submitFunction(false);

// 输入框限制（数字还是文本）
const inputFilter = props.num
  ? "if(value === '-') return value; let result = value.replace(/[^\\d.-]/g, ''); if(result.startsWith('.')) result = result.substring(1); if((result.match(/\\./g) || []).length > 1) { result = result.replace(/\\./g, function(match, index, string) { return index === string.indexOf('.') ? match : ''; }); } if((result.match(/-/g) || []).length > 1) { result = result.replace(/-/g, function(match, index) { return index === 0 ? match : ''; }); } return result;"
  : undefined;

// 双倍宽度
const doubleWidth = props.double ? '' : undefined;
</script>

<style lang="scss" scoped>
@import '../../../../css/common.scss';
.sf-sel-text {
  display: flex;
  width: 100%;
  height: var(--sf-line-height);
  background: #fff;
  padding: 0px;
  box-sizing: border-box;
  align-items: center;
  //@include normalBorder;
  border-radius: var(--el-border-radius-small);

  :deep(.sf-input .el-input__wrapper) {
    box-shadow: none !important;
    line-height: calc(var(--sf-line-height) - 2px);
    padding: 0 !important;

    input[oninput] {
      text-align: left;
      padding: 0 8px;
    }
  }

  :deep(.sf-input:hover) {
    border-color: var(--sf-border-hover-color);
  }

  :deep(.el-input),
  :deep(.el-autocomplete) {
    flex: 1;
    border: 1px solid transparent;
    border-radius: var(--el-border-radius-small);
    height: calc(var(--sf-line-height) - 2px);
  }
  .sf-input {
    border: 1px solid var(--sf-border-color);
    border-radius: 0 2px 2px 0;
    border-left: none;
  }

  :deep(.el-input.is-focus) {
    box-shadow: none;
  }

  :deep(.el-input__inner) {
    padding-left: 8px;
  }

  :deep(.el-input__suffix-inner) {
    padding-right: 0px;
  }

  :deep(.el-checkbox) {
    margin-right: 4px;
  }
  &:hover {
    .sf-select {
      :deep(.el-input__wrapper) {
        border-right-color: var(--sf-border-hover-color);
      }
    }
  }
}

.sf-sel-text[double] {
  grid-column-start: span 2;
}

.sf-select {
  height: var(--sf-line-height);
  font-size: var(--sf-font-size);

  --el-font-size-base: var(--sf-font-size);

  @include left-select;

  // width: min-content;
  //flex-grow: 1;

  :deep(.el-input) {
    --el-input-height: var(--sf-line-height);
    --el-input-icon-color: #8f959e;
    border-right: none;
  }

  :deep(.el-input.is-focus) {
    box-shadow: none;
  }

  :deep(.select-trigger) {
    height: var(--sf-line-height);
  }

  :deep(.el-input__wrapper) {
    box-shadow: none;
    border-radius: 2px 0 0 2px;
    border: 1px solid var(--sf-border-color);
    margin-top: 0px;
    padding: 0px;
    height: calc(var(--sf-line-height) - 4px);
  }

  :deep(.el-input__wrapper.is-bordered) {
    box-shadow: none !important;
  }

  :deep(.el-input__wrapper:hover) {
    box-shadow: none !important;
    border-color: #1656d9;
  }

  :deep(.el-input.is-focus .el-input__wrapper) {
    box-shadow: none !important;
    border-color: #1656d9;
  }

  :deep(.el-input__inner) {
    padding-left: 8px;
  }

  :deep(.el-input__inner:only-child) {
    padding-right: 8px;
  }

  :deep(.el-input__suffix-inner) {
    height: 100%;
  }
  :deep(.el-input__suffix) {
    background-color: transparent;
  }
}

.tip {
  display: inline;
}
.label {
  color: #8f959e;
  margin-left: var(--sf-prefix-left-space);
  margin-right: var(--sf-prefix-right-space);
  min-width: max-content;
}
</style>
