<template>
  <ElFormItem
    :prop="name"
    :label="$t(label)"
    :double="doubleWidth"
    :class="`fi-select-v2 theme-${config}`"
  >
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
      ref="elSelect"
      v-bind="$attrs"
      v-model="value"
      :popper-class="`fi-select-v2-popper ${
        popperClass ? popperClass : ''
      } ${dropListWidth} ${isNoData ? 'empty-list' : ''}`"
      :clearable="clearable"
      :remote-method="filter"
      :placeholder="placeholder"
      :options="appendSelectionOption"
      value-key="id"
      :remote="true"
      :multiple="multiple"
      collapse-tags
      collapse-tags-tooltip
      :max-collapse-tags="maxCollapseTags"
      :disabled="disabled"
      @visible-change="visibleChangeHandle"
      @change="selectChange"
    >
      <template #default="{ item }">
        <EditableOptionsV2
          :label="item.label"
          :value="item.id"
          :editor="editor"
          :is-create-option="item.isCreateOption"
          :is-empty-option="item.isEmptyOption"
          :reload="reload"
          :options-data="optionsData"
          :editor-mode="editorMode"
          @mouseover="showTip"
          @mouseout="clearShowTip"
        >
          <template #create>
            <slot name="create" />
          </template>
        </EditableOptionsV2>
      </template>
    </ElSelectV2>

    <HelpIcon :help="help" />
  </ElFormItem>
</template>

<script lang="ts" setup>
/**
 * ### 多选下拉组件
 * <warning> 该组件样式主题受 uiTheme.multipleSelectFilter 影响
 * <warning> 获取下拉数据可从url/transform/callback三种方式中三选一
 * <warning> 可通过默认插槽渲染下拉项 但此时多选的全选/反选等操作会失效
 * 传入未指定属性会透传到 ElSelect 组件中
 */
import { ref, computed, ComponentPublicInstance, useSlots } from 'vue';
import { ElFormItem, ElSelectV2 } from 'element-plus';
import {
  pinyinFilterData,
  PinyinFilterCallback
} from '../../../core/CommonInternal';
import { useShareData } from '../../../core/SharedData';
import { DropdownEditor } from '../../../common/DropdownEditor';
import EditableOptionsV2 from '../../../common/EditableOptionsV2.vue';
import HelpIcon from '../../../common/HelpIcon.vue';
import { isInteger, toInteger, isArray } from 'lodash-es';
import { getUiTheme, UiTheme } from '../../../core/uiTheme';
import { $t } from '../../../core/i18n';
import useSelectV2Filter from '../../../common/useSelectV2Filter';

const props = withDefaults(
  defineProps<{
    /**
     * ### post参数名
     */
    name: string;
    /**
     * ### 表单项名
     */
    label: string;
    /**
     * ### 默认值
     */
    defaultValue?: (number | string)[];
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
     * ### 如若使用callback方式获取下拉数据 该选项会从form model中获取同名key作为callback参数
     */
    callbackParams?: string[];
    /**
     * ### 排除下拉数据中的特定ID
     */
    excludes?: (number | string)[];
    /**
     * ### 保持id类型不变, 默认会转成number
     */
    rawId?: boolean;
    /**
     * ### 下拉列表编辑器
     */
    editor?: DropdownEditor;
    /**
     * ### 双倍宽度
     */
    double?: boolean;
    /**
     * ### 帮助信息
     */
    help?: string;
    /**
     * ### 输入是否可清除
     */
    clearable?: boolean;
    /**
     * ### 多选时是否将选中值按文字的形式展示
     */
    collapseTags?: boolean;
    /**
     * ### 选择项发生变化时是否保留上次筛选结果
     */
    retainFilterWhenSelectChange?: boolean;
    /**
     * ### 过滤函数
     */
    filterMethod?: (val: any) => void;
    /**
     * ### 是否自定义过滤
     */
    hasFilter?: boolean;
    popperClass?: string;
    multiple?: boolean;
    maxCollapseTags?: boolean;
    disabled?: boolean;
    editorMode?: UiTheme['selectOptionEditorMode'];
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
    disabledOptionIds?: (number | string)[];
    /**
     * 下拉数据为空时触发函数
     */
    noOptionsFun?: (text: string) => void;
    /**
     * 是否需要搜索框 default 不需要
     */
    multipleSelectFilter?: 'popper' | 'default';
  }>(),

  {
    clearable: true,
    retainFilterWhenSelectChange: false,
    collapseTags: true
  }
);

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

const { optionsData, filter, clearFilter, reload, hasData, optionsList } =
  pinyinFilterData(
    props.url,
    props.transform,
    props.callback,
    props.callbackParams,
    true,
    props.excludes,
    props.rawId,
    props.hasFilter
  );

const emits = defineEmits(['change']);

const config =
  props?.multipleSelectFilter ?? getUiTheme('multipleSelectFilter');

const model = useShareData('form', 'model');
// eslint-disable-next-line vue/no-setup-props-destructure
const name = props.name;
// 设置默认值
if (props.multiple) {
  if (props.defaultValue == undefined && model[name] === undefined) {
    model[name] = [];
  } else if (isArray(props.defaultValue) && model[name] === undefined) {
    // eslint-disable-next-line vue/no-setup-props-destructure
    model[name] = props.defaultValue;
  } else if (isArray(model[name])) {
    if (!props.rawId) {
      const arr = model[name] as any[];
      // 转成整数array
      for (let i = 0; i < arr.length; i++) {
        if (!isInteger(arr[i])) {
          arr[i] = toInteger(arr[i]);
        }
      }
    }
  } else {
    // model[name] 不是数组
    console.error('FiMselect value is not array: ', name, model[name]);
  }
} else {
  if (model[name] === undefined) {
    if (props.defaultValue !== undefined) {
      // eslint-disable-next-line vue/no-setup-props-destructure
      model[name] = props.defaultValue;
    }
  }
}

// 在form中注册
useShareData('form', 'items').$(name)(true);

// 下拉项的值为integer, 如果传进来是字符串, 转成int
const value = computed({
  get() {
    const v = model[name];
    if (!v) return v;
    return v;
  },

  set(v: (number | string)[]) {
    emits('change', v);
    model[name] = v;
  }
});

////////////////////////////////////////
// 下拉框处理
let elSelect = ref<ComponentPublicInstance<{
  focus: () => void;
  blur: () => void;
  input: HTMLInputElement;
}> | null>(null);

const setSelectedValue = (value: number[]) => {
  model[name] = value;
  emits('change', value);
};
const getSelectedValue = () => {
  return model[name];
};

const slots = useSlots();

const disabledOptionIds = ref(props.disabledOptionIds);

watch(
  () => props.disabledOptionIds,
  () => {
    disabledOptionIds.value = props.disabledOptionIds;
  },
  {
    deep: true
  }
);

watch(
  () => optionsData.value,
  (newVal, oldVal) => {
    if (!newVal?.length && !!oldVal.length) {
      props?.noOptionsFun && props.noOptionsFun(filterInputText.value);
    }
  },
  {
    deep: true
  }
);

const {
  visibleChangeHandle,
  dropListWidth,
  isNoData,
  appendSelectionOption,
  filterInputText,
  selectChange
} = useSelectV2Filter(optionsData, {
  editor: !!props.editor,
  clearFilter,
  elSelect,
  config,
  filter,
  multiple: props.multiple,
  retainFilterWhenSelectChange: props.retainFilterWhenSelectChange,
  setSelectedValue,
  getSelectedValue,
  footerMiddleSlot: slots.footer_middle as any,
  footerLineSlot: slots.footer_line as any,
  optionsList,
  popperWidth: props.popperWidth,
  disabledOptionIds: disabledOptionIds
});

// 双倍宽度
const doubleWidth = props.double ? '' : undefined;

defineExpose({ elSelect });
</script>

<style lang="scss" scoped>
@import '../../../css/common.scss';
@import './common.scss';
.fi-select-v2 {
  height: var(--fi-line-height);
  font-size: var(--fi-font-size);

  /*
    多选时 选中tag不换行样式修改 与element-plus新版样式不一致了
  */
  :deep(.el-select-v2) {
    max-width: 100%;
    overflow: hidden;
    // 防止flex布局中，上一个fiSelect的tooltip被下一个fiSelect的选中tag遮挡
    &:hover,
    &:focus-within {
      z-index: 2;
    }

    .el-select-v2__selection {
      flex-wrap: nowrap;
      max-width: 100%;
      .el-select-v2__selected-item {
        flex-wrap: nowrap;
        max-width: 100%;
        .el-tag.is-closable {
          min-width: 0;
          max-width: 100%;
          .el-tag__content {
            min-width: 0;
            max-width: 100%;
            .el-select-v2__tags-text {
              min-width: 0;
              max-width: 100% !important;
            }
          }
        }
      }
    }
  }

  :deep(.el-input) {
    height: var(--fi-line-height);

    --el-input-height: calc(var(--fi-line-height) - 2px);
    --el-font-size-base: var(--fi-font-size);
    --el-input-icon-color: #8f959e;
  }

  :deep(.el-input__wrapper) {
    box-shadow: none;
    border-radius: var(--fi-border-radius);
    border: 1px solid var(--fi-border-color);
    padding-top: 0;
    padding-bottom: 0;
  }

  :deep(.el-select__tags) {
    flex-wrap: nowrap;
  }

  .search-input {
    position: sticky;
    left: 0;
    top: 0;
    border: 1px solid red;
  }

  &.theme-popper {
    :deep(.el-select__tags) {
      cursor: pointer;
      input {
        visibility: hidden;
      }
    }
  }

  :deep(.el-input__wrapper:hover) {
    box-shadow: none !important;
    border-color: var(--fi-border-hover-color);
  }

  :deep(.el-input.is-focus) {
    box-shadow: none;
  }

  :deep(.el-input.is-focus .el-input__wrapper) {
    box-shadow: none !important;
    border-color: var(--fi-border-hover-color);
  }

  :deep(.el-input__prefix) {
    max-width: var(--fi-prefix-width);
    margin-right: var(--fi-prefix-right-space);
    padding-left: 12px;
  }

  :deep(.el-input__prefix-inner) {
    display: block;
    max-width: var(--fi-prefix-width);
    overflow: hidden;
    text-overflow: ellipsis;
    text-align: left;
  }

  :deep(.el-select-tags-wrapper) {
    white-space: nowrap;
  }

  :deep(.el-input__prefix-inner:hover) {
    overflow: visible;
  }

  .el-select + .el-icon {
    margin-left: 8px;
  }
  :deep(.el-select) {
    @include fi_container_width;
  }
}

.fi-select-v2[double] {
  grid-column-start: span 2;
}

:deep(.el-select-v2__wrapper) {
  height: 100%;
}
</style>

<style lang="scss">
@import '../../../css/common.scss';

.fi-select-v2-popper {
  .select-v2-filter-input {
    pointer-events: auto;
  }
  .select-v2-bottom-buttons-container {
    padding: 0px 12px;
  }

  .select-v2-bottom-buttons {
    height: 32px;
    display: flex;
    align-items: center;
    background: #fff;
    z-index: 1;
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
