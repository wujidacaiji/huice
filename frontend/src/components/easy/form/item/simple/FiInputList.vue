<template>
  <ElFormItem
    :prop="name"
    :label="$t(label)"
    :nolabel="noLabel"
    :double="doubleWidth"
    class="fi-input"
  >
    <ElInput
      ref="inputRef"
      v-model="inputList"
      v-bind="$attrs"
      :clearable="clearable"
      @change="inputChange"
    >
      <template v-if="help || $slots.suffix" #suffix>
        <HelpIcon v-if="help" :help="help" />
        <slot name="suffix" />
      </template>

      <template #append>
        <el-button
          link
          :icon="Icons.easyDot"
          :disabled="disabled"
          @click.stop="handlePopup"
        />
      </template>
    </ElInput>
  </ElFormItem>
</template>

<script lang="ts" setup>
/**
 * ### 文本输入组件
 * 传入未指定属性会透传到 ElInput 组件中
 */
import { ref, watch } from 'vue';
import { ElFormItem, ElInput } from 'element-plus';
import { useShareData } from '../../../core/SharedData';
import HelpIcon from '../../../common/HelpIcon.vue';
import { $t } from '../../../core/i18n';
import { Icons } from '../../../common/Icons';
import TextareaInputPopup from '../../../common/TextareaInputPopup.vue';
import { showPopover, notifyError } from '../../../core/EasyPopup';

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
    defaultValue?: string;
    /**
     * ### 组件是否使用双倍宽度
     */
    double?: boolean;
    /**
     * ### 帮助信息
     */
    help?: string;
    /**
     * ### 是否可清除
     */
    clearable?: boolean;
    /**
     * ### 禁止按钮点击
     */
    disabled?: boolean;
    /**
     * ### 点击...弹出textarea的Placeholder
     */
    popupPlaceholder?: string;
    /**
     * ### 点击...弹出textarea的行数
     */
    popupRows?: number;
    /**
     * ### 文本切割为数组后的长度校验
     */
    maxCount?: number;

    /**
     * ### 自定义输入文本转换为数组方法
     */
    textToArray?: (data: string | undefined) => any[];
  }>(),
  {
    clearable: true,
    allowLineBreaks: false,
    popupRows: 5,
    maxCount: 500
  }
);

// eslint-disable-next-line vue/no-setup-props-destructure
const name = props.name;

// 在form中注册
useShareData('form', 'items').$(name)(true);

const model = useShareData('form', 'model');
if (model[name] === undefined) {
  model[name] = props.defaultValue ?? '';
}

watch(
  () => model[name],
  (v) => {
    input.value = textToArrayConversion(model[name]);
  }
);

// string[]转成text
function arrayToText(arr: string[] | undefined) {
  if (!arr) return undefined;

  return typeof arr === 'string' ? arr : arr.filter((e) => e).join(',');
}

//text转成string[]
function textToArray(text: string | undefined) {
  if (!text) {
    return [];
  }

  return text
    .split(/[,\r\n，\s]/)
    .map((e) => e.trim())
    .filter((e) => e);
}

const textToArrayConversion = (text: string | undefined) => {
  if (props.textToArray) {
    return props.textToArray(text);
  }
  return textToArray(text);
};
const input = ref<string[]>([]);
const inputList = ref<string>();

watch(
  input,
  (newValue) => {
    inputList.value = arrayToText(newValue);
    model[name] = inputList.value;
  },
  { immediate: true }
);

// el-input元素, 用于showPopover定位
const inputRef = ref();
// popup弹出时, button active状态
const buttonActive = ref(false);
async function handlePopup() {
  buttonActive.value = true;
  try {
    const text = await showPopover(
      TextareaInputPopup,
      {
        initValue: inputList.value,
        placeholder: props.popupPlaceholder,
        rows: props.popupRows,
        validator: (v: string | undefined) => {
          return textToArrayConversion(v).length > props.maxCount
            ? `最多不能超过${props.maxCount}条`
            : '';
        }
      },
      inputRef,
      {
        placement: 'bottom-start',
        popperStyle: { width: '330px' }
      }
    );

    input.value = textToArrayConversion(text);
  } finally {
    buttonActive.value = false;
  }
}

function inputChange(newValue: string) {
  input.value = textToArrayConversion(newValue);
  const length = input.value?.length || 0;
  if (length > props.maxCount) {
    input.value = input.value?.slice(0, props.maxCount);
    notifyError(
      `最多不能超过${props.maxCount}条，已删除${length - props.maxCount}条`
    );
  }
}

// 是否有label, 没有label 采用压缩格式显示
const noLabel = props.label ? undefined : '';

// 双倍宽度
const doubleWidth = props.double ? '' : undefined;
</script>

<style lang="scss" scoped>
@import './common.scss';
.fi-input {
  //width: auto;
  height: var(--fi-line-height);

  --el-font-size-base: var(--fi-font-size);
  --el-input-icon-color: #8f959e;

  :deep(.el-input) {
    display: flex;
    width: auto;
  }

  :deep(.el-input.is-focus) {
    box-shadow: none;
  }

  :deep(.el-input.is-disabled .el-input__inner) {
    cursor: default !important;
  }

  :deep(.el-input__wrapper) {
    width: 100%;
    box-shadow: none;
    box-sizing: border-box;
    border-radius: var(--fi-border-radius);
    border: 1px solid var(--fi-border-color);
    height: calc(var(--fi-line-height) - 2px);
    padding-top: 0;
    padding-bottom: 0;
  }

  :deep(.el-input__wrapper:hover) {
    border-color: var(--fi-border-hover-color);
  }

  :deep(.el-input__prefix) {
    max-width: var(--fi-prefix-width);
    margin-right: var(--fi-prefix-right-space);
    padding-left: 12px;
    overflow: hidden;
  }

  :deep(.el-input__inner) {
    height: calc(var(--fi-line-height) - 2px);
    line-height: calc(var(--fi-line-height) - 2px);
  }

  .el-input + .el-icon {
    margin-left: 8px;
  }

  &[nolabel] {
    // display: inline-block;

    :deep(.el-form-item__content) {
      margin-left: 0 !important;

      :deep(.el-input) {
        width: 50px;
      }
    }
  }
  :deep(.el-input) {
    @include fi_container_width;
  }
}

.fi-input[double] {
  grid-column-start: span 2;
}
</style>
