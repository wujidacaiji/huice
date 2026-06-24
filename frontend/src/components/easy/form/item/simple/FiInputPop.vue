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
      :disabled="props.disabledInput"
      @change="(immediately ? noop : inputChange)($event)"
      @input="(immediately ? inputChange : noop)($event)"
      :placeholder="`最多${props.maxTextLength}个字符`"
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
const emit = defineEmits<{
  (e: 'popup-change', value: string): void;
}>();
/**
 * ### 文本输入组件
 */
import { ref, watch } from 'vue';
import { ElFormItem, ElInput } from 'element-plus';
import { useShareData } from '../../../core/SharedData';
import HelpIcon from '../../../common/HelpIcon.vue';
import { $t } from '../../../core/i18n';
import { Icons } from '../../../common/Icons';
import TextareaInputPopup from '../../../common/TextareaInputPopup.vue';
import { showPopover, showDialog } from '../../../core/EasyPopup';
import { PlainObject } from '../../../core/types';

const props = withDefaults(
  defineProps<{
    name: string;
    label: string;
    defaultValue?: string;
    double?: boolean;
    help?: string;
    clearable?: boolean;
    disabled?: boolean;
    disabledInput?: boolean; // 用于控制输入框的禁用状态
    popupPlaceholder?: string;
    popupRows?: number;
    maxTextLength?: number;
    immediately?: boolean;
    popType?: 'dialog' | 'popover';
    popComponent?: any;
    popProps?: PlainObject;
    popComponentProps?: PlainObject;
  }>(),
  {
    clearable: true,
    popupRows: 5,
    maxTextLength: 500, // 默认最大长度500
    disabledInput: false, // 默认不禁用输入框
    popType: 'popover',
    popComponent: TextareaInputPopup
  }
);

const name = props.name;
const noop = () => {};
/**
 * 文本截取工具函数：超长自动截断
 */
function handleTextTruncate(text: string) {
  if (!text) return '';
  if (text.length > props.maxTextLength) {
    const truncated = text.slice(0, props.maxTextLength);
    return truncated;
  }
  return text;
}

// 在form中注册
useShareData('form', 'items').$(name)(true);
const model = useShareData('form', 'model');

// 初始化表单模型值（若未定义则用默认值，且触发截取）
if (model[name] === undefined) {
  model[name] = handleTextTruncate(props.defaultValue ?? '');
}

// 输入框绑定值（初始值需经过截取处理）
const inputList = ref<string>(handleTextTruncate(model[name] || ''));
const inputRef = ref<InstanceType<typeof ElInput> | null>(null);

// 监听表单模型变化：外部修改时同步截取
watch(
  () => model[name],
  (newVal) => {
    const truncatedVal = handleTextTruncate(newVal || '');
    inputList.value = truncatedVal;
    model[name] = truncatedVal;
  },
  { immediate: true }
);

function inputChange(newValue: string) {
  const truncatedVal = handleTextTruncate(newValue);
  if (newValue !== truncatedVal) {
    inputList.value = truncatedVal;
    model[name] = truncatedVal;
  }
}

async function handlePopup() {
  console.log('handlePopup:',props);
  try {
    let text = '';
    if (props.popType == 'popover') {
      const defaultCompProps = {
        initValue: inputList.value,
        placeholder: props.popupPlaceholder,
        rows: props.popupRows,
        showWordLimit: true,
        maxlength: props.maxTextLength,
        validator: (v: string | undefined) => {
          const inputStr = v || '';
          return inputStr.length > props.maxTextLength
            ? `最多不能超过${props.maxTextLength}个字符`
            : '';
        }
      };

      const defaultPopProps = {
        placement: 'bottom-start',
        popperStyle: { width: '330px' }
      };

      const result = await showPopover(
        props.popComponent,
        props.popComponentProps || defaultCompProps,
        inputRef,
        props.popProps || (defaultPopProps as any)
      );

      text = result as string;
    } else if (props.popType == 'dialog') {
      console.log("22222222222222", props)
      const result = await showDialog(
        props.popComponent,
         {},
        // props.popProps
      );

      text = result as string;
    }

    // 弹窗确认后同步截取后的值
    const finalVal = handleTextTruncate(text || '');
    inputList.value = finalVal;
    model[name] = finalVal;
    emit('popup-change', finalVal);
  } finally {
  }
}

const noLabel = props.label ? undefined : '';
const doubleWidth = props.double ? '' : undefined;
</script>

<style lang="scss" scoped>
@import './common.scss';
.fi-input {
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
