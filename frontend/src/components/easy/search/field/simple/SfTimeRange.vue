<template>
  <span v-if="visible" class="sf-timerange-cont sf" :double="doubleWidth">
    <ElTimePicker
      v-model="modelInput"
      is-range
      range-separator="-"
      :start-placeholder="t(`${label}开始${unit}`)"
      :end-placeholder="t(`结束${unit}`)"
      :picker-options="{ getRangeAvailableTime }"
      class="sf-timerange"
    />
  </span>
</template>

<script lang="ts">
/**
 * ### 时间范围选择组件
 */
import { defineComponent, Ref } from 'vue';
import { ElTimePicker } from 'element-plus';
import {
  buildArraySearchFieldProps,
  setupArraySearchField
} from '../SearchField';
import dayjs from 'dayjs';
import { $t } from '../../../core/i18n';

const ValueCtor = String;

const props = buildArraySearchFieldProps(ValueCtor, {
  double: { type: Boolean }
} as const);

export default defineComponent({
  extends: ElTimePicker,
  props,
  setup(props, ctx) {
    return setupArraySearchField(
      ValueCtor,
      props,
      ctx,
      ({ input }) => {
        // 根据label属性, 生成开始、结束的placeholder文字
        let label = props.label as string;
        let unit = '';
        if (label.endsWith('时间')) {
          label = label.substring(0, label.length - 2);
          unit = '时间';
        }

        function getRangeAvailableTime(dayOrDays: any) {
          return dayOrDays;
        }

        // 双倍宽度
        const doubleWidth = props.double ? '' : undefined;

        return {
          label,
          unit,
          doubleWidth,
          getRangeAvailableTime,
          modelInput: input as Ref<any>,
          t: $t
        };
      },
      {
        sendDefault: true,
        defaultTranslate: (times: string[] | undefined) => {
          if (!times) {
            return undefined;
          }

          let convertTimes = [];
          for (let d of times) {
            if (d === 'now') {
              convertTimes.push(dayjs().format('HH:mm:ss'));
            } else {
              convertTimes.push(dayjs(d).format('HH:mm:ss'));
            }
          }

          return convertTimes;
        }
      }
    );
  }
});
</script>

<style lang="scss" scoped>
.sf-timerange-cont {
  :deep(.sf-timerange) {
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

.sf-timerange-cont[double] {
  grid-column-start: span 2;
}
</style>
