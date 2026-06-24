<template>
  <ElFormItem
    :prop="name"
    :label="$t(label)"
    :double="doubleWidth"
    class="fi-select"
  >
    <ElSelect
      v-model="value"
      v-bind="$attrs"
      filterable
      :clearable="clearable"
      remote
      :remote-method="remoteMethod"
      :loading="loading"
      @change="valueChange"
      @visible-change="visibleChange"
    >
      <EditableOptions :options-data="options" :editor="editor">
        <slot />
      </EditableOptions>
    </ElSelect>

    <HelpIcon :help="help" />
  </ElFormItem>
</template>

<script lang="ts" setup>
/**
 * ### 远程下拉组件
 * 传入未指定属性会透传到 ElSelect 组件中
 */
import { ref } from 'vue';
import { ElFormItem, ElSelect } from 'element-plus';
import { useShareData } from '../../../core/SharedData';
import { getLayout, saveLayout } from '../../../core/LayoutPersistent';
import { DropdownEditor } from '../../../common/DropdownEditor';
import EditableOptions from '../../../common/EditableOptions.vue';
import HelpIcon from '../../../common/HelpIcon.vue';
import { IdLabelList } from '../../../core/types';
import { toInteger, isString, isObject } from 'lodash-es';
import { $t } from '../../../core/i18n';

type Callback = (query: string) => IdLabelList;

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
     * ### 回显的文字字段
     */
    textField: string;
    /**
     * ### 通过回调函数提供数据源
     */
    callback: Callback;
    /**
     * ### 保持id类型不变, 默认会转成number
     */
    rawId?: boolean;
    /**
     * ### 下拉列表编辑器
     */
    editor?: DropdownEditor;
    /**
     * ### 是否当选择值为0时不向后端发送数据
     */
    zeroIsUndefined?: boolean;
    /**
     * ### 是否保存上一次的记录
     */
    persist?: boolean;
    /**
     * ### 组件是否双倍宽度
     */
    double?: boolean;
    /**
     * ### 帮助说明
     */
    help?: string;
    /**
     * ### 是否可清除
     */
    clearable?: boolean;
  }>(),
  {
    clearable: true
  }
);

const formName = useShareData('form', 'name');
const model = useShareData('form', 'model');
// eslint-disable-next-line vue/no-setup-props-destructure
const name = props.name;
// eslint-disable-next-line vue/no-setup-props-destructure
const textField = props.textField;

// 设置默认值
if (model[name] === undefined || (props.zeroIsUndefined && model[name] == 0)) {
  const persistValue = props.persist
    ? getLayout('form', ['fi', formName, name], undefined, isObject)
    : undefined;

  if (persistValue) {
    model[name] = persistValue.id;
    model[textField] = persistValue.label;
  }
}

// 在form中注册
useShareData('form', 'items').$(name)({
  persist: () => {
    if (props.persist) {
      const data = { id: model[name], label: model[textField] };
      saveLayout('form', ['fi', formName, name], data);
    }
  }
});

const value = ref(
  model[textField] // 显示文本字段
);

let cache: IdLabelList = [];
const options = ref<IdLabelList>([]);
const loading = ref(false);

let loaded = false;
function visibleChange(visible: boolean) {
  if (visible && !loaded) {
    remoteMethod('');
  }
}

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

    cache = res as any;

    options.value = res as any;
    loaded = true;
  } finally {
    loading.value = false;
  }
};

async function valueChange(val: any) {
  // 查找文本, 更新rowData
  const label = cache.find((e) => e.id == val)?.label ?? '';
  cache = [];
  model[textField] = label;
  model[name] = props.rawId ? toInteger(val) : val;
}

// 双倍宽度
const doubleWidth = props.double ? '' : undefined;
</script>

<style lang="scss" scoped>
@import './common.scss';
.fi-select {
  height: var(--fi-line-height);
  font-size: var(--fi-font-size);

  :deep(.el-input) {
    height: var(--fi-line-height);

    --el-input-height: calc(var(--fi-line-height) - 2px);
    --el-font-size-base: var(--fi-font-size);
    --el-input-icon-color: #8f959e;
  }

  :deep(.el-input__wrapper) {
    box-shadow: none;
    border-radius: var(--fi-border-radius);
    border: 1px solid var(--fi-border-color);
    padding-top: 0;
    padding-bottom: 0;
  }

  :deep(.el-input__wrapper:hover) {
    box-shadow: none !important;
    border-color: var(--fi-border-hover-color);
  }

  :deep(.el-input.is-focus) {
    box-shadow: none;
  }

  :deep(.el-input.is-focus .el-input__wrapper) {
    box-shadow: none !important;
    border-color: var(--fi-border-hover-color);
  }

  :deep(.el-input__prefix) {
    max-width: var(--fi-prefix-width);
    margin-right: var(--fi-prefix-right-space);
    padding-left: 12px;
  }

  :deep(.el-input__prefix-inner) {
    display: block;
    max-width: var(--fi-prefix-width);
    overflow: hidden;
    text-overflow: ellipsis;
    text-align: left;
  }

  :deep(.el-input__prefix-inner:hover) {
    overflow: visible;
  }

  .el-select + .el-icon {
    margin-left: 8px;
  }
  :deep(.el-select) {
    @include fi_container_width;
  }
}

.fi-select[double] {
  grid-column-start: span 2;
}
</style>
