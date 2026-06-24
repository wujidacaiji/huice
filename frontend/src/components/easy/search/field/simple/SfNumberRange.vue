<template>
  <div v-if="visible" class="sf-num-range sf" :double="doubleWidth">
    <span class="label">{{ $t(label) }}</span>
    <ElInput
      v-model="start"
      type="number"
      @change="startChange"
      @keyup.enter="submit"
    />
    <span class="mlr">{{ $t('至') }}</span>
    <ElInput
      v-model="end"
      type="number"
      @change="endChange"
      @keyup.enter="submit"
    />

    <ElIcon
      v-if="clearVisible == 'visible' || !help"
      class="clear-icon"
      @click="clearInput"
    >
      <CircleClose />
    </ElIcon>
    <HelpIcon v-else :help="help" />
  </div>
</template>

<script setup lang="ts">
/**
 * ### 数字范围组件
 * 默认情况下最大值为1亿 最小值为负1亿
 */
import { ref, computed } from 'vue';
import { ElInput, ElIcon } from 'element-plus';
import { CircleClose } from '@element-plus/icons-vue';
import { PlainObject } from '../../../core/types';
import { useShareData } from '../../../core/SharedData';
import { formatDecimal } from '../../../core/Common';
import HelpIcon from '../../../common/HelpIcon.vue';
import {
  MAX_INPUT_NUMBER,
  MIN_INPUT_NUMBER
} from '../../../core/InputNumberUtil';
import { $t } from '../../../core/i18n';

const props = withDefaults(
  defineProps<{
    /**
     * ### 字段key
     * 其中第一项前边输入值 第二项为后边输入值
     * <warning> 不会校验前边输入值是否一定小于后边输入值 有这种需求需自己在查询请求时实现
     */
    name: [string, string];
    /**
     * ### 中文名称
     */
    label: string;
    /**
     * ### 小数位数, 默认为0(即只可输入整数)
     */
    decimal?: number;
    /**
     * ### 组件是否占两格
     */
    double?: boolean;
    /**
     * ### 点击清除是否重置值
     */
    unreset?: boolean;
    /**
     * ### 是否默认不展示
     */
    defaultHide?: boolean;
    /**
     * ### 帮助信息
     */
    help?: string;
    /**
     * ### 最小值
     */
    min?: number;
    /**
     * ### 最大值
     */
    max?: number;
    /**
     * ### 自定义格式化数字函数
     */
    formater?: (num: string) => string;
  }>(),
  {
    max: MAX_INPUT_NUMBER,
    min: MIN_INPUT_NUMBER
  }
);

const doubleWidth = props.double ? '' : undefined;

const formater = function (v: string) {
  if (props.formater) {
    return props.formater(v).trim();
  }
  return v;
};
const submit = useShareData('search', 'submit');

function convert(v: any) {
  if (v === undefined || v === '') return undefined;

  if (typeof props.min == 'number' && Number(v) < props.min) {
    v = props.min;
  }
  if (typeof props.max == 'number' && Number(v) > props.max) {
    v = props.max;
  }
  const result = formatDecimal(v, props.decimal || 0);
  return formater(result);
}

const start = ref();
const end = ref();

// eslint-disable-next-line vue/no-setup-props-destructure
const firstName = props.name[0];
// eslint-disable-next-line vue/no-setup-props-destructure
const secondName = props.name[1];

const startParam = useShareData('search', 'params').$(firstName);
const endParam = useShareData('search', 'params').$(secondName);

function startChange(newValue: any) {
  const formatted = convert(newValue);
  startParam(formatted);
  start.value = formatted;
}

function endChange(newValue: any) {
  const formatted = convert(newValue);
  endParam(convert(newValue));

  end.value = formatted;
}

const layout = useShareData('search', 'layout');
// 是否隐藏
const visible = ref<boolean>();

// 只注册一个
// 注册字段名
layout.fieldInterfaceMap.$(firstName)({
  label: props.label,
  hideNotify: (hidden: boolean) => {
    if (hidden) {
      clearInput();
      visible.value = false;
    } else {
      visible.value = true;
    }
  },
  set: (s: number, ps: PlainObject) => {
    if (!props.unreset && visible.value) {
      startChange(s);
      endChange(ps[secondName]);
    }
  },
  reset: () => {
    if (!props.unreset && visible.value) {
      clearInput();
    }
  },
  name: props.name,
  defaultHide: props.defaultHide
});

function clearInput() {
  startChange(undefined);
  endChange(undefined);
}

const clearVisible = computed(() =>
  start.value || end.value ? 'visible' : 'hidden'
);

clearInput();
</script>

<style lang="scss" scoped>
.sf-num-range {
  display: flex;
  width: 100%;
  height: var(--sf-line-height);
  background: #fff;
  padding: 1px 6px;
  box-sizing: border-box;
  align-items: center;
  //@include normalBorder;
  border: 1px solid var(--sf-border-color);
  border-radius: var(--el-border-radius-small);

  :deep(.el-input__wrapper) {
    box-shadow: none !important;
    line-height: calc(var(--sf-line-height) - 8px);
    padding: 0 !important;

    input {
      text-align: center;
      padding: 0px;
    }
  }

  .el-input {
    flex: 1;
    border: 1px solid transparent;
    border-radius: var(--el-border-radius-small);
    height: calc(var(--sf-line-height) - 4px);
  }

  .el-input.is-focus {
    box-shadow: none;
  }

  .label {
    cursor: default;
    //@include normalFont;
    color: #cacaca;
    margin-left: var(--sf-prefix-left-space);
    margin-right: var(--sf-prefix-right-space);
  }

  .mlr {
    color: var(--el-input-icon-color, var(--el-text-color-placeholder));
  }

  .clear-icon {
    visibility: v-bind(clearVisible);
  }

  :deep(.el-icon) {
    color: var(--el-text-color-secondary);
    margin-left: 2px;
    cursor: pointer;
  }

  :deep(.el-input__inner) {
    padding-left: 0px !important;
    padding-right: 0px !important;
  }
}

.sf-num-range:hover {
  :deep(.el-input) {
    border-color: var(--sf-border-hover-color);
  }
}

.sf-num-range:not(:hover) {
  .clear-icon {
    visibility: hidden;
  }
}

.sf-num-range[double] {
  grid-column-start: span 2;
}
</style>
