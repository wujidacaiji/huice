<template>
  <span v-if="visible" class="sf">
    <el-tooltip
      ref="tooltipRef"
      :visible="tipVisible"
      :virtual-ref="tipVirtualRef"
      virtual-triggering
      popper-class="singleton-tooltip"
      effect="light"
      placement="bottom-start"
      :show-arrow="false"
      :offset="5"
    >
      <template #content>
        <span> {{ tipMsgRef }} </span>
      </template>
    </el-tooltip>
    <ElSelectV2
      ref="elSelect"
      v-model="input"
      class="sf-select-v2"
      :popper-class="`sf-select-v2-popper ${
        popperClass ? popperClass : ''
      } ${dropListWidth} ${isNoData ? 'empty-list' : ''}`"
      :clearable="clearable"
      :remote-method="filter"
      :placeholder="label"
      :options="appendSelectionOption"
      value-key="id"
      :remote="true"
      @visible-change="visibleChangeHandle"
      @change="selectChange"
      :multiple="multiple"
      collapse-tags
      collapse-tags-tooltip
      :max-collapse-tags="maxCollapseTags"
      :disabled="disabled"
    >
      <template #default="{ item }">
        <EditableOptionsV2
          :label="item.label"
          :value="item.id"
          :editor="editor"
          :editor-icon="editorIcon"
          :reload="reload"
          :isCreateOption="item.isCreateOption"
          :isEmptyOption="item.isEmptyOption"
          @mouseover="showTip"
          @mouseout="clearShowTip"
          :optionsData="optionsData"
          :editorMode="editorMode"
        />
      </template>
    </ElSelectV2>
  </span>
</template>

<script lang="ts">
import {
  ref,
  PropType,
  defineComponent,
  ComponentPublicInstance,
  Ref,
  useSlots
} from 'vue';
import { ElSelectV2 } from 'element-plus';
import { buildSearchFieldProps, setupSearchField } from '../../SearchField';
import {
  pinyinFilterData,
  PinyinFilterCallback
} from '../../../../core/CommonInternal';
import { isTransformRawId } from '../../../../core/Transform';
import { DropdownEditor } from '../../../../common/DropdownEditor';
import EditableOptionsV2 from '../../../../common/EditableOptionsV2.vue';
import { Icons } from '../../../../common/Icons';
import { getUiTheme, UiTheme } from '../../../../core/uiTheme';
import useSelectV2Filter from '../../../../common/useSelectV2Filter';

const ValueCtor = Number as any;

const props = buildSearchFieldProps(ValueCtor, {
  url: { type: String }, // 提供列表的url
  transform: { type: String }, // 变换提供列表的
  callback: {
    type: Function as PropType<PinyinFilterCallback>
  },
  callbackParams: { type: Array as PropType<string[]> },
  excludes: { type: Array as PropType<number[]> }, // 排除特定ID
  autoSearch: { type: Boolean }, // 选择变更时,自动查询
  clearable: { type: Boolean, default: true },

  editor: { type: Object as PropType<DropdownEditor> }, // 下拉列表编辑器
  editorIcon: { type: Object as PropType<DropdownEditor>, require: false },
  multiple: { type: Boolean, require: false },
  maxCollapseTags: { type: Number, default: 1 },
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
  popperClass: { type: String, require: false },
  /**
   * 下拉项宽度
   */
  popperWidth: { type: String, require: false }
} as const);

export default defineComponent({
  components: { EditableOptionsV2 },
  // extends: ElSelectV2 as any,
  props,

  setup(props, ctx) {
    return setupSearchField(
      ValueCtor,
      props,
      ctx,
      ({ submit, input }) => {
        const {
          optionsData,
          filter,
          clearFilter,
          reload,
          hasData,
          optionsList
        } = pinyinFilterData(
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
        const elSelect = ref<ComponentPublicInstance<{
          focus: () => void;
          blur: () => void;
          input: HTMLInputElement;
        }> | null>(null);

        const config = getUiTheme('multipleSelectFilter');

        // 自动查询处理
        const selectChange = () => {
          _selectChange();
          if (props.autoSearch) {
            submit();
          }
        };

        const getSelectedRef = (): Ref<any> => {
          return input;
        };

        const setSelectedValue = (value: number[]) => {
          const input = getSelectedRef();
          input.value = value;
        };
        const getSelectedValue = () => {
          const input = getSelectedRef();
          return input.value;
        };

        const slots = useSlots();

        const {
          visibleChangeHandle,
          dropListWidth,
          isNoData,
          appendSelectionOption,
          selectChange: _selectChange
        } = useSelectV2Filter(optionsData, {
          filterList: !!props?.filterList,
          editor: !!props.editor,
          clearFilter,
          elSelect,
          config,
          filter,
          multiple: props.multiple,
          retainFilterWhenSelectChange: props.retainFilterWhenSelectChange,
          setSelectedValue,
          getSelectedValue,
          footerMiddleSlot: slots.footer_middle as any,
          footerLineSlot: slots.footer_line as any,
          optionsList,
          popperWidth: props.popperWidth
        });

        const tipVisible = ref(false);
        const tipMsgRef = ref('');
        const tipVirtualRef = ref<HTMLElement>();
        let timeHandle: ReturnType<typeof setTimeout> | null = null;
        const clearShowTip = () => {
          if (timeHandle) {
            clearTimeout(timeHandle);
            timeHandle = null;
          }
          tipVisible.value = false;
        };
        const showTip = (target: HTMLElement, value: string) => {
          clearShowTip();
          timeHandle = setTimeout(() => {
            tipVirtualRef.value = target;
            tipMsgRef.value = value;
            tipVisible.value = true;
          }, 1000);
        };

        return {
          optionsData,
          filter,
          clearFilter,
          hasData,
          reload,
          selectChange,
          elSelect,
          visibleChangeHandle,
          dropListWidth,
          config,
          Icons,
          appendSelectionOption,
          disabled: props.disabled,
          isNoData,
          tipVisible,
          tipMsgRef,
          tipVirtualRef,
          clearShowTip,
          showTip,
          editorMode: props.editorMode as UiTheme['selectOptionEditorMode']
        };
      },
      // 扩展参数
      {
        defaultTranslate: (v: number | undefined) => {
          return v;
        },

        // 优先使用transform的rawId
        rawId: props.transform ? isTransformRawId(props.transform) : props.rawId
      }
    );
  }
});
</script>

<style lang="scss" scoped>
.sf-select-v2 {
  width: 100%;
  height: var(--sf-line-height);
  font-size: var(--sf-font-size);

  --el-font-size-base: var(--sf-font-size);

  :deep(.el-input) {
    --el-input-height: var(--sf-line-height);
    --el-input-icon-color: #8f959e;
  }

  :deep(.select-trigger) {
    height: var(--sf-line-height);
  }

  :deep(.el-input__wrapper) {
    height: calc(var(--sf-line-height) - 2px) !important;
    box-shadow: none;
    border-radius: var(--el-border-radius-small);
    border: 1px solid var(--sf-border-color);
    padding: 0 2px;
  }

  :deep(.el-input__wrapper:hover) {
    box-shadow: none !important;
    border-color: var(--sf-border-hover-color);
  }

  :deep(.el-input.is-focus) {
    box-shadow: none;
  }

  :deep(.el-input.is-focus .el-input__wrapper) {
    box-shadow: none !important;
    border-color: var(--sf-border-hover-color);
  }

  :deep(.el-input__prefix) {
    max-width: var(--sf-prefix-width);
    margin-right: var(--sf-prefix-right-space);
  }

  :deep(.el-input__prefix-inner) {
    display: block;
    max-width: var(--sf-prefix-width);
    overflow: hidden;
    text-overflow: ellipsis;
    text-align: left;
  }

  :deep(.el-input__prefix-inner:hover) {
    overflow: visible;
  }

  :deep(.el-input__inner) {
    padding-left: 8px;
  }

  :deep(.el-input__suffix) {
    margin-right: 8px;
  }
  :deep(.el-select-v2__selection) {
    flex-wrap: nowrap;
  }
  :deep(.el-select-v2__selected-item) {
    flex-wrap: nowrap;
    .el-select-v2__tags-text {
      max-width: 50px !important;
    }
  }
  :deep(.el-select-v2__suffix) {
    z-index: 1;
  }
  :deep(.el-select-v2__wrapper) {
    height: 100%;
  }
}
</style>

<style lang="scss">
@import '../../../../css/common.scss';

.sf-select-v2-popper {
  .select-v2-filter-input {
    pointer-events: auto;
  }
  .select-v2-bottom-buttons-container {
    padding: 0px 12px;
  }
  .select-v2-bottom-buttons {
    height: 32px;
    display: flex;
    align-items: center;
    background: #fff;
    z-index: 1;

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
  .el-select-dropdown__list {
    min-width: 179px;
  }
  &.empty-list {
    .el-select-dropdown__option-item {
      text-align: center;
      cursor: text;
      user-select: auto;
    }
  }
  .filter-container {
    margin: 5px 10px 0px 10px;
  }
  .buttons-container {
    overflow: hidden;
  }
}
</style>
