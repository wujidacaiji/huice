<template>
  <CFormItem :prop="name" :field-value="value" :class="{ disabled }">
    <div ref="containerRef" class="c-input-suggest-wrapper">
      <el-input
        ref="inputRef"
        v-model="value"
        class="cell-input-suggest"
        :disabled="disabled"
        :maxlength="params.maxlength ?? 255"
        :show-word-limit="params.showWordLimit"
        :placeholder="params.placeholder || ''"
        :title="value"
        @change="handleChange"
        @focus="handleFocus"
        @blur="handleBlur"
        @keydown.stop="noop"
        @click.stop="noop"
      />

      <!-- el-popover 虚拟触发，锚点为容器元素 -->
      <el-popover
        :visible="dropdownVisible"
        placement="bottom-start"
        :width="dropdownWidth"
        :teleported="true"
        virtual-triggering
        :virtual-ref="containerRef"
        :show-arrow="false"
        :offset="4"
        popper-class="c-input-suggest-popper"
      >
        <div class="c-input-suggest-dropdown" @mousedown.prevent>
          <el-scrollbar max-height="200px">
            <div
              v-for="option in options"
              :key="option.value"
              class="c-input-suggest-option"
              :class="{
                'is-selected': selectedSet.has(option.value),
                'is-overflow': isOptionOverflow(option),
              }"
              @click="toggleOption(option)"
              @mouseenter="(e) => handleOptionMouseEnter(e, option)"
              @mouseleave="handleOptionMouseLeave"
            >
              <el-checkbox
                :model-value="selectedSet.has(option.value)"
                :disabled="isOptionOverflow(option)"
                class="c-input-suggest-checkbox"
              />
              <span class="c-input-suggest-label">{{ option.label }}</span>
            </div>
          </el-scrollbar>
          <div v-if="!options.length" class="c-input-suggest-empty">无数据</div>
        </div>
      </el-popover>

      <!-- 共享单一 el-tooltip 实例，虚拟触发 -->
      <el-tooltip
        virtual-triggering
        :virtual-ref="tooltipTriggerEl"
        :visible="tooltipVisible"
        content="已达最大长度限制"
        placement="right"
        :teleported="true"
      />
    </div>
  </CFormItem>
</template>

<script lang="ts" setup>
import { ref, computed } from 'vue';
import { ElInput } from 'element-plus';
import { ICellRendererParams } from 'ag-grid-community';
import { useShareData } from '../../core/SharedData';
import { noop, isFunction, isString } from 'lodash-es';
import CFormItem from './CFormItem.vue';

export interface InputSuggestOption {
  label: string;
  value: string;
}

const props = defineProps<{
  params: ICellRendererParams<any> & {
    fieldName?: string;
    /** 禁用，支持 boolean / 字段名字符串 / 函数 */
    disabled?: boolean | string | ((ps: ICellRendererParams<any>) => boolean);
    /** 常用建议项列表 */
    options?: InputSuggestOption[] | (() => InputSuggestOption[]);
    /** 分隔符，默认英文逗号 */
    separator?: string;
    /** 最大输入长度 */
    maxlength?: number;
    /** 是否显示字数统计 */
    showWordLimit?: boolean;
    /** 占位文本 */
    placeholder?: string;
    valueChange?: (
      params: ICellRendererParams<any>,
      newValue: any,
      oldValue: string
    ) => void;
  };
}>();

// 字段名
const name = props.params.fieldName || props.params.colDef?.field!;

const tableSetting = useShareData('table', 'setting');

const disabled = computed(() => {
  if (tableSetting?.disabledEdit) return true;
  const paramsDisabled = props.params.disabled;
  return isString(paramsDisabled)
    ? !!props.params.data[paramsDisabled]
    : isFunction(paramsDisabled)
    ? paramsDisabled(props.params)
    : paramsDisabled;
});

/** 分隔符 */
const separator = props.params.separator ?? ',';

/** 建议项列表 */
const options = computed<InputSuggestOption[]>(() => {
  const raw = props.params.options;
  if (!raw) return [];
  return typeof raw === 'function' ? raw() : raw;
});

const value = ref<string>(props.params.value ?? '');

/** 已选集合 */
const selectedSet = computed(() => {
  const vals = (value.value || '')
    .split(separator)
    .map((s) => s.trim())
    .filter(Boolean);
  return new Set(vals);
});

const containerRef = ref<HTMLDivElement>();
const inputRef = ref<InstanceType<typeof ElInput>>();
const dropdownVisible = ref(false);
const dropdownWidth = ref(200);

/** 共享 tooltip 的虚拟锚点与可见状态 */
const tooltipTriggerEl = ref<HTMLElement | undefined>();
const tooltipVisible = ref(false);

const handleOptionMouseEnter = (event: MouseEvent, option: InputSuggestOption) => {
  if (isOptionOverflow(option)) {
    tooltipTriggerEl.value = event.currentTarget as HTMLElement;
    tooltipVisible.value = true;
  }
};

const handleOptionMouseLeave = () => {
  tooltipVisible.value = false;
};

const showDropdown = () => {
  dropdownWidth.value = containerRef.value?.offsetWidth || 200;
  dropdownVisible.value = true;
};

const hideDropdown = () => {
  dropdownVisible.value = false;
};

const handleFocus = () => {
  if (disabled.value || !options.value.length) return;
  showDropdown();
};

const handleBlur = () => {
  hideDropdown();
  // 清理末尾多余分隔符
  const cleaned = (value.value || '').replace(
    new RegExp(`[${escapeSep(separator)}\\s]+$`),
    ''
  );
  const finalVal = cleaned !== value.value ? cleaned : value.value;
  if (cleaned !== value.value) {
    value.value = cleaned;
  }
  // 失焦时统一提交（包含建议项勾选后累积的变更）
  if (finalVal !== (props.params.value ?? '')) {
    commitChange(finalVal);
  }
};

async function handleChange(val: string) {
  // 手动输入（Enter 提交且下拉未展开时）直接提交
  if (!dropdownVisible.value) {
    await commitChange(val);
  }
}

async function commitChange(val: string) {
  const old = props.params.value;
  try {
    if (props.params.valueChange) {
      await props.params.valueChange(props.params, val, old);
    }
    props.params.node.setDataValue(name, val, 'form');
  } catch (e) {
    value.value = old;
    throw e;
  }
}

/** 判断某建议项加入后是否超出 maxlength */
const isOptionOverflow = (option: InputSuggestOption) => {
  if (selectedSet.value.has(option.value)) return false;
  const maxlength = props.params.maxlength ?? 255;
  const currentValues = (value.value || '')
    .split(separator)
    .map((s) => s.trim())
    .filter(Boolean);
  const preview = [...currentValues, option.value].join(separator);
  return preview.length > maxlength;
};

/** 切换建议项选中/取消 - 只更新本地值，失焦时统一提交，避免 setDataValue 触发 ag-grid 重渲染单元格 */
const toggleOption = (option: InputSuggestOption) => {
  const currentValues = (value.value || '')
    .split(separator)
    .map((s) => s.trim())
    .filter(Boolean);

  const index = currentValues.indexOf(option.value);
  if (index > -1) {
    currentValues.splice(index, 1);
  } else {
    const maxlength = props.params.maxlength ?? 255;
    const preview = [...currentValues, option.value].join(separator);
    if (preview.length > maxlength) return;
    currentValues.push(option.value);
  }

  value.value = currentValues.join(separator);
  // 不在此处调用 commitChange，防止 setDataValue 刷新单元格导致下拉关闭
};

function escapeSep(str: string) {
  return str.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
}
</script>

<style lang="scss">
.c-input-suggest-wrapper {
  width: 100%;
}

.cell-input-suggest {
  width: calc(100% - 8px * 2) !important;
  box-sizing: border-box;
  margin-left: 8px;
  margin-right: 8px;
  vertical-align: middle !important;

  &.is-disabled,
  &.is-disabled:hover {
    cursor: default !important;

    .el-input__wrapper {
      --el-disabled-bg-color: transparent;
      --el-disabled-text-color: var(--el-input-text-color);
      border-color: transparent !important;
      background: transparent !important;
      box-shadow: none !important;

      input {
        cursor: default;
      }
    }
  }

  .el-input__wrapper {
    border: 1px solid #dcdfe655;
    box-shadow: none;
    padding: 1px 11px;
  }

  .el-input__wrapper:hover,
  .el-input__wrapper.is-focus {
    border-color: #dcdfe6;
    box-shadow: none;
  }
}

.c-input-suggest-popper {
  padding: 4px 0 !important;

  .c-input-suggest-dropdown {
    .c-input-suggest-option {
      display: flex;
      align-items: center;
      padding: 0 12px;
      height: 34px;
      cursor: pointer;
      font-size: 14px;
      color: #606266;
      transition: background-color 0.2s;

      &:hover {
        background-color: #f5f7fa;
      }

      &.is-selected {
        color: var(--el-color-primary);
        font-weight: 500;
      }

      &.is-overflow {
        cursor: not-allowed;
        color: #c0c4cc;

        &:hover {
          background-color: transparent;
        }
      }

      .c-input-suggest-checkbox {
        margin-right: 8px;
        pointer-events: none;
      }

      .c-input-suggest-label {
        flex: 1;
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
      }
    }

    .c-input-suggest-empty {
      padding: 10px 0;
      text-align: center;
      color: #909399;
      font-size: 14px;
    }
  }
}
</style>
