<template>
  <span v-if="visible" class="sf">
    <ElSelect
      ref="elSelect"
      v-model="input"
      class="sf-select"
      popper-class="sf-popper"
      :clearable="clearable"
      :placeholder="t(label)"
      filterable
      remote
      :allow-create="allowCreate"
      :remote-method="remoteMethod"
      :loading="loading"
      @visible-change="visibleChange"
      @change="autoSearchHandle"
      remote-show-suffix
    >
      <EditableOptions :options-data="options" :editor="editor" />
    </ElSelect>
  </span>
</template>

<script lang="ts">
/**
 * ### 远程下拉查询组件
 * <warning> 请优先使用 SfMselect/SfSelect 组件
 */
import {
  ref,
  PropType,
  nextTick,
  defineComponent,
  ComponentPublicInstance
} from 'vue';
import { ElSelect } from 'element-plus';
import { buildSearchFieldProps, setupSearchField } from '../../SearchField';
import { DropdownEditor } from '../../../../common/DropdownEditor';
import EditableOptions from '../../../../common/EditableOptions.vue';
import { IdLabelList } from '../../../../core/types';
import { isString } from 'lodash-es';
import { $t } from '../../../../core/i18n';
const ValueCtor = Number;

type Callback = (query: string) => IdLabelList;

const props = buildSearchFieldProps(ValueCtor, {
  /**
   * ### 获取下拉数据的函数
   */
  callback: {
    type: Function as PropType<Callback>,
    required: true
  },
  /**
   * ### 选择变更时,是否发起列表查询
   */
  autoSearch: { type: Boolean },
  /**
   * ### 选中内容是否可清除
   */
  clearable: { type: Boolean, default: true },
  /**
   * ### 下拉列表编辑器
   */
  editor: { type: Object as PropType<DropdownEditor> }, // 下拉列表编辑器
  /**
   * ### 是否支持自动创建条目
   */
  allowCreate: { type: Boolean, default: false }
} as const);

export default defineComponent({
  components: { EditableOptions },
  extends: ElSelect as any,
  props,

  setup(props, ctx) {
    return setupSearchField(
      ValueCtor,
      props,
      ctx,
      ({ submit }) => {
        const options = ref<IdLabelList>([]);
        const loading = ref(false);

        let loaded = false;
        const visibleChange = (visible: boolean) => {
          if (visible && !loaded) {
            remoteMethod('');
          }
        };

        // 调用远程接口查询列表
        const remoteMethod = async (query: string) => {
          loading.value = true;

          try {
            let res = await props.callback(query);
            if (!res) {
              res = [];
            }

            // 最多100条
            res = res.length > 100 ? res.slice(0, 100) : res;
            // 将 string[] 转成IdLabelList
            if (res.length > 0 && isString(res[0])) {
              res = res.map((e) => ({ id: e, label: e })) as any;
            }

            options.value = res as any;
            loaded = true;
          } finally {
            loading.value = false;
          }
        };

        let elSelect = ref<ComponentPublicInstance<{
          focus: () => void;
          blur: () => void;
          input: HTMLInputElement;
        }> | null>(null);

        // 自动查询处理
        const autoSearchHandle = () => {
          const input = elSelect.value!.input;
          if (input) {
            nextTick(() => {
              // 清空输入框
              input.value = '';
              input.dispatchEvent(new Event('input'));
            });
          }

          if (props.autoSearch) {
            submit();
          }
        };

        return {
          options,
          visibleChange,
          remoteMethod,
          autoSearchHandle,
          elSelect,
          t: $t
        };
      },
      // 扩展参数
      {
        defaultTranslate: (v: number | undefined) => {
          return v;
        }
      }
    );
  }
});
</script>

<style lang="scss" scoped>
.sf-select {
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
    border-radius: var(--sf-border-radius);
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
}
</style>

<style>
/* dropdown部分被传送到了body,使不了scoped */

/* .sf-popper .el-select-dropdown__item
{
	font-size: 14px;
} */
</style>
