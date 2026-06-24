<template>
  <span v-if="visible" class="sf-input-cont sf" :double="doubleWidth">
    <ElInput
      v-model="input"
      class="sf-input"
      :type="type"
      :placeholder="t(label)"
      :clearable="clearable"
      :disabled="disabled"
      @keyup.enter="submit"
      :maxlength="maxlength"
      :minlength="minlength"
      :show-word-limit="showWordLimit"
    >
      <template v-if="help || $slots.suffix" #suffix>
        <HelpIcon v-if="help" :help="help" />
        <slot name="suffix" />
      </template>
    </ElInput>
  </span>
</template>

<script lang="ts">
/**
 * ### 文本输入框组件
 */
import { defineComponent } from 'vue';
import { ElInput } from 'element-plus';
import { trim } from 'lodash-es';
import { buildSearchFieldProps, setupSearchField } from '../SearchField';
import { $t } from '../../../core/i18n';

const ValueCtor = String;

const props = buildSearchFieldProps(ValueCtor, {
  /**
   * ### 输入值是否可清除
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
   * ### 同原生 maxlength 属性
   */
  maxlength: { type: Number },
  /**
   * ### 同原生 minlength 属性
   */
  minlength: { type: Number },
  /**
   * ### 是否显示统计字数
   * 只在 type 为 'text' 或 'textarea' 的时候生效
   */
  showWordLimit: { type: Boolean }
} as const);

export default defineComponent({
  extends: ElInput,
  inheritAttrs: true,
  props,
  setup(props, ctx) {
    return setupSearchField(
      ValueCtor,
      props,
      ctx,
      () => {
        const doubleWidth = props.double ? '' : undefined;
        const { minlength, maxlength, showWordLimit } = props;

        return { doubleWidth, t: $t, minlength, maxlength, showWordLimit };
      },
      {
        translate(v: string | undefined) {
          return v && trim(v);
        }
      }
    );
  }
});
</script>

<style lang="scss" scoped>
.sf-input {
  //width: auto;
  height: var(--sf-line-height);

  --el-font-size-base: var(--sf-font-size);
  --el-input-icon-color: #8f959e;

  :deep(.el-input__wrapper) {
    box-shadow: none;
    border-radius: var(--el-border-radius-small);
    border: 1px solid var(--sf-border-color);
    height: calc(var(--sf-line-height) - 2px);
    padding: 0 2px;
  }

  :deep(.el-input__wrapper:hover, .el-input__wrapper:focus) {
    border-color: var(--sf-border-hover-color);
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

  :deep(.el-input__suffix-inner) {
    flex-direction: row-reverse;
  }

  //fix erp2
  :deep(.el-input__suffix) {
    align-items: center;
    margin: 0 8px 0 -10px;
  }
}

.sf-input-cont[double] {
  grid-column-start: span 2;
}
</style>
