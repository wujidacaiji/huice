<template>
  <ElSelect
    v-if="visible"
    ref="elSelect"
    v-model="input"
    :class="`sf-select sf theme-${config}`"
    :popper-class="`sf-popper popper-theme-${config}`"
    :filter-method="filter"
    :filterable="hasData"
    :placeholder="t(label)"
    :double="doubleWidth"
    clearable
    multiple
    collapse-tags
    collapse-tags-tooltip
    :max-collapse-tags="maxCollapseTags"
    :disabled="disabled"
    @visible-change="visibleChangeHandle"
    @change="selectChange"
  >
    <template #prefix></template>
    <div
      v-if="config == 'popper' && optionsList?.length"
      class="sf-select-filter-input"
    >
      <ElInput
        ref="filterInput"
        v-model="filterInputText"
        clearable
        :placeholder="
          filterList ? '输入多个以逗号分隔' : placeholder ?? '搜索目标'
        "
        :prefix-icon="Icons.easySearchSearch"
        @input="filter"
      />
    </div>
    <div class="option-container">
      <EditableOptions
        :options-data="optionsData || []"
        :editor="editor"
        :reload="reload"
        :editor-mode="editorMode"
      >
        <slot />
      </EditableOptions>
    </div>
    <div
      v-if="config == 'popper' && optionsList?.length"
      class="sf-select-bottom-buttons"
    >
      <ElButton size="small" class="plain" @click.stop="selectAll">
        全选
      </ElButton>
      <ElButton size="small" class="plain" @click.stop="reverseSelect">
        反选
      </ElButton>
      <ElButton size="small" class="reset plain" @click.stop="resetSelect">
        重置
      </ElButton>
      <ElButton
        type="primary"
        class="primary"
        size="small"
        @click.stop="closeDropdown"
      >
        确定
      </ElButton>
    </div>
    <template v-if="config == 'popper' && optionsList?.length" #empty>
      <div style="padding-top: 6px">
        <div class="sf-select-filter-input">
          <ElInput
            ref="filterInput"
            v-model="filterInputText"
            clearable
            :placeholder="filterList ? '输入多个以逗号分隔' : '搜索目标'"
            @input="filter"
          />
        </div>
        <p class="sf-select-empty"> 无数据 </p>
      </div>
    </template>
  </ElSelect>
</template>

<script lang="ts">
/**
 * ### 多选下拉查询组件
 * <warning> 该组件样式主题受 uiTheme.multipleSelectFilter 影响
 * <warning> 获取下拉数据可从url/transform/callback三种方式中三选一
 * <warning> 可通过默认插槽渲染下拉项 但此时多选的全选/反选等操作会失效
 * prefix 组件头部内容插槽
 */
import {
  defineComponent,
  ref,
  PropType,
  onMounted,
  nextTick,
  ComponentPublicInstance,
  watch
} from 'vue';
import { ElSelect, ElInput, ElButton } from 'element-plus';
import { buildSearchFieldProps, setupSearchField } from '../../SearchField';
import {
  pinyinFilterData,
  PinyinFilterCallback
} from '../../../../core/CommonInternal';
import { DropdownEditor } from '../../../../common/DropdownEditor';
import EditableOptions from '../../../../common/EditableOptions.vue';
import { getUiTheme, UiTheme } from '../../../../core/uiTheme';
import { $t } from '../../../../core/i18n';
import { Icons } from '../../../../common/Icons';
import useExpiredSelectedTag from '../../../../core/useExpiredSelectedTag';

const ValueCtor = Array as () => number[];

const props = buildSearchFieldProps(ValueCtor, {
  /**
   * ### placeholder 文案
   */
  placeholder: { type: String },
  /**
   * ### 获取下拉数据的url
   * <warning> 最低优先级
   */
  url: { type: String },
  /**
   * ### 获取下拉数据的数据源（变换）
   * <warning> 优先级最高
   */
  transform: { type: String },
  /**
   * ### 获取下拉数据的函数
   * <warning> 优先级高于url低于transform
   */
  callback: {
    type: Function as PropType<PinyinFilterCallback>
  },
  /**
   * ### 如若使用callback方式获取下拉数据 改选项会从查询条件中获取同名key作为callback参数
   */
  callbackParams: { type: Array as PropType<string[]> },
  /**
   * ### 排除下拉数据中的特定ID
   */
  excludes: { type: Array as PropType<number[]> },
  /**
   * ### 下拉列表编辑器
   */
  editor: { type: Object as PropType<DropdownEditor> },
  /**
   * ### 双倍宽度
   */
  double: { type: Boolean },
  /**
   * ### 显示的 Tag 的最大数量
   */
  maxCollapseTags: { type: Number, default: 1 },
  /**
   * ### 选择变更时,是否发起列表查询
   */
  autoSearch: { type: Boolean },
  /**
   * ### 选择项发生变化时是否保留上次筛选结果
   */
  retainFilterWhenSelectChange: { type: Boolean },
  /**
   * ### 是否禁用
   */
  disabled: { type: Boolean },
  /**
   * ### filter过滤时，是否支持使用逗号分隔查询多个匹配字段
   */
  filterList: { type: Boolean, require: false },

  editorMode: { type: String, require: false },
  /**
   * ### 选择了不存在的下拉项时为回显的tag添加过时标签
   */
  checkExpiredTag: { type: Boolean, require: false }
} as const);

export default defineComponent({
  components: { EditableOptions },
  extends: ElSelect as any,
  props,
  setup(props, ctx) {
    return setupSearchField(ValueCtor, props, ctx, ({ submit, input }) => {
      const { optionsData, filter, clearFilter, reload, hasData, optionsList } =
        pinyinFilterData(
          props.url,
          props.transform,
          props.callback,
          props.callbackParams,
          false,
          props.excludes,
          props.rawId,
          undefined,
          props.filterList
        );

      let elSelect = ref<ComponentPublicInstance<{
        focus: () => void;
        blur: () => void;
        input: HTMLInputElement;
      }> | null>(null);

      const config = getUiTheme('multipleSelectFilter');

      const filterInputText = ref('');

      const filterInput = ref<any>();

      // 清空过滤条件
      const selectChange = () => {
        // props?.filterList 时，当前筛选结果全选才清空，选择一个时不清空
        const selectSet = new Set<number>(input.value);
        const _appendSelectionOption = Object.values(optionsData.value);
        const _allAppendSelectionOption = _appendSelectionOption
          .filter((item) => !item.disabled)
          .map((item) => item.id);
        const hasAll = _allAppendSelectionOption.every((item) =>
          selectSet.has(item)
        );
        let selectAllClear = true;
        if (!!props?.filterList) {
          if (selectSet.size > 0 && _allAppendSelectionOption.length > 0) {
            selectAllClear = hasAll;
          } else {
            selectAllClear = false;
          }
        }
        if (!props.retainFilterWhenSelectChange && selectAllClear) {
          clearFilter(false);

          const input = elSelect.value!.input;
          if (input) {
            nextTick(() => {
              // 清空输入框
              input.value = '';
              input.dispatchEvent(new Event('input'));
              filterInputText.value = '';
            });
          }
        }

        if (props.autoSearch) {
          submit();
        }
      };

      // 关闭dropdown popup
      const closeDropdown = () => {
        elSelect.value?.blur?.();

        setTimeout(() => {
          elSelect.value?.blur?.();
        }, 0);
      };

      // const input = exts.input;
      // 全选所有dropdown项
      const selectAll = () => {
        const selectSet = new Set<number>(input.value);
        for (let item of Object.values(optionsData.value)) {
          if (item.disabled) {
            continue;
          }
          selectSet.add(item.id as number);
        }
        input.value = [...selectSet];
      };

      // 反选dropdown
      const reverseSelect = () => {
        const result: number[] = [];
        for (let item of Object.values(optionsData.value)) {
          if (!input.value?.includes(item.id as number) && !item.disabled) {
            result.push(item.id as number);
          }
        }
        input.value = result;
      };

      const resetSelect = () => {
        input.value = [];
      };

      const doubleWidth = props.double ? '' : undefined;

      const visibleChangeHandle = (isShow: boolean) => {
        clearFilter(isShow);
        filterInputText.value = '';
        if (isShow) {
          nextTick(() => {
            filterInput.value?.focus();
          });
        }
      };

      // 在下拉选项中有数据和无数据(empty插槽)使用的是两个筛选input
      // 导致当下拉选项从无到有或从有到无会重新渲染input 从而失去焦点
      // 故需检测当filterInput发生变化时获取下焦点
      watch(filterInput, () => {
        nextTick(() => {
          filterInput.value?.focus();
        });
      });

      onMounted(() => {
        if (!elSelect.value) return;
        // 计算prefix 长度
        const el = elSelect.value.$el;
        const prefix = el.querySelector('.el-input__prefix') as HTMLElement;
        const marginLeft = prefix.offsetLeft + prefix.offsetWidth;
        el.style.setProperty('--sf-msel-prefix-width', marginLeft + 'px');
      });

      useExpiredSelectedTag({
        checkExpiredTag: props.checkExpiredTag,
        getContainer: () => elSelect.value?.$el,
        getOptionData: () => optionsList.value
      });

      return {
        optionsData,
        elSelect,
        filter,
        clearFilter,
        hasData,
        reload,
        selectChange,
        closeDropdown,
        selectAll,
        reverseSelect,
        resetSelect,
        doubleWidth,
        config,
        filterInput,
        filterInputText,
        visibleChangeHandle,
        t: $t,
        disabled: props.disabled,
        Icons,
        optionsList,
        editorMode: props.editorMode as UiTheme['selectOptionEditorMode']
      };
    });
  }
});
</script>

<style lang="scss" scoped>
@import '../../../../css/common.scss';
.sf-select {
  box-sizing: border-box;
  height: var(--sf-line-height);
  line-height: calc(var(--sf-line-height) - 4px);
  font-size: var(--sf-font-size);

  --el-font-size-base: var(--sf-font-size);

  border-radius: var(--el-input-border-radius);
  border: 1px solid var(--sf-border-color);

  &:hover {
    border-color: var(--sf-border-hover-color);
  }

  &:focus,
  &:focus-within {
    border-color: transparent;
    // border-right: var(--sf-border-hover-color);
  }

  :deep(.select-trigger) {
    height: 100%;
  }

  :deep(.el-input__wrapper) {
    box-shadow: none !important;
    border: none !important;
    padding: 0 2px;
    // height: calc(var(--sf-line-height) - 2px);
  }

  :deep(.el-input__wrapper:hover) {
    box-shadow: none !important;
  }

  :deep(.el-input__wrapper.is-bordered) {
    box-shadow: none !important;
  }

  :deep(.el-input__wrapper.is-bordered:hover) {
    box-shadow: none !important;
  }

  :deep(.el-input) {
    --el-input-height: calc(var(--sf-line-height) - 2px);
    --el-input-icon-color: #8f959e;
    height: 100%;
  }

  :deep(.el-input.is-focus) {
    box-shadow: none;
    border-radius: var(--sf-border-radius);
    outline: 1px solid var(--sf-border-hover-color);
  }

  :deep(.el-input.is-focus .el-input__wrapper) {
    box-shadow: none !important;
  }

  :deep(.el-input__prefix) {
    max-width: var(--sf-prefix-width);
    margin-right: var(--sf-prefix-right-space);
    overflow: hidden;
  }

  :deep(.el-select-tags-wrapper) {
    position: relative;
    display: flex;
    flex-wrap: nowrap;
    margin-left: 2px !important;
    padding-left: var(--sf-prefix-right-space);
    max-width: calc(100% - 50px - var(--sf-msel-prefix-width));
  }

  :deep(.el-select__input) {
    padding-left: var(--sf-prefix-right-space);
    height: calc(var(--sf-line-height) - 2px);
    margin-left: 0;
  }

  :deep(.el-select__tags) {
    transform: none;
    top: 0;
    flex-wrap: nowrap;
    overflow: hidden;

    input {
      margin-left: 5px !important;
    }
  }

  :deep(.el-tag) {
    height: calc(var(--sf-line-height) - 8px);
  }

  :deep(.el-tag.is-closable) {
    width: 100%;

    .el-tag__content {
      //width: calc(100% - 20px);

      .el-select__tags-text {
        width: 100%;
        justify-content: left;
      }
    }

    .el-tag__close {
      margin: 0px;
    }
  }

  :deep(.el-input__prefix) {
    display: none;
  }

  :deep(.el-input__inner) {
    padding-left: 8px;
  }

  :deep(.el-input__suffix) {
    margin-right: 8px;
  }

  &.theme-popper {
    :deep(.el-select__tags) {
      cursor: pointer;
      input {
        visibility: hidden;
      }
    }
  }
}

.sf-select[double] {
  grid-column-start: span 2;
}

.sf-select-filter-input {
  // position: sticky;
  // top: 6px;
  margin: 0 10px 1px 10px;
  background: #fff;
  z-index: 1;
  cursor: text;
  transition: var(--el-transition-box-shadow);
  transform: translateZ(0);
  box-shadow: 0 -6px 0 6px #fff;
  :deep(.el-input__wrapper) {
    border-radius: var(--el-border-radius-small);
    border: 1px solid var(--sf-border-color, #dcdfe6);
    height: calc(var(--sf-line-height) - 2px);
    box-shadow: none;
    &:hover,
    &:focus-within {
      border-color: var(--easy-primary-color);
    }
  }
}
.option-container {
  max-height: 190px;
  overflow-y: auto;
  min-width: 250px;
}
.sf-select-bottom-buttons {
  height: 32px;
  display: flex;
  align-items: center;
  background: #fff;
  z-index: 1;
  padding: 0px 12px;
  white-space: nowrap;
  box-shadow: 0 6px 0 6px #fff;
  display: flex;
  border-top: 1px solid var(--easy-dividing-line-bg-color, #e9e9ea);
  :deep(.el-button + .el-button) {
    margin-left: 8px;
  }
  .reset.el-button {
    margin-left: auto;
  }
  .plain {
    @include plain_button;
  }
  .primary {
    @include primary_button;
  }
}

.sf-select-empty {
  padding: 10px 0;
  margin: 0;
  text-align: center;
  color: var(--el-text-color-secondary);
  font-size: var(--el-select-font-size);
}
</style>

<style lang="scss">
.is-multiple.sf-popper.popper-theme-popper {
  .el-select-dropdown__item {
    padding: 0 12px;
  }
  .el-select-dropdown__list {
    padding-bottom: 0px;
  }
}
/* dropdown部分被传送到了body,使不了scoped */

/* .sf-popper .el-select-dropdown__item {
  font-size: 14px;
}

.sf-popper .el-select-dropdown__item.selected::after {
  display: none;
} */
</style>
