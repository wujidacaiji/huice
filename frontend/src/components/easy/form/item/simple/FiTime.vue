<template>
  <ElFormItem
    :prop="name"
    :label="$t(label)"
    class="fi-time-cont"
    :double="doubleWidth"
  >
    <ElTimePicker
      v-model="model[name]"
      v-bind="$attrs"
      :clearable="clearable"
      class="fi-time"
    />

    <HelpIcon :help="help" />
  </ElFormItem>
</template>

<script lang="ts" setup>
/**
 * ### 时间选择组件
 * 传入未指定属性会透传到 ElTimePicker 组件中
 */
import { ElFormItem, ElTimePicker } from 'element-plus';
import { useShareData } from '../../../core/SharedData';
import HelpIcon from '../../../common/HelpIcon.vue';
import { $t } from '../../../core/i18n';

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
     * ### 帮助说明
     */
    help?: string;
    /**
     * ### 是否可清除
     */
    clearable?: boolean;
    /**
     * ### 双倍宽度
     */
    double?: boolean;
  }>(),
  {
    clearable: true
  }
);

const model = useShareData('form', 'model');
// eslint-disable-next-line vue/no-setup-props-destructure
const name = props.name;
if (model[name] === undefined) {
  // eslint-disable-next-line vue/no-setup-props-destructure
  model[name] = props.defaultValue;
}

// 在form中注册
useShareData('form', 'items').$(name)(true);

// 双倍宽度
const doubleWidth = props.double ? '' : undefined;
</script>

<style lang="scss" scoped>
@import './common.scss';
.fi-time-cont {
  :deep(.fi-time) {
    box-sizing: border-box;
    //width: 100% !important;
    height: var(--fi-line-height) !important;
    line-height: calc(var(--fi-line-height) - 2px);
    box-shadow: none !important;
    border-radius: var(--fi-border-radius);
    border: 1px solid var(--fi-border-color);
    justify-self: stretch;

    --el-font-size-base: var(--fi-font-size);

    &:hover,
    &[aria-expanded='true'] {
      border-color: var(--fi-border-hover-color);
    }

    .el-input__prefix {
      margin-left: 8px;

      --el-input-icon-color: #8f959e;
    }
  }
  :deep(.el-date-editor--time) {
    @include fi_container_width;
  }
}

.fi-time-cont[double] {
  grid-column-start: span 2;
}
</style>
