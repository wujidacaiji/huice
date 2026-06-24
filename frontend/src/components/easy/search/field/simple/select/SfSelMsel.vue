<template>
  <div v-if="visible" class="sf-sel-msel sf" :double="doubleWidth">
    <div class="label-select">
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
    </div>
    <div class="content-select">
      <ElSelect
        v-model="sel2"
        :filterable="hasData"
        clearable
        multiple
        collapse-tags
        collapse-tags-tooltip
        :max-collapse-tags="maxCollapseTags"
        :filter-method="filter"
        placeholder=" "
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

        <!--template #action>
        <ElButton size="small" @click.stop="selectAll">全选</ElButton>
        <ElButton size="small" @click.stop="reverseSelect">反选</ElButton>
        <ElButton size="small" @click.stop="resetSelect">重置</ElButton>
        <ElButton size="small" type="primary" @click.stop="closeDropdown"
          >确定</ElButton
        >
      </template-->
      </ElSelect>
    </div>
  </div>
</template>

<script setup lang="ts">
/**
 * ### 多选下拉前置单选下拉
 * <warning> 单选下拉项需通过默认插槽渲染
 * <warning> 多选下拉项可通过 #data 插槽渲染
 * <warning> 获取多选下拉数据可从url/transform/callback三种方式中三选一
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
import EditableOptions from '../../../../common/EditableOptions.vue';

const props = withDefaults(
  defineProps<{
    /**
     * ### 字段key
     * 其中第一项赋值为单选下拉选中值 第二项为多选下拉选中值
     */
    name: [string, string];
    /**
     * ### 中文名称
     */
    label: string;
    /**
     * ### 获取多选下拉数据的url
     * <warning> 最低优先级
     */
    url?: string;
    /**
     * ### 获取多选下拉数据的数据源（变换）
     * <warning> 优先级最高
     */
    transform?: string;
    /**
     * ### 获取多选下拉数据的函数
     * <warning> 优先级高于url低于transform
     */
    callback?: PinyinFilterCallback;
    /**
     * ### 如若使用callback方式获取下拉数据 改选项会从查询条件中获取同名key作为callback参数
     */
    callbackParams?: string[];
    /**
     * ### 排除多选下拉数据中的特定ID
     */
    excludes?: number[];
    /**
     * ### 保持多选下拉id的原始类型, 默认会转成number
     */
    rawId?: boolean;
    /**
     * ### 多选下拉变更时,是否发起列表查询
     */
    autoSearch?: boolean;
    /**
     * ### 双倍宽度
     */
    double?: boolean;
    /**
     * ### 显示的 Tag 的最大数量
     */
    maxCollapseTags?: number;
    /**
     * ### 单选下拉组件样式
     */
    selectStyle?: string;
    /**
     * ### 多选下拉列表编辑器
     */
    editor?: DropdownEditor; // 下拉列表编辑器
    /**
     * ### 是否默认隐藏
     */
    defaultHide?: boolean;
    /**
     * ### 是否隐藏label
     */
    hideLabel?: boolean;
  }>(),
  {
    maxCollapseTags: 1,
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
    sel1Param(sel2.value ? newValue : undefined);
  },
  { immediate: true }
);

watch(sel2, (newValue) => {
  sel2Param(newValue);
  if (!newValue) {
    sel1Param(undefined);
  } else {
    sel1Param(sel1.value);
  }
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

/// 按钮处理
// 关闭dropdown popup
// const elSelect = ref();
// const closeDropdown = () => {
//   elSelect.value.blur?.();

//   setTimeout(() => {
//     elSelect.value.blur?.();
//   }, 0);
// };

// // 全选所有dropdown项
// const selectAll = () => {
//   const result = [] as (number | string)[];
//   for (let item of Object.values(optionsData.value)) {
//     result.push(item.id);
//   }
//   sel2.value = result;
// };

// // 反选dropdown
// const reverseSelect = () => {
//   const result = [] as (number | string)[];
//   for (let item of Object.values(optionsData.value)) {
//     if (!sel2.value.includes(item.id)) {
//       result.push(item.id);
//     }
//   }
//   sel2.value = result;
// };

// const resetSelect = () => {
//   sel2.value = [];
// };

const doubleWidth = props.double ? '' : undefined;
</script>

<style lang="scss" scoped>
@import '../../../../css/common.scss';
.sf-sel-msel {
  display: flex;
  // column-gap: 4px;
  height: var(--sf-line-height);
  background: #fff;
  padding: 0px;
  box-sizing: border-box;
  align-items: center;
  // border: 1px solid var(--sf-border-color);
  // border-radius: var(--sf-border-radius);
  :deep(.el-input__wrapper) {
    background: none;
  }
  .label-select,
  .content-select {
    --radius: var(--el-input-border-radius, 2px);
    border: 1px solid var(--sf-border-color);
    &:hover {
      border-color: var(--sf-border-hover-color);
    }
    :deep(.el-input__wrapper) {
      box-shadow: none !important;
    }
  }
  .label-select {
    display: flex;
    align-items: center;
    border-radius: var(--radius) 0 0 var(--radius);
    border-right: none;
    &:hover + .content-select {
      border-left-color: var(--sf-border-hover-color);
    }
  }
  .content-select {
    border-radius: 0 var(--radius) var(--radius) 0;
    flex: 1;
  }
}

.sf-sel-msel[double] {
  grid-column-start: span 2;
}

.sf-select {
  height: var(--sf-line-height);
  font-size: var(--sf-font-size);

  --el-font-size-base: var(--sf-font-size);

  &.left-select {
    @include left-select;
  }

  :deep(.el-input__wrapper:hover) {
    box-shadow: none !important;
  }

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
    border: none;
    margin-top: 0px;
    padding: 0px;
    height: calc(var(--sf-line-height) - 2px);
  }

  :deep(.el-input__wrapper.is-bordered) {
    box-shadow: none !important;
  }

  :deep(.el-input.is-focus .el-input__wrapper) {
    box-shadow: none !important;
    // border-color: var(--sf-border-hover-color);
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

.label {
  color: #8f959e;
  margin-left: var(--sf-prefix-left-space);
  margin-right: var(--sf-prefix-right-space);
  min-width: max-content;
}
</style>
