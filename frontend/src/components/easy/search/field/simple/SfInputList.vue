<!--input为逗号分隔的串,值为array-->
<template>
  <span v-if="visible" class="sf-input-cont sf" :double="doubleWidth">
    <ElInput
      ref="inputRef"
      v-model="inputList"
      class="sf-input"
      :type="type"
      :placeholder="t(label)"
      :clearable="clearable"
      :disabled="disabled"
      :class="buttonActive ? 'btn-active' : undefined"
      @change="inputChange"
      @keyup.enter="submit"
    >
      <template #suffix>
        <help-icon v-if="help" :help="help" />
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
  </span>
</template>

<script lang="ts">
/**
 * ### 批量输入文本组件
 * 输入文本会以 英文逗号/中文逗号/空格/换行符 为标记切割为一数组提交到后端
 */
import { ref, watch, defineComponent, nextTick } from 'vue';
import { ElInput, ElButton } from 'element-plus';
import { trim } from 'lodash-es';
import { buildSearchFieldProps, setupSearchField } from '../SearchField';
import { Icons } from '../../../common/Icons';
import TextareaInputPopup from '../../../common/TextareaInputPopup.vue';
import { notifyError, showPopover } from '../../../core/EasyPopup';
import { $t } from '../../../core/i18n';

const ValueCtor = Array as () => string[];

//text转成string[]
function textToArray(text: string | undefined) {
  if (!text) {
    return text ? [text] : [];
  }

  return text
    .split(/[,\r\n，\s]/)
    .map((e) => trim(e))
    .filter((e) => e);
}

// string[]转成text
function arrayToText(arr: string[] | undefined) {
  if (!arr) return undefined;

  return typeof arr === 'string' ? arr : arr.filter((e) => e).join(',');
}

const props = buildSearchFieldProps(ValueCtor, {
  /**
   * ### 点击...弹出textarea的Placeholder
   */
  popupPlaceholder: { type: String },
  /**
   * ### 点击...弹出textarea的行数
   */
  popupRows: { type: Number, default: 5 },
  /**
   * ### 文本切割为数组后的长度校验
   */
  maxCount: { type: Number, default: 500 },
  /**
   * ### 文本是否可清除
   */
  clearable: { type: Boolean, default: true },
  /**
   * ### 组件是否占两格
   */
  double: { type: Boolean },
  /**
   * ### 帮助信息
   */
  help: { type: String },
  /**
   * ### 自定义输入文本转换为数组方法
   */
  textToArray: { type: Function, require: false }
} as const);

export default defineComponent({
  extends: ElInput,
  inheritAttrs: true,
  props,
  setup(props, ctx) {
    return setupSearchField(ValueCtor, props, ctx, (params) => {
      const doubleWidth = props.double ? '' : undefined;

      const input = params.input;
      const inputList = ref<string>();

      const textToArrayConversion = (text: string | undefined) => {
        if (props.textToArray) {
          return props.textToArray(text);
        }
        return textToArray(text);
      };

      watch(
        input,
        (newValue) => {
          inputList.value = arrayToText(newValue);
        },
        { immediate: true }
      );

      function inputChange(newValue: string) {
        input.value = textToArrayConversion(newValue);
        const length = input.value?.length || 0;
        if (length > props.maxCount) {
          input.value = input.value?.slice(0, props.maxCount);
          notifyError(
            `最多不能超过${props.maxCount}条，已删除${
              length - props.maxCount
            }条`
          );
        }
      }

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

      return {
        doubleWidth,
        inputList,
        inputChange,
        inputRef,
        buttonActive,
        handlePopup,
        Icons,
        t: $t
      };
    });
  }
});
</script>

<style lang="scss" scoped>
.sf-input {
  //width: auto;
  height: var(--sf-line-height);

  --el-font-size-base: var(--sf-font-size);
  --el-input-icon-color: #8f959e;

  border-radius: var(--el-border-radius-small);
  border: 1px solid var(--sf-border-color);

  &:hover,
  &:focus {
    border-color: var(--sf-border-hover-color);
  }

  :deep(.el-input__wrapper) {
    box-shadow: none;
    border: none;

    height: calc(var(--sf-line-height) - 2px);
    padding: 0 2px;
  }

  :deep(.el-input__prefix) {
    max-width: var(--sf-prefix-width);
    margin-right: var(--sf-prefix-right-space);
    overflow: hidden;
  }

  :deep(.el-input__inner) {
    height: calc(var(--sf-line-height) - 2px);
    line-height: calc(var(--sf-line-height) - 2px);
    padding: 0 8px;
  }

  :deep(.el-input-group__append) {
    background: var(--easy-area-bg-color, #f8f8f9);
    box-shadow: none;
    border-left: 1px solid var(--sf-border-color);
    padding: 0 15.6px;
    .el-button {
      width: 32px;
    }
  }

  &.btn-active {
    :deep(.el-input-group__append) {
      background: var(--easy-default-color, #f4f8fe);
    }
  }
}

.sf-input-cont[double] {
  grid-column-start: span 2;
}
</style>
