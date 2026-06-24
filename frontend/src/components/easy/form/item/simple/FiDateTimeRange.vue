<template>
  <ElFormItem
    :prop="name"
    :label="$t(label)"
    :double="doubleWidth"
    class="fi-date-range-cont"
  >
    <ElDatePicker
      v-model="value"
      v-bind="$attrs"
      :type="time ? 'datetimerange' : 'daterange'"
      :format="time ? 'YYYY-MM-DD HH:mm:ss' : 'YYYY-MM-DD'"
      :value-format="time ? 'YYYY-MM-DD HH:mm:ss' : 'YYYY-MM-DD'"
      unlink-panels
      :default-time="defaultTime"
      :clearable="clearable"
    />

    <HelpIcon :help="help" />
  </ElFormItem>
</template>

<script lang="ts" setup>
/**
 * ### 日期范围选择组件
 * 提交字符串格式为 /^YYYY-MM-DD(?: HH:mm:ss)?$/
 * 传入未指定属性会透传到 ElDatePicker 组件中
 */
import { computed } from 'vue';
import { ElFormItem, ElDatePicker } from 'element-plus';
import dayjs from 'dayjs';
import { replace, split } from 'lodash-es';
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
    defaultValue?: [string, string];
    /**
     * ### 是否显示时间选择器 */
    time?: boolean;
    /**
     * ### 组件是否双倍宽度
     */
    double?: boolean;
    /**
     * ### 帮助信息
     */
    help?: string;
    /**
     * ### 是否可清除
     */
    clearable?: boolean;
  }>(),
  {
    time: true, // 默认带时间
    clearable: true
  }
);
const defaultTime: [Date, Date] = [
  new Date(2000, 1, 1, 0, 0, 0),
  new Date(2000, 2, 1, 23, 59, 59)
];
const model = useShareData('form', 'model');

const name = props.name;
if (model[name] === undefined) {
  const defaultValue = props.defaultValue?.map((str) => {
    if (str == 'now') {
      return dayjs().format(props.time ? 'YYYY-MM-DD HH:mm:ss' : 'YYYY-MM-DD');
    }
    return str;
  });
  model[name] = defaultValue;
}

// 在form中注册
useShareData('form', 'items').$(name)(true);

const value = computed({
  get: () => {
    const modelList = model[name];
    if (!modelList) {
      return modelList;
    }
    return modelList.map((v: any) => {
      if (!v) {
        return v;
      }
      const s = v.toString();
      if (s.includes('T')) {
        if (props.time) {
          return replace(s, 'T', ' ');
        }
        return split(s, 'T')[0];
      }
      return v;
    });
  },
  set: (v: any) => {
    model[name] = v;
  }
});

// 双倍宽度
const doubleWidth = props.double ? '' : undefined;
</script>

<style lang="scss" scoped>
@import './common.scss';
.fi-date-range-cont {
  width: auto;

  :deep(.el-input) {
    height: var(--fi-line-height) !important;
    line-height: calc(var(--fi-line-height) - 2px);

    .el-input__wrapper {
      height: var(--fi-line-height) !important;
      box-sizing: border-box;
      border: 1px solid var(--fi-border-color) !important;
      border-radius: var(--fi-border-radius);
      box-shadow: none;

      .el-input__inner {
        padding-left: 4px;
      }
    }

    .el-input__wrapper:hover {
      border-color: var(--fi-border-hover-color) !important;
    }

    &[aria-expanded='true'] .el-input__wrapper {
      border-color: var(--fi-border-hover-color) !important;
    }
  }

  .el-input + .el-icon {
    margin-left: 8px;
  }
  :deep(.el-date-editor--datetime) {
    @include fi_container_width;
    .el-input__wrapper {
      width: 100%;
    }
  }
}

.fi-date-range-cont[double] {
  grid-column-start: span 2;
}
</style>
