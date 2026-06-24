<template>
  <span
    v-if="visible"
    class="sf-radio-cont sf"
    :double="doubleWidth"
    :outer="outerStyle"
  >
    <ElRadioGroup
      v-model="input"
      v-bind="$attrs"
      class="sf-radio-group"
      @change="submit2"
      @click="clickHandle"
    >
      <slot />
    </ElRadioGroup>
  </span>
</template>

<script lang="ts">
/**
 * ### 单选选项组组件
 * 数据提交时会将name置为选中项label的值
 */
import { defineComponent } from 'vue';
import { ElRadioGroup } from 'element-plus';
import { buildSearchFieldProps, setupSearchField } from '../SearchField';

const ValueCtor = Number;

const props = buildSearchFieldProps(ValueCtor, {
  /**
   * ### 是否允许取消选择
   */
  uncheckable: { type: Boolean },
  /**
   * ### 组件是否占两格
   */
  double: { type: Boolean },
  /**
   * ### 放SearchCondition外面，显示的比较大
   */
  outer: { type: Boolean }
} as const);

export default defineComponent({
  extends: ElRadioGroup,
  props,
  setup(props, ctx) {
    return setupSearchField(ValueCtor, props, ctx, (more) => {
      const doubleWidth = props.double ? '' : undefined;
      const outerStyle = props.outer ? '' : undefined;

      const submit = more.submit;

      let cancelSubmit = false;
      const submit2 = () => {
        if (cancelSubmit) {
          return;
        }

        return submit();
      };

      const clickHandle = (e: Event) => {
        if (!props.uncheckable) return;

        // WARN: 此处依赖el-radio-button的dom结构
        // 找radio元素
        const elRadioButton = (e.target as HTMLElement)?.closest?.(
          '.el-radio-button__inner'
        );
        if (!elRadioButton) {
          return;
        }
        const radio = elRadioButton.previousElementSibling;
        if (radio && radio.matches('input[type=radio]')) {
          // 当前元素已选择, 再点击 取消选择
          if ((radio as HTMLInputElement).checked) {
            // 取消默认的点击
            cancelSubmit = true;

            setTimeout(() => {
              // 取消选择
              more.input.value = undefined;
              cancelSubmit = false;
              nextTick(submit);
            }, 20);
          }
        }
      };

      return { doubleWidth, outerStyle, clickHandle, submit2 };
    });
  }
});
</script>

<style lang="scss" scoped>
.sf-radio-cont:not([outer]) {
  --el-font-size-base: var(--sf-font-size);
  --el-input-icon-color: #8f959e;

  &[double] {
    grid-column-start: span 2;
  }

  .sf-radio-group {
    width: 100% !important;
  }

  :deep(.el-radio-button) {
    flex-grow: 1;
  }

  :deep(.el-radio-button__inner) {
    width: 100%;
    line-height: var(--sf-line-height) !important;
    padding: 0px 8px;
    padding-left: 0;
    padding-right: 0;
  }
}

.sf-radio-cont[outer] {
  --sf-line-height: 32px;
  --el-font-size-base: 14px;
  --el-input-icon-color: #8f959e;

  display: inline-block;
  height: var(--sf-line-height);

  .sf-radio-group {
    background-color: #fff;
    flex-wrap: nowrap;
    :deep(.el-radio-button) {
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
      &.is-active {
        background: var(--easy-default-color, #f4f8fe);
        border-color: var(--active-border-color);
        .el-radio-button__inner {
          color: #006df8;
          box-shadow: none;
        }
      }
      &.is-active + .el-radio-button {
        border-left-color: var(--active-border-color);
      }
      &:not(.is-active):hover {
        // border-color: var(--active-border-color);
        background-color: var(--easy-default-color, #f4f8fe);
        .el-radio-button__inner {
          .num {
            color: var(--num-hover-color, #006df8);
          }
        }
      }
      // &:hover + .el-radio-button {
      //   border-left-color: var(--active-border-color);
      // }
      .el-radio-button__inner {
        width: 100%;
        line-height: var(--sf-line-height) !important;
        padding: 0px 16px;
        border: none;
        background: transparent;
        .num {
          color: var(--num-color, #006df8);
        }
      }
    }
  }
}
</style>
