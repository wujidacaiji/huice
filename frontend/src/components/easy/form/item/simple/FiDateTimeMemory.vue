<template>
  <ElFormItem
    :prop="name"
    :label="$t(label)"
    :double="doubleWidth"
    class="fi-date-cont"
  >
    <div class="date-time-container">
      <ElDatePicker
        v-model="dateValue"
        type="date"
        format="YYYY-MM-DD"
        value-format="YYYY-MM-DD"
        unlink-panels
        :placeholder="$t('请选择日期')"
      />
      <ElTimePicker
        v-if="time"
        v-model="timeValue"
        type="time"
        format="HH:mm"
        value-format="HH:mm"
        :clearable="clearable"
        :placeholder="$t('请选择时间')"
      />
    </div>
    <HelpIcon :help="help" />
  </ElFormItem>
</template>

<script lang="ts" setup>
/**
 * ### 日期时间选择组件（拆分版）
 * 提交字符串格式为 /^YYYY-MM-DD(?: HH:mm:ss)?$/
 * 日期组件默认选择当天，不记忆上次选择
 * 时间组件记住上次选择，默认使用上次选择的时间
 * 传入未指定属性会透传到 ElDatePicker 组件中
 */
import { ref, watch } from 'vue';
import { ElFormItem, ElDatePicker, ElTimePicker } from 'element-plus';
import dayjs from 'dayjs';
import { split } from 'lodash-es';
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
    time?: boolean;
    /**
     * ### 外部传入的日期时间值（格式：YYYY-MM-DD HH:mm:ss）
     * 不传入则使用默认值：当天日期 + 00:00:00
     */
    defaultValue?: string;
  }>(),
  {
    clearable: true,
    time: false,
    defaultValue: undefined
  }
);

const model = useShareData('form', 'model');
const name = props.name;

// 在form中注册
useShareData('form', 'items').$(name)(true);

// 解析日期时间
const parseDateTime = (value?: string) => {
  if (!value) {
    const today = dayjs().format('YYYY-MM-DD');
    return {
      date: today,
      time: '00:00'
    };
  }

  const [datePart, timePart] = split(value, ' ');
  const time = timePart ? timePart.substring(0, 5) : '00:00'; // 取 HH:mm 部分

  return {
    date: datePart || dayjs().format('YYYY-MM-DD'),
    time
  };
};

// 初始化值
const { date, time: defaultTime } = parseDateTime(props.defaultValue);

const dateValue = ref<string>(date);
const timeValue = ref<string>(defaultTime);

// 初始化表单值
model[name] = props.time
  ? `${date} ${defaultTime}:00`
  : date;

// 监听变化更新表单值
watch([dateValue, timeValue], ([newDate, newTime]) => {
  if (newDate) {
    if (props.time && newTime) {
      model[name] = newTime.split(':').length === 2
        ? `${newDate} ${newTime}:00`
        : `${newDate} ${newTime}`;
    } else {
      model[name] = newDate;
    }
  } else {
    model[name] = '';
  }
});

// 监听外部传入的 defaultValue 变化
watch(() => props.defaultValue, (newValue) => {
  const { date: newDate, time: newTime } = parseDateTime(newValue);

  dateValue.value = newDate;
  if (props.time) {
    timeValue.value = newTime;
  }

  // 更新表单值
  model[name] = props.time
    ? `${newDate} ${newTime}:00`
    : newDate;
});

// 双倍宽度
const doubleWidth = props.double ? '' : undefined;
</script>

<style lang="scss" scoped>
@import './common.scss';
.fi-date-cont {
  width: auto;

  .date-time-container {
    display: flex;
    gap: 10px;
    width: 100%;
  }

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
    flex: 1;
    .el-input__wrapper {
      width: 100%;
    }
  }
}

.fi-date-cont[double] {
  grid-column-start: span 2;
}
</style>
