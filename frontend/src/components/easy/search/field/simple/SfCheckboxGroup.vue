<template>
  <span
    v-if="visible"
    class="sf-checkbox-cont sf"
    :double="doubleWidth"
    :outer="outerStyle"
    :noSplit="noSplitStyle"
  >
    <ElCheckboxGroup
      v-model="input"
      v-bind="$attrs"
      class="sf-checkbox-group"
      @change="submit"
    >
      <ElCheckboxButton
        v-for="(label, index) of children || []"
        :key="index"
        :label="index"
      >
        {{ t(label) }}
      </ElCheckboxButton>

      <slot />
    </ElCheckboxGroup>
  </span>
</template>

<script lang="ts">
/**
 * ### 多选选项组组件
 * 数据提交时会将选中项name置为1 未选中项name置为0发送给后端
 * <warning> 子组件label属性的值需在该组件的name数组中存在
 */
import { defineComponent, PropType } from 'vue';
import { ElCheckboxGroup, ElCheckboxButton } from 'element-plus';

import {
  buildArraySearchFieldProps,
  setupArraySearchField
} from '../SearchField';
import { $t } from '../../../core/i18n';
import { PlainObject } from '../../../core/types';

const ValueCtor = Number;

type ValueGetter = (name: string) => any;

const props = buildArraySearchFieldProps(ValueCtor, {
  /**
   * ### 组件是否占两列宽度
   */
  double: { type: Boolean },
  /**
   * ### 放SearchCondition外面，显示的比较大
   */
  outer: { type: Boolean },
  /**
   * ### 不显示分割线
   */
  noSplit: { type: Boolean },
  children: { type: Array as PropType<string[]> },
  /**
   * ### 选中时自定义传参数
   * key 为 对应的name
   * value 为 欲传出的参数
   */
  trueValue: {
    type: Object as PropType<PlainObject | ValueGetter>,
    required: false
  },
  /**
   * ### 未选中时自定义传参数
   * key 为 对应的 name
   * value 为 欲传出的参数
   */
  falseValue: {
    type: Object as PropType<PlainObject | ValueGetter>,
    required: false
  }
} as const);

type V = PlainObject | ValueGetter | undefined;
function isValueGetter(value: V): value is ValueGetter {
  return typeof value == 'function';
}
function isPlainObject(value: V): value is PlainObject {
  return typeof value == 'object' && !!value;
}

export default defineComponent({
  extends: ElCheckboxGroup,
  props,
  setup(props, ctx) {
    return setupArraySearchField(
      ValueCtor,
      props,
      ctx,
      () => {
        const doubleWidth = props.double ? '' : undefined;
        const outerStyle = props.outer ? '' : undefined;
        const noSplitStyle = props.noSplit ? '' : undefined;

        return {
          doubleWidth,
          outerStyle,
          noSplitStyle,
          t: $t
        };
      },
      {
        valueTranslate: (arr: any[] | undefined) => {
          const res = [] as number[];

          const getValue = (name: string, selected: boolean | undefined) => {
            const useProps = selected ? props.trueValue : props.falseValue;
            const defaultValue = selected ? 1 : 0;
            if (isValueGetter(useProps)) {
              return useProps(name);
            }
            if (isPlainObject(useProps)) {
              return useProps[name];
            }
            return defaultValue;
          };

          for (const n of props.name) {
            res.push(getValue(n, arr?.includes(n)));
            // res.push(arr?.includes(n) ? 1 : 0);
          }
          return res;
        },

        // 默认值返回转换
        defaultTranslate: (arr: number[] | undefined) => {
          const res = [] as any[];
          for (let i = 0; i < props.name.length; i++) {
            if (arr?.[i]) {
              res.push(props.name[i]);
            }
          }

          return res;
        }
      }
    );
  }
});
</script>

<style lang="scss" scoped>
.sf-checkbox-cont:not([outer]) {
  --el-font-size-base: var(--sf-font-size, 14px);
  --el-input-icon-color: #8f959e;

  &[double] {
    grid-column-start: span 2;
  }

  .sf-checkbox-group {
    width: 100% !important;
  }

  :deep(.el-checkbox-button) {
    flex-grow: 1;
  }

  :deep(.el-checkbox-button__inner) {
    width: 100%;
    line-height: var(--sf-line-height, 32px) !important;
    padding: 0px 8px;
  }
}

// 放SearchCondition外面的风格
.sf-checkbox-cont[outer] {
  --sf-line-height: 32px;
  --el-font-size-base: 14px;
  --el-input-icon-color: #8f959e;

  display: inline-block;

  .sf-checkbox-group {
    width: max-content;
    background-color: #fff;
    :deep(.el-checkbox-button) {
      border: 1px solid var(--easy-disabled-font-color, #d3d4d6);
      border-radius: 0px;
      background-color: #fff;
      --active-border-color: var(--easy-primary-color, #327de8);
      &:first-child {
        border-top-left-radius: 2px;
        border-bottom-left-radius: 2px;
      }
      &:last-child {
        border-top-right-radius: 2px;
        border-bottom-right-radius: 2px;
      }
      &:not(:last-child) {
        border-right: none;
      }
      &.is-checked {
        background: var(--easy-default-color, #f4f8fe);
        border-color: var(--active-border-color);
        border-left-color: var(--active-border-color);
        .el-checkbox-button__inner {
          color: #006df8;
          box-shadow: none;
        }
      }
      &.is-checked + .el-checkbox-button {
        border-left-color: var(--active-border-color);
      }
      &:not(.is-checked):hover {
        // border-color: var(--active-border-color);
        background-color: var(--easy-default-color, #f4f8fe);
        .el-checkbox-button__inner {
          .num {
            color: var(--num-hover-color, #006df8);
          }
        }
      }
      // &:hover + .el-checkbox-button {
      //   border-left-color: var(--active-border-color);
      // }
      .el-checkbox-button__inner {
        width: 100%;
        line-height: var(--sf-line-height, 32px) !important;
        padding: 0px 16px;
        border: none;
        background: transparent;
        .num {
          color: var(--num-color, #006df8);
        }
      }
    }
  }

  // :deep(.el-checkbox-button) {
  // }

  // :deep(.el-checkbox-button__inner) {
  //   width: 100%;
  //   line-height: var(--sf-line-height, 32px) !important;
  //   border-radius: 16px;
  //   border-color: transparent;
  //   background-color: #f4f8fe;
  //   padding: 0px 12px 2px 12px;
  //   color: black;

  //   svg {
  //     font-size: 16px;
  //     vertical-align: middle;
  //     transform: translateY(-1px);
  //   }
  // }

  // :deep(.el-checkbox-button__inner:hover) {
  //   background-color: #eaf2fc;
  // }

  // :deep(.el-checkbox-button.is-checked) {
  //   .el-checkbox-button__inner {
  //     background-color: #327de8;

  //     color: white;

  //     svg {
  //       color: white;
  //     }
  //   }
  // }
}

// 分割线
.sf-checkbox-cont[noSplit] {
  :deep(.el-checkbox-button:not(:last-child) > .el-checkbox-button__inner) {
    border-right-color: transparent;
  }
}
</style>
