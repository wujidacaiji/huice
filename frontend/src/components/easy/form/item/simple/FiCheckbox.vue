<template>
  <span>
    <ElCheckbox
      v-model="model[name]"
      v-bind="$attrs"
      :label="$t(label)"
      :true-label="trueLabel"
      :false-label="falseValue"
      class="fi-checkbox"
    />

    <HelpIcon :help="help" />
  </span>
</template>

<script lang="ts" setup>
/**
 * ### 多选框组件
 * 传入未指定属性会透传到 ElCheckbox 组件中
 */
import { ElCheckbox } from 'element-plus';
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
     * ### 表单项中文名称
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
    defaultValue: false
  }
);

// eslint-disable-next-line vue/no-setup-props-destructure
const name = props.name;
const formName = useShareData('form', 'name');

// 在form中注册
useShareData('form', 'items').$(name)({
  persist: () => {
    console.info('save', props.persist, model[name]);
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

const trueLabel = props.numberFormat ? 1 : undefined;
const falseValue = props.numberFormat ? 0 : undefined;
</script>
