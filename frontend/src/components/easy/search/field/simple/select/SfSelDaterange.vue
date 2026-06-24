<template>
  <div v-if="visible" class="sf-sel-dr sf">
    <ElSelect
      v-model="selValue"
      placeholder=" "
      class="sf-select"
      popper-class="sf-popper"
      :style="selectStyle"
    >
      <slot />
    </ElSelect>

    <ElDatePicker
      v-model="dateRangeValue"
      :type="`${time ? 'datetimerange' : 'daterange'}`"
      start-placeholder=" "
      end-placeholder=" "
      :shortcuts="shortcuts"
      :format="`${time ? 'YYYY-MM-DD HH:mm:ss' : 'YYYY-MM-DD'}`"
      :value-format="`${time ? 'YYYY-MM-DD HH:mm:ss' : 'YYYY-MM-DD'}`"
      :default-time="defaultTime"
      unlink-panels
      class="sf-daterange"
    />
  </div>
</template>

<script setup lang="ts">
/**
 * ### 日期范围前置下拉组件
 * <warning> 可通过默认插槽渲染下拉项
 */
import { ref, watch, useSlots } from 'vue';
import { ElDatePicker, ElSelect } from 'element-plus';
import { PlainObject } from '../../../../core/types';
import { useShareData } from '../../../../core/SharedData';

const props = withDefaults(
  defineProps<{
    /**
     * ### 字段key
     * 其中第一项赋值为下拉选中值 第二项为开始日期 第三项为结束日期
     */
    name: [string, string, string];
    /**
     * ### 中文名称
     */
    label: string;
    /**
     * ### 是否包含时间选项
     */
    time?: boolean;
    /**
     * ### 下拉组件样式
     */
    selectStyle?: string;
    /**
     * ### 是否默认隐藏
     */
    defaultHide?: boolean;
  }>(),
  {
    selectStyle: 'width: 90px',
    time: true
  }
);

// 找一条option的value
const slots = useSlots();
const firstValue = (slots.default?.()[0]?.props as any)?.value;

let selValue = ref(firstValue);
let dateRangeValue = ref<[string, string]>();
// 是否隐藏
const visible = ref<boolean>();

// eslint-disable-next-line vue/no-setup-props-destructure
const selName = props.name[0];
// eslint-disable-next-line vue/no-setup-props-destructure
const beginName = props.name[1];
// eslint-disable-next-line vue/no-setup-props-destructure
const endName = props.name[2];

const selectParam = useShareData('search', 'params').$(selName);
const dateBeginParam = useShareData('search', 'params').$(beginName);
const dateEndParam = useShareData('search', 'params').$(endName);

watch(
  selValue,
  (newValue) => {
    selectParam(newValue);
  },
  { immediate: true }
);

watch(dateRangeValue, (newValue) => {
  dateBeginParam(newValue?.[0]);
  dateEndParam(newValue?.[1]);
});

////////////////////////////
const oneDayMill = 24 * 60 * 60 * 1000;

const midNight = () => {
  const date = new Date();
  return new Date(date.getFullYear(), date.getMonth(), date.getDate());
};

// 上个月月初至月末
const lastMonth = () => {
  const d = new Date();
  const [year, month] = [d.getFullYear(), d.getMonth()];
  return [new Date(year, month - 1, 1), new Date(year, month, 0)];
};

const toTodayEnd = () => {
  const date = new Date();
  return new Date(
    date.getFullYear(),
    date.getMonth(),
    date.getDate(),
    23,
    59,
    59
  );
};

const firstDayOfThisMonth = () => {
  const date = new Date();
  return new Date(date.getFullYear(), date.getMonth(), 1, 0, 0, 0);
};

const lastDays = (days: number) => {
  const md = +midNight();

  return [new Date(md - oneDayMill * days), new Date(md - 1000)];
};

const shortcuts = [
  {
    text: '今天',
    value: () => [midNight(), new Date()]
  },
  {
    text: '昨天',
    value: () => lastDays(1)
  },
  {
    text: '近三天',
    value: () => lastDays(3)
  },
  {
    text: '近七天',
    value: () => lastDays(7)
  },
  {
    text: '近30天',
    value: () => lastDays(30)
  },
  {
    text: '上个月',
    value: lastMonth
  },
  {
    text: '本月',
    value: [firstDayOfThisMonth(), toTodayEnd()]
  }
];

const defaultTime: [Date, Date] = [
  new Date(2000, 1, 1, 0, 0, 0),
  new Date(2000, 2, 1, 23, 59, 59)
];
//////////////////////////////////////////

const layout = useShareData('search', 'layout');

// 注册字段名
layout.fieldInterfaceMap.$(selName)({
  label: props.label,
  hideNotify: (hidden: boolean) => {
    if (hidden) {
      selectParam.value = undefined;
      dateRangeValue.value = undefined;
      visible.value = false;
    } else {
      selectParam.value = firstValue;
      visible.value = true;
    }
  },
  set: (s1: number, ps: PlainObject) => {
    if (visible.value) {
      selectParam.value = s1;
      dateRangeValue.value = [ps[beginName], ps[endName]];
    }
  },
  reset: () => {
    if (visible.value) {
      selectParam.value = firstValue;
      dateRangeValue.value = undefined;
    }
  },
  name: props.name,
  defaultHide: props.defaultHide
});
</script>

<style lang="scss" scoped>
@import '../../../../css/common.scss';

.sf-sel-dr {
  display: flex;
  height: var(--sf-line-height);
  background: #fff;
  padding: 0px;
  box-sizing: border-box;
  align-items: center;
  border: 1px solid var(--sf-border-color);
  border-radius: var(--sf-border-radius);

  grid-column-start: span 2;

  .sf-select {
    height: var(--sf-line-height);
    font-size: var(--sf-font-size);

    @include left-select;

    --el-font-size-base: var(--sf-font-size);

    //width: 0;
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
      border: 1px solid transparent;
      margin-top: 0px;
      padding: 0px;
      height: calc(var(--sf-line-height) - 2px);
    }

    :deep(.el-input__wrapper.is-bordered) {
      box-shadow: none !important;
    }

    :deep(.el-input__wrapper:hover) {
      box-shadow: none !important;
      border-color: var(--sf-border-hover-color);
    }

    :deep(.el-input.is-focus .el-input__wrapper) {
      box-shadow: none !important;
      border-color: var(--sf-border-hover-color);
    }

    :deep(.el-input__inner) {
      max-height: calc(var(--sf-line-height) - 2px);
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

    :deep(.el-select-tags-wrapper) {
      padding-top: 2px;
      position: relative;
      display: flex;
      flex-wrap: nowrap;
      max-width: calc(100% - 50px);
    }

    :deep(.el-tag) {
      height: calc(var(--sf-line-height) - 10px) !important;
      margin-top: 0px;
    }
  }

  :deep(.sf-daterange) {
    box-sizing: border-box;
    flex: 1;
    // width: 100% !important;
    // height: var(--sf-line-height) !important;
    // line-height: calc(var(--sf-line-height) - 2px);
    box-shadow: none !important;
    // border-radius: var(--sf-border-radius);
    // border: 1px solid var(--sf-border-color);
    // justify-self: stretch;

    border: 1px solid transparent;

    --el-font-size-base: var(--sf-font-size);

    &:hover,
    &.is-active {
      border-color: var(--sf-border-hover-color);
    }

    .el-range-input {
      height: var(--sf-line-height) !important;
      line-height: var(--sf-line-height) !important;
    }

    .el-input__prefix {
      --el-input-icon-color: #8f959e;
    }

    .el-range-separator {
      flex: none !important;
      padding: 0 10px !important;
    }

    .el-range-input {
      flex: 1;
    }

    .el-range__icon {
      margin-right: 4px;
    }
  }
}
</style>
