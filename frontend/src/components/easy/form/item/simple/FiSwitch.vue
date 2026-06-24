<template>
  <ElFormItem :prop="name" :label="$t(label)" size="large">
    <ElSwitch
      v-bind="$attrs"
      id=""
      v-model="model[name]"
      :active-value="activeValue"
      :inactive-value="inactiveValue"
      class="fi-switch"
    />

    <HelpIcon :help="help" />
  </ElFormItem>
</template>

<script lang="ts" setup>
/**
 * ### 开关组件
 * 传入未指定属性会透传到 ElSwitch 组件中
 */
import { ElFormItem, ElSwitch } from 'element-plus';
import { useShareData } from '../../../core/SharedData';
import { getLayout, saveLayout } from '../../../core/LayoutPersistent';
import HelpIcon from '../../../common/HelpIcon.vue';
import { isBoolean, isNumber } from 'lodash-es';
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
    defaultValue?: boolean | number;
    /**
     * ### 是否设置选中时的值为数字类型
     * 选中为1 非选中为0
     */
    numberFormat?: boolean;
    /**
     * ### 是否保存上一次的记录
     */
    persist?: boolean;
    /**
     * ### 帮助信息
     */
    help?: string;
  }>(),
  {
    defaultValue: false,
    help: undefined
  }
);

// eslint-disable-next-line vue/no-setup-props-destructure
const name = props.name;
const formName = useShareData('form', 'name');

// 在form中注册
useShareData('form', 'items').$(name)({
  persist: () => {
    if (props.persist) {
      saveLayout('form', ['fi', formName, name], model[name]);
    }
  }
});

const model = useShareData('form', 'model');
if (model[name] === undefined) {
  const persistValue = props.persist
    ? getLayout(
        'form',
        ['fi', formName, name],
        undefined,
        (v: any) => isBoolean(v) || isNumber(v)
      )
    : undefined;

  if (persistValue !== undefined) {
    model[name] = persistValue;
  } else if (props.defaultValue !== undefined) {
    // eslint-disable-next-line vue/no-setup-props-destructure
    model[name] = props.defaultValue;
  }
}
const activeValue = props.numberFormat ? 1 : true;
const inactiveValue = props.numberFormat ? 0 : false;
</script>

<style lang="scss" scoped>
.fi-switch {
  flex-grow: 0 !important;

  &.is-checked :deep(.el-switch__core .el-switch__action) {
    left: calc(100% - 21px) !important;
    margin-left: 0px !important;
  }
}

.fi-switch + :deep(.easy-icon) {
  margin-left: 4px;
}
</style>
