<template>
  <el-scrollbar ref="scrollbar" tag="ul" :max-height="maxHeight">
    <div :class="[ns.b('dropdown'), ns.is('multiple', multiple), popperClass]">
      <slot />
    </div>
  </el-scrollbar>
</template>

<script lang="ts" setup>
import { computed, ref, toRaw, shallowRef, provide, reactive } from 'vue';
import { isObject, toRawType } from '@vue/shared';
import { useNamespace, selectKey, ElScrollbar } from 'element-plus';
import type { SelectOptionProxy } from 'element-plus';
import { get, isEqual } from 'lodash-es';

const UPDATE_MODEL_EVENT = 'update:modelValue';
const CHANGE_EVENT = 'change';

const props = withDefaults(
  defineProps<{
    multiple?: boolean;
    filterable?: boolean;
    modelValue?: string | number | string[] | number[];
    valueKey?: string;
    multipleLimit?: number;
    maxHeight?: string;
    popperClass?: string;
  }>(),
  {
    valueKey: 'value',
    multipleLimit: 0,
    modelValue: undefined,
    maxHeight: undefined,
    popperClass: undefined
  }
);

const emits = defineEmits<{
  (e: typeof UPDATE_MODEL_EVENT, val: any): void;
  (e: typeof CHANGE_EVENT, val: any): void;
}>();

//const select = inject(selectKey)!;
const ns = useNamespace('select');

const options = ref(new Map());
const cachedOptions = ref(new Map());
const optionsCount = ref(0);
const filteredOptionsCount = ref(0);
const selected = ref(props.multiple ? [] : ({} as any));

const cachedOptionsArray = computed(() =>
  Array.from(cachedOptions.value.values())
);

const getOption = (
  value: string | number | string[] | number[] | undefined
) => {
  let option;
  const isObjectValue = toRawType(value).toLowerCase() === 'object';
  const isNull = toRawType(value).toLowerCase() === 'null';
  const isUndefined = toRawType(value).toLowerCase() === 'undefined';

  for (let i = cachedOptions.value.size - 1; i >= 0; i--) {
    const cachedOption = cachedOptionsArray.value[i];
    const isEqualValue = isObjectValue
      ? get(cachedOption.value, props.valueKey) === get(value, props.valueKey)
      : cachedOption.value === value;
    if (isEqualValue) {
      option = {
        value,
        currentLabel: cachedOption.currentLabel,
        isDisabled: cachedOption.isDisabled
      };
      break;
    }
  }
  if (option) return option;

  const label = isObjectValue
    ? (value as any).label
    : !isNull && !isUndefined
    ? value
    : '';
  const newOption = {
    value,
    currentLabel: label
  };
  if (props.multiple) {
    (newOption as any).hitState = false;
  }
  return newOption;
};

const getValueIndex = (arr: any[] = [], value: any) => {
  if (!isObject(value)) return arr.indexOf(value);

  const valueKey = props.valueKey;
  let index = -1;
  arr.some((item, i) => {
    if (toRaw(get(item, valueKey)) === get(value, valueKey)) {
      index = i;
      return true;
    }
    return false;
  });
  return index;
};

const emitChange = (val: any) => {
  if (!isEqual(props.modelValue, val)) {
    emits(CHANGE_EVENT, val);
  }
};

const handleOptionSelect = (option: SelectOptionProxy, _byClick: boolean) => {
  if (props.multiple) {
    const value = ((props.modelValue as any) || []).slice();
    const optionIndex = getValueIndex(value, option.value);
    if (optionIndex > -1) {
      value.splice(optionIndex, 1);
    } else if (props.multipleLimit <= 0 || value.length < props.multipleLimit) {
      value.push(option.value);
    }
    emits(UPDATE_MODEL_EVENT, value);
    emitChange(value);
    /*
    if (option.created) {
      states.query = '';
      handleQueryChange('');
      states.inputLength = 20;
    }
    if (props.filterable) input.value?.focus();*/
  } else {
    emits(UPDATE_MODEL_EVENT, option.value);
    emitChange(option.value);
  }

  //states.isSilentBlur = byClick;
  //setSoftFocus();
  //if (states.visible) return;
  /*nextTick(() => {
    scrollToOption(option);
  });*/
};

// 初始化
const setSelected = () => {
  if (!props.multiple) {
    const option = getOption(props.modelValue);
    selected.value = option;

    //if (props.filterable) states.query = states.selectedLabel;
    return;
  }

  const result: any[] = [];
  if (Array.isArray(props.modelValue)) {
    props.modelValue.forEach((value) => {
      result.push(getOption(value));
    });
  }
  selected.value = result;
};

const onOptionCreate = (vm: SelectOptionProxy): void => {
  optionsCount.value++;
  filteredOptionsCount.value++;
  options.value.set(vm.value, vm);
  cachedOptions.value.set(vm.value, vm);
};

const onOptionDestroy = (
  key: number | string | Record<string, any>,
  vm: SelectOptionProxy
): void => {
  if (options.value.get(key) === vm) {
    optionsCount.value--;
    filteredOptionsCount.value--;
    options.value.delete(key);
  }
};

/*
const scrollToOption = (option: any) => {
  const targetOption = Array.isArray(option) ? option[0] : option;
  let target = null;

  if (targetOption?.value) {
    const options = optionsArray.value.filter(
      (item) => item.value === targetOption.value
    );
    if (options.length > 0) {
      target = options[0].$el;
    }
  }

  target?.scrollToView();

  scrollbar.value?.handleScroll();
};*/

const optionsArray = computed(() => Array.from(options.value.values()));

const queryChange = shallowRef({ query: '' }) as any;
const groupQueryChange = shallowRef('') as any;

provide(
  selectKey,
  reactive({
    props,
    options,
    optionsArray,
    cachedOptions,
    optionsCount,
    filteredOptionsCount,
    hoverIndex: -1,
    handleOptionSelect,
    onOptionCreate,
    onOptionDestroy: onOptionDestroy as any,
    selectWrapper: null as unknown as HTMLElement,
    selected,
    setSelected,
    queryChange,
    groupQueryChange
  } as any)
);

const scrollbar = ref();
</script>

<style lang="scss" scoped>
:deep(.el-scrollbar__view) {
  margin: 0px !important;
  padding: 0px !important;
}
</style>
