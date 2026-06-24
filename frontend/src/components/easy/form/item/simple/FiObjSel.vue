<!-- 对象选择(如：选择单号) -->
<template>
  <ElFormItem
    :prop="name"
    :label="$t(label)"
    :nolabel="noLabel"
    :double="doubleWidth"
    class="fi-obj-sel"
  >
    <ElInput
      v-model="model[textKey]"
      v-bind="$attrs"
      class="clean-number-input"
      :disabled="true"
    >
      <template #suffix>
        <ElButton
          type="primary"
          link
          :disabled="btnDisabled"
          @click="selectObject"
        >
          {{ $t(buttonText || '选择') }}
        </ElButton>
      </template>
    </ElInput>
    <HelpIcon :help="help" />
  </ElFormItem>
</template>

<script lang="ts" setup>
/**
 * ### 对象选择
 * 传入未指定属性会透传到 ElInput 组件中
 */
import { ElFormItem, ElInput, ElButton } from 'element-plus';
import { useShareData } from '../../../core/SharedData';
import HelpIcon from '../../../common/HelpIcon.vue';
import { isArray } from 'lodash-es';
import { $t } from '../../../core/i18n';

const props = defineProps<{
  /**
   * ### post参数名
   * <warning> 当该项不是数组时 按钮句柄返回也不应是数组 此时对应得值为句柄返回值
   * <warning> 当该项为数组时按钮句柄也应返回数组 第一个string是value key, 第二个是显示的文本key
   */
  name: string | [string, string];
  /**
   * ### 表单项名
   */
  label: string;
  /**
   * ### 按钮文字
   */
  buttonText?: string;
  /**
   * 是否禁用按钮
   */
  btnDisabled?: boolean;
  /**
   * ### 按钮句柄函数
   */
  callback: () => Promise<string> | Promise<any[]>;
  /**
   * ### 双倍宽度
   */
  double?: boolean;
  /**
   * ### 帮助说明
   */
  help?: string;
}>();

// eslint-disable-next-line vue/no-setup-props-destructure
const name = props.name;

const model = useShareData('form', 'model');

//
const isPair = isArray(props.name);
const valueKey = isPair ? props.name[0] : props.name;
const textKey = isPair ? props.name[1] : props.name;

// 在form中注册
useShareData('form', 'items').$(valueKey)(true);

// 点击选择对象
async function selectObject() {
  const res = await props.callback();
  if (isPair) {
    if (!isArray(res)) {
      console.error('FiObjSel callback invalid reponse: ', res);
      return;
    }

    model[valueKey] = res[0];
    model[textKey] = res[1];
    return;
  }

  if (isArray(res)) {
    console.error('FiObjSel callback invalid reponse: ', res);
    return;
  }

  model[textKey] = res;
}

// 是否有label, 没有label 采用压缩格式显示
const noLabel = props.label ? undefined : '';

// 双倍宽度
const doubleWidth = props.double ? '' : undefined;
</script>

<style lang="scss" scoped>
@import './common.scss';
.fi-obj-sel {
  //width: auto;
  height: var(--fi-line-height);

  --el-font-size-base: var(--fi-font-size);
  --el-input-icon-color: #8f959e;

  :deep(.el-form-item__content) {
    flex-wrap: nowrap !important;
    column-gap: 4px;
  }

  :deep(.el-input) {
    display: inline-block;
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
    border-radius: var(--fi-border-radius);
    border: 1px solid var(--fi-border-color);
    height: calc(var(--fi-line-height) - 2px);
    padding-top: 0;
    padding-bottom: 0;
    box-sizing: border-box;
  }

  :deep(.el-input__wrapper:hover, .el-input__wrapper:focus) {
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
    display: inline-block;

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

.fi-obj-sel[double] {
  grid-column-start: span 2;
}
</style>
