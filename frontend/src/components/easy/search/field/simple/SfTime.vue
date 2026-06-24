<template>
  <span v-if="visible" class="sf-time-cont sf">
    <ElTimePicker v-model="input" :placeholder="t(label)" class="sf-time" />
  </span>
</template>

<script lang="ts">
/**
 * ### 时间选择组件
 * 提交格式为 HH:mm:ss
 */
import { defineComponent } from 'vue';
import { ElTimePicker } from 'element-plus';
import dayjs from 'dayjs';
import { $t } from '../../../core/i18n';

import { buildSearchFieldProps, setupSearchField } from '../SearchField';

const ValueCtor = String;

const props = buildSearchFieldProps(ValueCtor, {} as const);

export default defineComponent({
  extends: ElTimePicker,
  props,
  setup(props, ctx) {
    return setupSearchField(
      ValueCtor,
      props,
      ctx,
      () => {
        return { t: $t };
      },
      {
        sendDefault: true,
        defaultTranslate: (time: string | undefined) => {
          if (time === '') {
            return undefined;
          } else if (time === 'now') {
            return dayjs().format('HH:mm:ss');
          }

          return dayjs(time).format('HH:mm:ss');
        }
      }
    );
  }
});
</script>

<style lang="scss" scoped>
.sf-time-cont {
  :deep(.sf-time) {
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
