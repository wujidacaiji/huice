<template>
  <div v-if="visible" class="sf-sel-sel sf" :double="doubleWidth">
    <span v-if="!hideLabel" class="label">{{ label }}</span>
    <ElSelect
      v-model="sel1"
      placeholder=" "
      class="sf-select left-select"
      popper-class="sf-popper"
      :style="selectStyle"
    >
      <slot />
    </ElSelect>

    <ElSelect
      v-model="sel2"
      :filterable="hasData"
      :filter-method="filter"
      clearable
      :placeholder="$t(placeholder as any) || ' '"
      class="sf-select"
      popper-class="sf-popper"
      style="width: 100%"
      @visible-change="clearFilter"
    >
      <EditableOptions
        :options-data="optionsData || []"
        :editor="editor"
        :reload="reload"
      >
        <slot name="data" />
      </EditableOptions>
    </ElSelect>
  </div>
</template>

<script setup lang="ts">
/**
 * ### 单选下拉前置单选下拉组件
 * <warning> 前置的单选下拉需通过默认插槽渲染下拉选项
 * <warning> 第二个下拉组件下拉数据可从url/transform/callback三种方式中三选一
 * <warning> 可通过 #name 插槽渲染第二个下拉组件下拉项
 */
import { ref, watch, useSlots } from 'vue';
import { ElSelect } from 'element-plus';
import { PlainObject } from '../../../../core/types';
import { useShareData } from '../../../../core/SharedData';
import {
  pinyinFilterData,
  PinyinFilterCallback
} from '../../../../core/CommonInternal';
import { DropdownEditor } from '../../../../common/DropdownEditor';
import { $t } from '../../../../core/i18n';

const props = withDefaults(
  defineProps<{
    /**
     * ### 字段key
     * 其中第一项赋值为前置下拉选中值 第二项为第二个下拉选中值
     */
    name: [string, string];
    /**
     * ### 中文名称
     */
    label: string;
    /**
     * ### 下拉组件 placeholder
     */
    placeholder?: string;
    /**
     * ### 获取下拉数据的url
     * <warning> 最低优先级
     */
    url?: string;
    /**
     * ### 获取下拉数据的数据源（变换）
     * <warning> 优先级最高
     */
    transform?: string;
    /**
     * ### 获取下拉数据的函数
     * <warning> 优先级高于url低于transform
     */
    callback?: PinyinFilterCallback;
    /**
     * ### 如若使用callback方式获取下拉数据 改选项会从查询条件中获取同名key作为callback参数
     */
    callbackParams?: string[];
    /**
     * ### 排除下拉数据中的特定ID
     */
    excludes?: number[];
    //alone?: boolean; // 独立, 默认是两个option都选择了值才会生效
    /**
     * ### 保持id的原始类型, 默认会转成number
     */
    rawId?: boolean;
    //autoSearch?: boolean,
    /**
     * ### 组件双倍宽度
     */
    double?: boolean;
    /**
     * ### 前置下拉组件样式
     */
    selectStyle?: string;
    /**
     * ### 下拉列表编辑器
     */
    editor?: DropdownEditor;
    /**
     * ### 是否默认不显示
     */
    defaultHide?: boolean;
    /**
     * ### 是否不显示label
     */
    hideLabel?: boolean;
  }>(),
  {
    selectStyle: 'width: 120px'
  }
);

// 找一条option的value
const slots = useSlots();
const firstValue = (slots.default?.()[0]?.props as any)?.value;

let sel1 = ref(firstValue);
let sel2 = ref();

// 是否隐藏
const visible = ref<boolean>();

// eslint-disable-next-line vue/no-setup-props-destructure
const sel1Name = props.name[0];
// eslint-disable-next-line vue/no-setup-props-destructure
const sel2Name = props.name[1];

const sel1Param = useShareData('search', 'params').$(sel1Name);
const sel2Param = useShareData('search', 'params').$(sel2Name);

watch(
  sel1,
  (newValue) => {
    sel1Param(newValue);
  },
  { immediate: true }
);

watch(sel2, (newValue) => {
  sel2Param(newValue);
  sel1Param(sel1.value);
});

// 只注册一个
const layout = useShareData('search', 'layout');

// 注册字段名
layout.fieldInterfaceMap.$(sel1Name)({
  label: props.label,
  hideNotify: (hidden: boolean) => {
    if (hidden) {
      sel1.value = undefined;
      sel2.value = undefined;
      visible.value = false;
    } else {
      sel1.value = firstValue;
      visible.value = true;
    }
  },
  set: (s1: number, ps: PlainObject) => {
    if (visible.value) {
      sel1.value = s1;
      sel2.value = ps[sel2Name];
    }
  },
  reset: () => {
    if (visible.value) {
      sel1.value = firstValue;
      sel2.value = undefined;
    }
  },
  name: props.name,
  defaultHide: props.defaultHide
});

// select数据绑定
const { optionsData, filter, clearFilter, reload, hasData } = pinyinFilterData(
  props.url,
  props.transform,
  props.callback,
  props.callbackParams,
  false,
  props.excludes,
  props.rawId
);

// 自动查询处理
/*const autoSearchHandle = () => {
		if(props.autoSearch) {
			exts.submit();
		}
	}*/

const doubleWidth = props.double ? '' : undefined;
</script>

<style lang="scss" scoped>
@import '../../../../css/common.scss';
.sf-sel-sel {
  display: flex;
  column-gap: 4px;
  width: 100%;
  height: var(--sf-line-height);
  background: #fff;
  padding: 0px;
  box-sizing: border-box;
  align-items: center;
  border: 1px solid var(--sf-border-color);
  border-radius: var(--sf-border-radius);
}

.label {
  color: #8f959e;
  margin-left: var(--sf-prefix-left-space);
  margin-right: var(--sf-prefix-right-space);
  padding-left: 4px;
  min-width: max-content;
}

.sf-sel-sel[double] {
  grid-column-start: span 2;
}

.sf-select {
  height: var(--sf-line-height);
  font-size: var(--sf-font-size);

  --el-font-size-base: var(--sf-font-size);

  &.left-select {
    @include left-select;
  }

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
    border-radius: var(--sf-border-radius);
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
    padding-left: 8px;
  }

  :deep(.el-input__inner:only-child) {
    padding-right: 8px;
  }

  :deep(.el-input__suffix-inner) {
    height: 100%;
  }
}
</style>
