<template>
  <span v-if="visible" class="sf-date-cont sf">
    <ElDatePicker
      v-model="input"
      :type="`${type || (time ? 'datetime' : 'date')}`"
      :placeholder="t(label)"
      :format="`${time ? 'YYYY-MM-DD HH:mm:ss' : 'YYYY-MM-DD'}`"
      :value-format="`${time ? 'YYYY-MM-DD HH:mm:ss' : 'YYYY-MM-DD'}`"
      class="sf-date"
      :clearable="clearable"
      :disabled-date="disabledDate"
    />
  </span>
</template>

<script lang="ts">
/**
 * ### 日期选择组件
 * 提交字符串格式为 /^YYYY-MM-DD(?: HH:mm:ss)?$/
 */
import { defineComponent, PropType } from 'vue';
import { ElDatePicker } from 'element-plus';
import dayjs from 'dayjs';
import { buildSearchFieldProps, setupSearchField } from '../SearchField';
import { $t } from '../../../core/i18n';

const ValueCtor = String;

const props = buildSearchFieldProps(ValueCtor, {
  /**
   * ### 选择器类型
   */
  type: {type: String, default: ''},
  /**
   * ### 是否包含时间选择器
   */
  time: { type: Boolean, default: false },
  /**
   * ### 输入值是否可清除
   */
  clearable: { type: Boolean, default: true },
    /**
   * ### 一个用来判断该日期是否被禁用的函数，接受一个 Date 对象作为参数。 应该返回一个 Boolean 值。
   */
  disabledDate: {
    type: Function as PropType<(data: Date) => boolean>
  },
} as const);

export default defineComponent({
  extends: ElDatePicker,
  props,
  setup(props, ctx) {
    return setupSearchField(
      ValueCtor,
      props,
      ctx,
      () => {
        return { t: $t,type: props.type };
      },
      {
        sendDefault: true,
        defaultTranslate: (date: string | undefined) => {
          const format = props.time ? 'YYYY-MM-DD HH:mm:ss' : 'YYYY-MM-DD';
          if (!date) {
            return undefined;
          } else if (date === 'now') {
            return dayjs().format(format);
          }

          return dayjs(date).format(format);
        }
      }
    );
  }
});
</script>

<style lang="scss" scoped>
.sf-date-cont {
  :deep(.sf-date) {
    box-sizing: border-box;
    width: 100% !important;
    height: var(--sf-line-height) !important;
    line-height: calc(var(--sf-line-height) - 2px);
    box-shadow: none !important;
    border-radius: var(--sf-border-radius);
    border: 1px solid var(--sf-border-color);
    justify-self: stretch;

    --el-font-size-base: var(--sf-font-size);

    &:hover,
    &[aria-expanded='true'] {
      border-color: var(--sf-border-hover-color);
    }

    .el-input__prefix {
      margin-left: 8px;

      --el-input-icon-color: #8f959e;
    }
  }
}
</style>
