<!--下拉选择 + 文本-->
<template>
  <div v-if="visible" class="sf-sel-text sf" :double="doubleWidth">
    <ElSelect
      ref="selectRef"
      v-model="sel"
      placeholder=" "
      class="sf-select"
      popper-class="sf-popper"
      :style="selectStyle"
      @change="onSelectValueChange"
      @visible-change="refreshRadioText"
    >
      <ElRadioGroup v-model="radio" @change="refreshRadioText">
        <ElRadio v-for="item in radioData" :key="item.id" :label="item.id">
          {{ item.label }}
        </ElRadio>
      </ElRadioGroup>
      <slot />
    </ElSelect>
    <slot name="input_field"> </slot>
  </div>
</template>
<script setup lang="ts">
/**
 * ### 输入文本前置带单选框的单选下拉组件
 * <warning> 单选下拉选项需通过默认插槽渲染
 */
import {
  ref,
  watch,
  useSlots,
  onMounted,
  Ref,
  toRef,
  nextTick,
  Fragment
} from 'vue';
import { ElRadioGroup, ElRadio } from 'element-plus';
import { useShareData } from '../../../../core/SharedData';
import { IdLabelList, PlainObject } from '../../../../core/types';
import { loadCondition, saveCondition, loadHistory } from '../../SearchField';
import { isEqual, isArray } from 'lodash-es';

type Value = string | number | boolean | undefined;

const props = withDefaults(
  defineProps<{
    /**
     * ### 字段key
     * 其中第一项赋值为单选下拉选中值 第二项为单选框选中值
     */
    name: [string, string];
    /**
     * ### 中文名称
     */
    label: string;
    /**
     * ### 单选框数据列表
     */
    radioData: IdLabelList;
    /**
     * ### 组件是否占两列宽度
     */
    double?: boolean;
    /**
     * ### 是否保存输入框查询过的值
     */
    persist?: boolean;
    /**
     * ### 帮助文字
     */
    help?: string;
    /**
     * ### 下拉组件样式
     */
    selectStyle?: string;
    /**
     * 不在label中追加模糊/精确
     */
    hideRadioText?: boolean;
    /**
     * ### 输入框描述文字
     * <warning> 若为对象类型则显示下拉组件选中项对应key的value值
     */
    placeholder?: string | Record<number | string, string>;
    //sendDefault?: boolean; // 默认发送(未选择也发送)
    /**
     * ### 是否默认隐藏
     */
    defaultHide?: boolean; // 默认不显示
    // 默认选中单选项的值
    defaultValue?: [Value, Value];
    persistHook?: () => void;
  }>(),
  {
    help: undefined,
    hideRadioText: false,
    placeholder: '',
    selectStyle: 'width: 150px'
  }
);

// 是否隐藏
const visible = ref<boolean>();

// searchPanel名
const panelName = useShareData('search', 'name');
// eslint-disable-next-line vue/no-setup-props-destructure
const selName = props.name[0];
// eslint-disable-next-line vue/no-setup-props-destructure
const radioName = props.name[1];

let persistValue = props.persist
  ? (loadCondition(panelName, selName, undefined, isArray) as any)
  : undefined;

// 找一条option的value
let defaultSlot: any = useSlots().default?.() ?? [];
if (defaultSlot[0]?.type == Fragment) {
  defaultSlot = defaultSlot[0].children as any;
}
const selectValues = defaultSlot
  .map((_: PlainObject) => {
    return _.props?.value;
  })
  .filter((item: Value) => item != undefined);
const firstValue = (defaultSlot[0]?.props as any)?.value;

const hasPersistValue = selectValues.includes(persistValue?.[0]);
const initSel = hasPersistValue
  ? persistValue?.[0]
  : props.defaultValue?.[0] ?? firstValue;
const initRadio =
  persistValue?.[1] ?? props.defaultValue?.[1] ?? props.radioData?.[0]?.id;

// select中显示文本处理
const selectRef = ref();
let selectedLabel: Ref<string>;
// option map
let optionMap: Map<string | number | undefined, { currentLabel: string }>;

function refreshRadioText() {
  if (selectedLabel && optionMap.has(sel.value)) {
    const value = radio.value;
    const item = props.radioData.find((e) => e.id == value);

    selectedLabel.value =
      optionMap.get(sel.value)?.currentLabel ;

    if (!props.hideRadioText) {
      selectedLabel.value += '(' + item?.label + ')';
    }
  }
}

const setSelHandle = () => {
  if (selectRef.value) {
    optionMap = selectRef.value.options;
    selectedLabel = toRef(selectRef.value, 'selectedLabel');
  }
};

onMounted(() => {
  if (!visible.value) {
    return;
  }
  optionMap = selectRef.value.options;
  selectedLabel = toRef(selectRef.value, 'selectedLabel');
  refreshRadioText();
});

watch(visible, (newValue) => {
  if (newValue && !optionMap) {
    nextTick(() => {
      if (selectRef.value) {
        optionMap = selectRef.value.options;
        selectedLabel = toRef(selectRef.value, 'selectedLabel');
        refreshRadioText();
      }
    });
  }
});

function onSelectValueChange() {
  nextTick(() => {
    refreshRadioText();
  });
}

//////////////////////////////////////////
const radio = ref<number | string | undefined>(initRadio);
const sel = ref(initSel);

const selParam = useShareData('search', 'params').$(selName);
const radioParam = useShareData('search', 'params').$(radioName);

watch(
  [radio, sel, visible],
  ([radioValue, selValue]) => {
    selParam(selValue);
    radioParam(radioValue);
  },
  { immediate: true }
);

const layout = useShareData('search', 'layout');

// 注册字段名
layout.fieldInterfaceMap.$(selName)({
  label: props.label,
  hideNotify: (hidden: boolean) => {
    if (hidden) {
      visible.value = false;
      radio.value = undefined;
      sel.value = undefined;
    } else {
      visible.value = true;
      radio.value = initRadio;
      sel.value = initSel;
      nextTick(() => {
        // 隐藏后再显示出来需重新将下拉相关属性赋值到变量里
        // 因为隐藏后组件select卸载导致之前变量引用不对
        setSelHandle();
        onSelectValueChange();
      });
    }
  },
  set: (s: number, ps: PlainObject) => {
    if (visible.value) {
      sel.value = s ?? props.defaultValue?.[0];
      radio.value = ps[radioName] ?? props.defaultValue?.[1];
      onSelectValueChange();
    }
  },
  reset: () => {
    if (visible.value) {
      sel.value = firstValue;
      radio.value = props.radioData?.[0]?.id;
      onSelectValueChange();
    }
  },
  persist: () => {
    props.persistHook?.();
    const value = [sel.value, radio.value];
    if (!props.persist || !visible.value || isEqual(value, persistValue)) {
      return;
    }

    const defValue = [firstValue, false];
    const isDefault = isEqual(value, defValue);
    if (isDefault && persistValue === undefined) {
      return;
    }

    persistValue = [sel.value, radio.value];

    // 保存配置
    saveCondition(panelName, selName, isDefault ? undefined : persistValue);
  },
  name: props.name,
  defaultHide: props.defaultHide
});

// 双倍宽度
const doubleWidth = props.double ? '' : undefined;

// mac上差一像素对齐
const isMac = navigator.userAgent.includes('Mac');
const devicePixelRatio = window.devicePixelRatio;
const wrapperMarginTop = isMac ? `calc(-1px / ${devicePixelRatio})` : '0px';
</script>

<style lang="scss" scoped>
@import '../../../../css/common.scss';
.sf-sel-text {
  display: flex;
  // column-gap: 4px;
  width: 100%;
  height: var(--sf-line-height);
  background: #fff;
  padding: 0px;
  box-sizing: border-box;
  align-items: center;
  //@include normalBorder;
  // border: 1px solid var(--sf-border-color);
  // border-radius: var(--el-border-radius-small);
  border: none;

  :deep(.el-input .el-input__wrapper) {
    padding: 0;
  }

  :deep(.el-input .el-input__wrapper .el-input__inner) {
    padding: 0 8px;
  }

  :deep(.sf-input .el-input__wrapper) {
    box-shadow: none !important;
    height: calc(var(--sf-line-height) - 2px);
    padding: 0 !important;
    border-radius: 0 var(--el-border-radius-small) var(--el-border-radius-small)
      0;
    border: 1px solid var(--sf-border-color);
    border-left: none;
    margin-top: v-bind(wrapperMarginTop);

    input[oninput] {
      text-align: center;
      padding: 0 8px;
    }
    &:hover {
      border-color: var(--sf-border-hover-color);
    }
  }

  :deep(.sf-input:hover) {
    border-color: var(--sf-border-hover-color);
  }

  :deep(.el-input),
  :deep(.el-autocomplete) {
    flex: 1;
  }

  :deep(.el-input.is-focus) {
    box-shadow: none;
  }

  :deep(.el-input__inner) {
    padding-left: 8px;
  }

  :deep(.el-input__inner:only-child) {
    padding-right: 1px;
  }

  :deep(.el-input__suffix-inner) {
    padding-right: 1px;
  }

  :deep(.el-checkbox) {
    margin-right: 4px;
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
    border-left: none;
  }

  :deep(.el-input.is-focus) {
    box-shadow: none;
  }

  :deep(.select-trigger) {
    height: var(--sf-line-height);
  }

  :deep(.el-input__wrapper) {
    box-shadow: none;
    border-radius: var(--el-border-radius-small) 0 0
      var(--el-border-radius-small);
    border: 1px solid var(--sf-border-color);
    height: calc(var(--sf-line-height) - 2px);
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
    padding-left: 0px;
  }

  :deep(.el-input__suffix-inner) {
    height: 100%;
  }
}

.tip {
  display: inline;
}

.sf-sel-text {
  &:hover,
  &:focus-within {
    .sf-select {
      :deep(.el-input__wrapper) {
        border-right-color: var(--sf-border-hover-color);
      }
    }
  }
}

:deep(.el-input-group__append) {
  border-left: 1px solid var(--sf-border-color);
}
:deep(.sf-input-cont .sf-input) {
  border-left: none;
  border-top-left-radius: 0;
  border-bottom-left-radius: 0;

  .el-input__wrapper {
    border: none;
  }
}
.sf-right {
  flex: 1;
}
</style>
