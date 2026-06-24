<template>
  <span v-if="visible" class="sf-daterange-cont sf">
    <div v-if="shortcutLabel" class="shortcut-label">
      {{ shortcutLabel }}
    </div>
    <ElDatePicker
      v-model="oldInput"
      :type="`${type || (time ? 'datetimerange' : 'daterange')}`"
      :start-placeholder="t(`${label}开始${unit}`)"
      :end-placeholder="t(`结束${unit}`)"
      :shortcuts="shortcuts"
      :format="`${time ? 'YYYY-MM-DD HH:mm:ss' : 'YYYY-MM-DD'}`"
      :value-format="`${time ? 'YYYY-MM-DD HH:mm:ss' : 'YYYY-MM-DD'}`"
      :default-time="defaultTime"
      :disabled-date="disabledDate"
      unlink-panels
      class="sf-daterange"
      :clearable="clearable"
      v-bind="$attrs"
      :popper-class="`${popperClass} global-selected-date-picker-shortcut-index-${selectShortcutIndex}`"
      :disabled="disabled"
    />
  </span>
</template>

<script lang="ts">
/**
 * ### 日期范围选择组件
 * 提交字符串格式为 /^YYYY-MM-DD(?: HH:mm:ss)?$/
 */
import { computed, Ref, defineComponent, PropType, ref } from 'vue';
import { ElDatePicker } from 'element-plus';
import {
  buildArraySearchFieldProps,
  setupArraySearchField,
  saveCondition
} from '../SearchField';
import { useShareData } from '../../../core/SharedData';
import dayjs from 'dayjs';
import { $t } from '../../../core/i18n';
import AbstractQueryParam, { QueryValueParams } from '../../AbstractQueryParam';
import { debounce } from 'lodash-es';
import {
  SHORTCUT_USE_CURRENT_VALUE_KEY,
  COMPLEX_VALUE_SIGN
} from '../../types';

type ShortcutFunItem = {
  text: string;
  value: (changeShortcut?: boolean) => Date[];
};

const ValueCtor = String;

type ShortcutsItem =
  | {
      text: string;
      days: number;
      toYesterday?: boolean;
      fun?: never;
    }
  | {
      text: string;
      days?: never;
      toYesterday?: boolean;
      fun: () => [Date, Date];
    };

const props = buildArraySearchFieldProps(ValueCtor, {
  /**
   * ### 是否包含时间选择器
   */
  time: { type: Boolean, default: true },
  /**
   * ### 一个用来判断该日期是否被禁用的函数，接受一个 Date 对象作为参数。 应该返回一个 Boolean 值。
   */
  disabledDate: {
    type: Function as PropType<(data: Date) => boolean>
  },

  /**
   * ### 设置快捷选项
   */
  shortcuts: {
    type: Array as PropType<
      {
        text: string;
        days?: number;
        toYesterday?: boolean;
        fun?: () => [Date, Date];
      }[]
    >
  },
  /**
   * ### 追加最近多少天的shortcuts
   */
  appendNearestDays: {
    type: Array as PropType<number[]>,
    default: () => [90]
  },
  /**
   * ### 是否可清除
   */
  clearable: {
    type: Boolean,
    default: true
  },
  /**
   * ### 是否保存输入框查询过的值
   */
  persist: {
    type: Boolean,
    default: false
  },
  popperClass: {
    type: String,
    default: ''
  },
  type: {
    type: String,
    default: ''
  },
  disabled: {
    type: Boolean,
    default: false
  }
} as const);

class QueryParam extends AbstractQueryParam {
  private save: boolean;
  private id: string;
  private value: (ops?: QueryValueParams) => string | string[];
  constructor(
    id: string,
    value: () => string | string[] | undefined,
    save = false
  ) {
    super();
    this.id = id;
    this.save = save;
    this.value = value;
  }
  getQueryValue(ops?: QueryValueParams) {
    return this.value(ops);
  }

  getPersistValue() {
    return this.save ? this.id : undefined;
  }
}

const dateStrReg = /^\d{4}-\d{2}-\d{2}(?:(\s+|T)\d{2}:\d{2}:\d{2})?$/;
const isValidDateStr = (str: string, props: any) => {
  if (
    props.type &&
    props.type != 'datetimerange' &&
    props.type != 'daterange'
  ) {
    return true;
  }
  return dateStrReg.test(str);
};
const findInvalidDateStr = (dates: string[] | undefined, props: any) => {
  if (!dates?.length) {
    return false;
  }

  const isAllDate = dates.every((d: any) => d instanceof Date);
  if (isAllDate) {
    return false;
  }

  const invalidDateStr = dates.find(
    (item) => item != 'now' && !isValidDateStr(item, props)
  );
  return invalidDateStr;
};

const calendarReg = /^\d{4}-\d{2}-\d{2}/;
const isSameCalendarStr = (str1: string, str2: string) => {
  if (!str1 || !str2) {
    return false;
  }
  const result1 = str1.match(calendarReg);
  const result2 = str2.match(calendarReg);
  if (!result1 || !result2) {
    return false;
  }
  return result1[0] == result2[0];
};
const isSameCalendar = (originStrs: string[], targetStrs?: string[]) => {
  if (!originStrs?.length || !targetStrs?.length) {
    return false;
  }
  // if (originStrs.join('~') == targetStrs.join('~')) {
  //   return false;
  // }
  for (let i = 0; i < originStrs.length; i++) {
    const result = isSameCalendarStr(originStrs[i], targetStrs[i]);
    if (!result) {
      return false;
    }
  }
  return true;
};
const timeInfoReg = /(?<=\D)(\d{2}):(\d{2}):(\d{2})$/;
const getTimeInfo = (str?: string) => {
  if (!str) {
    return null;
  }
  const result = str.match(timeInfoReg);
  if (!result) {
    return null;
  }
  return {
    str: result[0],
    hour: result[1],
    minute: result[2],
    second: result[3]
  };
};

export default defineComponent({
  extends: ElDatePicker,
  props,
  setup(props, ctx) {
    const shortcutLabel = ref('');
    const shortcutLabelTime = ref('');
    /**
     * 组件并未提供是点击Shortcut还是日期面板引起得日期发生变化
     * 这里 在点击 Shortcut 通过触发 Shortcut 得 value 方法绑定一变量来标记是否由 Shortcut 引起
     * 同时在日期值发生变化后（会触发 valueTranslate 方法）将该值置为false
     *
     * 点击 有shortcut得日历得快捷筛选项逻辑为
     * 1.触发 defaultTranslate 触发无效日期函数 回显shortcutlabel并将isChangedByShortcut置为true
     * 2.触发 valueTranslate 将 isChangedByShortcut置为false保证修改日期不在显示shortcutlabel
     * 3.beforesearch前将shortcutlabel替换真实日期 且将isChangedByShortcut置为false保证修改日期不在显示shortcutlabel
     *
     * 快捷筛选保存逻辑为
     * 1.当用户手动选了具体日期(即没有点击左侧shortcut) 则保存为具体日期
     * 2.当用户点击左侧shortcut 则保存相对日期 即会根据左侧计算逻辑实时计算日期范围
     * 3.当用户点击左侧shortcut并仅修改了时间 则走2逻辑 此时会将时间重新更新为用户选择的时间
     * 4.当用户点击shortcut并修改了日期 则走1逻辑
     *
     * 快捷保存日期对应的value有以下几种格式
     * 1.日期 /^\d{4}-\d{2}-\d{2}(\s+\d{2}:\d{2}\d{2})?$/ 表示保存的绝对日期
     * 2.${shortcutLable} 表示保存shortcut计算后的相对日期
     * 3.${shortcutLab}@/\d{2}:\d{2}\d{2}/ 表示shortcut计算后的相对日期后 并将时分秒信息替换为@后边的值
     * 4.@__current_value__ 点击快捷筛选日期信息不做修改 使用用户当前输入的值
     */
    let isChangedByShortcut = false;
    const selectShortcutIndex = ref(0);
    const resetChangedByShortcut = debounce(() => {
      isChangedByShortcut = false;
    }, 10);
    const panelName = useShareData('search', 'name');
    let shortcuts: ShortcutFunItem[] = [];
    const shortcutLabelToDate = (
      dates: string[] | undefined,
      changeShortcut?: boolean,
      value?: string[]
    ) => {
      if (dates?.length != 1 || !shortcuts?.length) {
        return dates;
      }
      const item = shortcuts.find(
        (item) => item.text == dates[0]?.replace(/@.*$/, '')
      );
      if (!item) {
        return dates;
      }
      const format = props.time ? 'YYYY-MM-DD HH:mm:ss' : 'YYYY-MM-DD';
      const result = item
        .value(changeShortcut)
        .map((d) => dayjs(d).format(format));
      if (!value?.length) {
        return result;
      }
      const changeTimeList = result.map((str, index) => {
        const timeInfo = getTimeInfo(value[index]);
        if (!timeInfo) {
          return str;
        }
        return str.replace(timeInfoReg, timeInfo.str);
      });
      return changeTimeList;
    };
    /**
     * 当前 shortcut 的label信息
     * persist 保存的是只有一项的数组 快捷保存的是两项
     * 点击快捷保存会走 valueTranslate 方法
     * persist 会先走 hooks 方法
     */
    return setupArraySearchField(
      ValueCtor,
      props,
      ctx,
      (params) => {
        const oneDayMill = 24 * 60 * 60 * 1000;

        const midNight = () => {
          const date = new Date();
          return new Date(date.getFullYear(), date.getMonth(), date.getDate());
        };

        const toTodayEnd = () => {
          const date = new Date();
          return new Date(
            date.getFullYear(),
            date.getMonth(),
            date.getDate(),
            23,
            59,
            59
          );
        };

        const firstDayOfThisMonth = () => {
          const date = new Date();
          return new Date(date.getFullYear(), date.getMonth(), 1, 0, 0, 0);
        };

        const lastDays = (days: number) => {
          const md = +midNight();

          return [new Date(md - oneDayMill * days), new Date(md - 1000)];
        };

        // 上个月月初至月末
        const lastMonth = () => {
          const d = new Date();
          const [year, month] = [d.getFullYear(), d.getMonth()];
          return [
            new Date(year, month - 1, 1),
            new Date(year, month, 0, 23, 59, 59)
          ];
        };

        const lastMoreDays = (days: number) => {
          const md = +midNight();
          if (days >= 0) {
            return [new Date(md - oneDayMill * (days - 1)), toTodayEnd()];
          } else {
            return [new Date(), new Date(md - oneDayMill * days)];
          }
        };

        const shortcutsClickHandle = (
          _shortcutLabel: string,
          timeLabel: string
        ) => {
          isChangedByShortcut = true;
          shortcutLabel.value = _shortcutLabel;
          shortcutLabelTime.value = timeLabel;
          resetChangedByShortcut();
        };

        const shortcutValueTranslate = (
          text: string,
          dates: Date[],
          changeShortcut = true,
          index?: number
        ) => {
          const format = props.time ? 'YYYY-MM-DD HH:mm:ss' : 'YYYY-MM-DD';
          const result = dates.map((d) => dayjs(d).format(format));
          if (changeShortcut) {
            shortcutsClickHandle(text, result.join('~'));
          }
          selectShortcutIndex.value = index || 0;
          return dates;
        };

        const createNearestDays = (startIndex: number) => {
          const result = props.appendNearestDays.map(
            (num: number, index: number) => {
              return {
                text: $t(`近${num}天`),
                value: (changeShortcut?: boolean) => {
                  return shortcutValueTranslate(
                    $t(`近${num}天`),
                    lastMoreDays(num),
                    changeShortcut,
                    startIndex + index + 1
                  );
                }
              };
            }
          );
          return result;
        };
        const appendShortcut = createNearestDays(5);
        const len = appendShortcut.length;

        shortcuts = [
          {
            text: $t('今天'),
            value: (changeShortcut?: boolean) => {
              return shortcutValueTranslate(
                $t('今天'),
                [midNight(), toTodayEnd()],
                changeShortcut,
                1
              );
            }
          },
          {
            text: $t('昨天'),
            value: (changeShortcut?: boolean) => {
              return shortcutValueTranslate(
                $t('昨天'),
                lastDays(1),
                changeShortcut,
                2
              );
            }
          },
          {
            text: $t('近三天'),
            value: (changeShortcut?: boolean) => {
              return shortcutValueTranslate(
                $t('近三天'),
                lastMoreDays(3),
                changeShortcut,
                3
              );
            }
          },
          {
            text: $t('近七天'),
            value: (changeShortcut?: boolean) => {
              return shortcutValueTranslate(
                $t('近七天'),
                lastMoreDays(7),
                changeShortcut,
                4
              );
            }
          },
          {
            text: $t('近30天'),
            value: (changeShortcut?: boolean) => {
              return shortcutValueTranslate(
                $t('近30天'),
                lastMoreDays(30),
                changeShortcut,
                5
              );
            }
          },
          ...appendShortcut,
          {
            text: $t('上个月'),
            value: (changeShortcut?: boolean) => {
              return shortcutValueTranslate(
                $t('上个月'),
                lastMonth(),
                changeShortcut,
                6 + len
              );
            }
          },
          {
            text: $t('本月'),
            value: (changeShortcut?: boolean) => {
              return shortcutValueTranslate(
                $t('本月'),
                [firstDayOfThisMonth(), toTodayEnd()],
                changeShortcut,
                7 + len
              );
            }
          }
        ];
        const shortcutValue = (item: ShortcutsItem) => {
          if (item.fun) {
            return item.fun();
          }
          const calfun = item.toYesterday ? lastDays : lastMoreDays;
          return calfun(item.days);
        };

        if (props.shortcuts && props.shortcuts.length) {
          shortcuts = props.shortcuts.map((item, index) => {
            return {
              text: $t(item.text),
              value: (changeShortcut?: boolean) => {
                return shortcutValueTranslate(
                  $t(item.text),
                  shortcutValue(item as ShortcutsItem),
                  changeShortcut,
                  index + 1
                );
              }
            };
          });
        }

        // 根据label属性, 生成开始、结束的placeholder文字
        let label = props.label as string;
        let unit = '';
        if (label.endsWith('时间')) {
          label = label.substring(0, label.length - 2);
          unit = '时间';
        } else if (label.endsWith('日期')) {
          label = label.substring(0, label.length - 2);
          unit = '日期';
        }

        // 转成java接受的日期格式
        const { input } = params;

        const getInvalidValue = (value: string[] | undefined) => {
          const invalidDateStr = findInvalidDateStr(value, props);
          if (!invalidDateStr) {
            return value;
          }
          const dateStrList = shortcutLabelToDate(
            [invalidDateStr],
            undefined,
            value
          );
          if (dateStrList?.length == 2) {
            return dateStrList;
          }
          return undefined;
        };

        const newInut = computed({
          get() {
            const value = getInvalidValue(input.value);
            return value;
          },
          set(dates: string[] | undefined) {
            input.value = getInvalidValue(dates);
          }
        });
        // 替换input
        params.input = newInut;

        const defaultTime: [Date, Date] = [
          new Date(2000, 1, 1, 0, 0, 0),
          new Date(2000, 2, 1, 23, 59, 59)
        ];

        return {
          shortcuts,
          defaultTime,
          label,
          unit,
          input: newInut,
          oldInput: input as Ref<any>,
          t: $t,
          clearable: props.clearable ?? true,
          shortcutLabel,
          shortcutLabelTime,
          popperClass: props.popperClass ?? '',
          type: props.type,
          disabled: props.disabled,
          selectShortcutIndex
        };
      },
      {
        sendDefault: true,
        valueTranslate: (newValue: string[] | undefined, ext: any) => {
          const isSame = isSameCalendar(
            shortcutLabelTime.value.split('~'),
            newValue
          );
          if (isSame) {
            const startTime = getTimeInfo(newValue![0])?.str;
            const endTime = getTimeInfo(newValue![1])?.str;
            shortcutLabelTime.value = newValue!.join('~');
            const getValue = (index: 0 | 1, ops?: QueryValueParams) => {
              const dateStrList = shortcutLabelToDate(
                [shortcutLabel.value],
                undefined,
                newValue
              );
              if (dateStrList?.length != 2) {
                return newValue;
              }
              shortcutLabelTime.value = newValue!.join('~');
              // getParam 得转换会在 defaultTranslate 和 valueTranslate中间导致 isChangedByShortcut 提前置为false
              if (ops?.from != 'getParam') {
                resetChangedByShortcut();
              }
              return dateStrList[index];
            };

            const start = new QueryParam(
              `${shortcutLabel.value}${startTime ? '@' + startTime : ''}`,
              getValue.bind(null, 0),
              true
            );
            const end = new QueryParam(
              `${shortcutLabel.value}${endTime ? '@' + endTime : ''}`,
              getValue.bind(null, 1),
              true
            );
            return [start, end] as any;
          }
          selectShortcutIndex.value = 0;
          if (!newValue || !newValue.length) {
            shortcutLabel.value = '';
            shortcutLabelTime.value = '';
            //   const start = new QueryParam(
            //     SHORTCUT_USE_CURRENT_VALUE_KEY,
            //     () => {
            //       return newValue?.[0];
            //     },
            //     true
            //   );
            //   const end = new QueryParam(
            //     SHORTCUT_USE_CURRENT_VALUE_KEY,
            //     () => {
            //       return newValue?.[1];
            //     },
            //     true
            //   );
            //   return [start, end] as any;
            return newValue;
          }
          if (!shortcutLabel.value || !isChangedByShortcut) {
            shortcutLabel.value = '';
            shortcutLabelTime.value = '';
            // const start = new QueryParam(
            //   SHORTCUT_USE_CURRENT_VALUE_KEY,
            //   () => {
            //     return newValue[0];
            //   },
            //   true
            // );
            // const end = new QueryParam(
            //   SHORTCUT_USE_CURRENT_VALUE_KEY,
            //   () => {
            //     return newValue[1];
            //   },
            //   true
            // );
            // return [start, end] as any;
            return newValue;
          }

          // 保存快捷筛选项时 如果日期选择得是 Shortcut(昨天等) 等日期快捷选择项
          // 则 快捷筛选记录结果为 Shortcut 值
          const getValue = (index: 0 | 1, ops?: QueryValueParams) => {
            const dateStrList = shortcutLabelToDate([shortcutLabel.value]);
            if (dateStrList?.length != 2) {
              return newValue;
            }
            // getParam 得转换会在 defaultTranslate 和 valueTranslate中间导致 isChangedByShortcut 提前置为false
            if (ops?.from != 'getParam') {
              resetChangedByShortcut();
            }
            return dateStrList[index];
          };

          const start = new QueryParam(
            shortcutLabel.value,
            getValue.bind(null, 0),
            true
          );
          const end = new QueryParam(
            shortcutLabel.value,
            getValue.bind(null, 1),
            true
          );
          return [start, end] as any;
        },
        defaultTranslate: (dates: string[] | undefined, ext: any) => {
          selectShortcutIndex.value = 0;
          if (!dates) {
            return undefined;
          }
          const isEmpty = dates.every(
            (item) => item == '' || item == undefined
          );
          if (isEmpty) {
            return undefined;
          }

          /**
           * 快捷保存中可能保存得为 Shortcut(如昨天等) 等快捷选日期项
           * 获取对应日期值后将日期组件展现 Shortcut 标记
           * */
          const invalidDateStr = findInvalidDateStr(dates, props);
          if (invalidDateStr) {
            if (invalidDateStr == SHORTCUT_USE_CURRENT_VALUE_KEY) {
              // isChangedByShortcut = false;
              return ext?.input?.value;
            }
            const dateStrList = shortcutLabelToDate(
              [invalidDateStr],
              undefined,
              dates
            );
            if (dateStrList?.length == 2) {
              shortcutLabel.value = invalidDateStr.replace(/@.*$/, '');
              shortcutLabelTime.value = dateStrList.join('~');
              // 置为 true 避免在 valueTranslate 走 Shortcut 逻辑
              isChangedByShortcut = true;
              return dateStrList;
            }
            return undefined;
          }

          let convertDates = [];
          const format = props.time ? 'YYYY-MM-DD HH:mm:ss' : 'YYYY-MM-DD';
          for (let d of dates) {
            if (d === 'now') {
              convertDates.push(dayjs().format(format));
            } else {
              convertDates.push(dayjs(d).format(format));
            }
          }

          shortcutLabel.value = '';

          return convertDates;
        },
        persistHook(dates: string[] | undefined) {
          if (!props.persist) {
            return;
          }
          const firstName = props.name[0];
          if (shortcutLabel.value) {
            saveCondition(panelName, firstName, [shortcutLabel.value]);
            return [shortcutLabel.value];
          }
          return saveCondition(panelName, firstName, dates);
        },
        resetHooks(datas: string[] | undefined) {
          shortcutLabel.value = '';
          shortcutLabelTime.value = '';
        },
        valueGetterHook(
          val: string | undefined,
          secondValue: string | undefined,
          ext?: any
        ) {
          const [startName, endName] = props.name;
          if (!val || !secondValue) {
            return {
              [COMPLEX_VALUE_SIGN]: true,
              [startName]: undefined,
              [endName]: undefined
            };
          }
          const invalidDateStr = findInvalidDateStr([val, secondValue], props);
          if (invalidDateStr) {
            if (invalidDateStr == SHORTCUT_USE_CURRENT_VALUE_KEY) {
              const [startDate, endDate] = ext?.input?.value || [];
              return {
                [COMPLEX_VALUE_SIGN]: true,
                [startName]: startDate,
                [endName]: endDate
              };
            }
            const dateStrList = shortcutLabelToDate([invalidDateStr], false, [
              val,
              secondValue
            ]);
            if (dateStrList?.length == 2) {
              const [startDate, endDate] = dateStrList;
              return {
                [COMPLEX_VALUE_SIGN]: true,
                [startName]: startDate,
                [endName]: endDate
              };
            }
            return {
              [COMPLEX_VALUE_SIGN]: true,
              [startName]: undefined,
              [endName]: undefined
            };
          }
        }
      }
    );
  }
});
</script>

<style lang="scss" scoped>
.sf-daterange-cont {
  grid-column-start: span 2;
  position: relative;
  z-index: 0;

  // &:hover,
  // &:focus {
  //   .shortcut-label {
  //     display: none;
  //   }
  // }

  .shortcut-label {
    --out-border-width: 1px;
    position: absolute;
    top: 0px;
    left: 10px;
    translate: 0 -50%;
    font-size: 12px;
    // left: var(--out-border-width);
    // top: var(--out-border-width);
    width: fit-content;
    // 24px为不阻挡清除按钮
    // right: calc(var(--out-border-width) + 24px);
    // height: calc(var(--sf-line-height) - 2px);
    background: var(--easy-primary-color);
    border-radius: 2px;
    padding-inline: 5px;
    color: #fff;
    // display: flex;
    // align-items: center;
    // padding-left: 10px;
    z-index: 1;
    pointer-events: none;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
    transition: scale 0.2s linear(0 0%, 1.2 90%, 1 100%);
    @starting-style {
      scale: 0;
    }
  }

  :deep(.sf-daterange) {
    box-sizing: border-box;
    width: 100% !important;
    height: var(--sf-line-height) !important;
    line-height: calc(var(--sf-line-height) - 2px);
    box-shadow: none !important;
    border-radius: var(--el-border-radius-small);
    border: 1px solid var(--sf-border-color);
    justify-self: stretch;

    --el-font-size-base: var(--sf-font-size);

    &:hover,
    &.is-active {
      border-color: var(--sf-border-hover-color);
    }

    .el-range-input {
      height: var(--sf-line-height) !important;
      line-height: var(--sf-line-height) !important;
    }

    .el-input__prefix {
      --el-input-icon-color: #8f959e;
    }

    &.is-disabled {
      overflow: hidden;
      &:hover,
      &.is-active {
        border-color: var(--sf-border-color);
      }
    }
  }
}
</style>
