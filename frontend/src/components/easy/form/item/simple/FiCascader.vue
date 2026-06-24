<template>
  <ElFormItem
    :prop="name"
    :label="$t(label)"
    :double="doubleWidth"
    class="fi-cascader"
    ref="formItemRef"
  >
    <ElCascader
      v-model="value"
      v-bind="$attrs"
      :options="optionsData"
      :props="props.props"
      :placeholder="placeholder"
      :clearable="clearable"
      :show-all-levels="showAllLevels"
      :disabled="disabled"
      :popper-class="`sf-cascader-popper ${popperClass}`"
      filterable
      collapse-tags
      :filter-method="filterHandle"
      ref="containerRef"
      @expand-change="expandChangeHandle"
      @change="changeHandle"
    />

    <HelpIcon :help="help" />
  </ElFormItem>
</template>

<script lang="ts" setup>
/**
 * ### 级联组件
 * 传入未指定属性会透传到 ElCascader 组件中
 */
import { computed, Ref } from 'vue';
import { computedAsync } from '@vueuse/core';
import {
  ElFormItem,
  ElCascader,
  CascaderOption,
  CascaderProps,
  CascaderNode
} from 'element-plus';
import { useShareData } from '../../../core/SharedData';
import HelpIcon from '../../../common/HelpIcon.vue';
import { toInteger } from 'lodash-es';
import { $t } from '../../../core/i18n';
import {
  compressMultipleValue,
  unCompressMultipleValue,
  ValueItem
} from '../../../core/cascaderCompressUtil';
import { pinyinMatch } from '../../../core/CommonInternal';
import useCascaderVirtualList from '../../../core/useCascaderVirtualList';
import { PlainObject } from '../../../core/types';
import useCascaderSelectContainer from '@/components/easy/core/useCascaderSelectContainer';

const props = withDefaults(
  defineProps<{
    /**
     * ### post参数名
     */
    name: string[];
    /**
     * ### 表单项中文名称
     */
    label: string;
    /**
     * ### 级联属性 同element-plus
     * <a> https://element-plus.org/zh-CN/component/cascader.html#cascaderprops
     */
    props?: CascaderProps;
    /**
     * ### 通过回调函数提供数据源
     */
    callback?: (...args: Ref<any>[]) => Promise<CascaderOption[]>;
    /**
     * ### 回调函数的参数名
     * <warning>数据是从form model的同名key中获取
     */
    callbackParams?: string[];
    /**
     * ### 文本框描述文字
     */
    placeholder?: string;
    /**
     * ### 输入框中是否显示选中值的完整路径
     */
    showAllLevels?: boolean;
    /**
     * ### 是否保持原始id类型，默认会转成number
     */
    rawId?: boolean;
    /**
     * ### 当选中值为0时是否转换为undefined
     * <warning> 字符串0也适用
     */
    zeroToUndefined?: boolean;
    /**
     * ### 组件是否双倍宽度
     */
    double?: boolean;
    /**
     * ### 帮助信息
     */
    help?: string;
    /**
     * ### 是否只返回可代表当前选中项选中值得最具代表性得值
     * 如
     *   选中 a节点下的所有节点 则只返回a
     *   选中 a节点下的b节点下的所有节点 则只返回 b
     *   选中 a节点下b节点下的c和d节点 则返回 c和d
     */
    useDeepPath?: boolean;
    /**
     * ### 是否可清除
     */
    clearable?: boolean;
    /**
     * ### 是否禁用
     */
    disabled?: boolean;
    /**
     * ### 弹出内容的自定义类名
     */
    popperClass?: string;
    /**
     * ### 是否使用延迟渲染
     * 当下拉项较多时，点击输入框下拉展示会等到很久才展示出来
     * 这里初始仅将前20项展示出来，其他项设置visibility为hidden，根据滚动位置设置下拉项的展示隐藏
     */
    useVirtualList?: boolean;
    /**
     * ### 当选中的值不在下拉项中时是否清空当前值
     * 暂时仅对单选
     */
    clearWhenValueOutOptions?: boolean;
    /**
     * ### 多选情况下 在修改级联项时 不压缩值
     * 压缩情况下 修改model 有时候选择某项后 展示组件会跳转到别的项
     */
    notcompressMultipleValue?: boolean;
    /**
     * ### 多选情况下，修改级联时， 不解压缩
     */
    notUnCompressMultipleValue?: boolean;
    /**
     * ### 是否展示全选/反选按钮
     */
    showSelectButton?: boolean;
  }>(),
  {
    clearable: true,
    showAllLevels: true,
    disabled: false,
    popperClass: '',
    notcompressMultipleValue: false
  }
);

const model = useShareData('form', 'model');
// eslint-disable-next-line vue/no-setup-props-destructure
const name = props.name;

// 在form中注册
name.forEach((n) => useShareData('form', 'items').$(n)(true));

function toValue(v: any) {
  if (props.rawId) return v;
  return toInteger(v);
}

// 下拉项的值为integer, 如果传进来是字符串, 转成int
const value = computed({
  get() {
    if (!props.props?.multiple) {
      const v: number[] = [];
      for (let i = 0; i < name.length; i++) {
        if (
          model[name[i]] === undefined ||
          (model[name[i]] == 0 && props.zeroToUndefined)
        ) {
          break;
        }
        v.push(toValue(model[name[i]]));
      }
      return v;
    }
    if (props.props.emitPath === false) {
      return model[name[0]];
    }
    if (!props.notUnCompressMultipleValue) {
      const result = unCompressMultipleValue(
        model[name[0]] as unknown as ValueItem[][],
        optionsData?.value,
        props.useDeepPath
      );
      return result;
    }
    return model[name[0]];
  },

  set(v: number[] | ValueItem[][]) {
    if (!props.props?.multiple) {
      for (let i = 0; i < name.length; i++) {
        model[name[i]] = v?.[i];
      }
    } else {
      if (props.props.emitPath === false) {
        model[name[0]] = v;
        return;
      }
      if (!props.notcompressMultipleValue) {
        const result = compressMultipleValue(
          v as ValueItem[][],
          optionsData?.value,
          props.useDeepPath
        );
        model[name[0]] = result;
      } else {
        model[name[0]] = v;
      }
    }
  }
});

///////////////////////
const nodeValueMap: PlainObject = {};
const hasFetchedData = ref(false);
const optionsData: Ref<CascaderOption[]> | undefined = (() => {
  if (!props.callback) {
    return undefined;
  }

  let args: Ref<any>[] = [];

  if (props.callbackParams && props.callbackParams.length) {
    args = props.callbackParams!.map((n) => computed(() => model[n]));
  }

  function fixCascaderOption(node: CascaderOption) {
    if (props.rawId) {
      if (!props.clearWhenValueOutOptions) {
        return;
      }
      if (!node.children?.length) {
        nodeValueMap[node.value!] = 'leaf';
        return;
      }
      nodeValueMap[node.value!] = 'root';
      node.children.map(fixCascaderOption);
    }
    node.value = toInteger(node.value);
    if (!node.children?.length) {
      nodeValueMap[node.value!] = 'leaf';
      return;
    }
    nodeValueMap[node.value!] = 'root';
    node.children.map(fixCascaderOption);
  }

  return computedAsync(async () => {
    const res = await props.callback!(...args);
    res.map(fixCascaderOption);
    hasFetchedData.value = true;
    return res;
  });
})();

const filterHandle = (node: CascaderNode, word: string) => {
  // 筛选时组件会在级联中间插入 /，此时将其忽略掉
  return pinyinMatch($t(node.text?.replaceAll('/', '')), word);
};

const formItemRef = ref();
const changeHandle = () => {
  nextTick(() => {
    const input = formItemRef.value?.$el.querySelector(
      '.el-cascader__search-input'
    );
    input?.focus();
  });
};

// 双倍宽度
const doubleWidth = props.double ? '' : undefined;

const { containerRef, expandChangeHandle } = useCascaderVirtualList(
  props.useVirtualList,
  {
    virtualListClassName: 'fi-cascader-virtual-list-wrap'
  }
);
// 增减全选/反选按钮
if (props?.showSelectButton) {
  useCascaderSelectContainer<ValueItem>({
    cascaderRef: containerRef,
    cascaderProps: props.props,
    getOptionData() {
      return optionsData?.value || [];
    },
    getSelectedList() {
      // 选中时不进行解压缩的，全选反选时补充一次解压缩
      if (props.notcompressMultipleValue) {
        const result = unCompressMultipleValue(
          model[name[0]] as unknown as ValueItem[][],
          optionsData?.value,
          props.useDeepPath
        );
        return (result || []) as unknown as ValueItem[];
      }
      return (value.value || []) as ValueItem[];
    },
    setSelected(data: ValueItem[]) {
      model[name[0]] = data;
    }
  });
}

const clearModelValue = () => {
  for (const name of props.name) {
    model[name] = undefined;
  }
};
const clearWhenValueOutOptions = () => {
  if (!props.clearWhenValueOutOptions) {
    return;
  }
  if (!props.props?.multiple) {
    for (let i = 0; i < props.name.length; i++) {
      const name = props.name[i];
      const preName = props.name[i - 1];
      const currentValue = model[name];
      const preValue = model[preName];
      // 当遍历的元素是子元素 则正常展示 无需校验下一级
      if (nodeValueMap[currentValue] == 'leaf') {
        for (let index = i + 1; index < props.name.length; index++) {
          const _name = props.name[index];
          model[_name] = undefined;
        }
        return;
      }
      // 当值不在节点中 同时父节点不是子节点 则说明该节点无效 删除整个值
      if (!nodeValueMap[currentValue] && nodeValueMap[preValue] !== 'leaf') {
        clearModelValue();
        return;
      }
    }
  }
};

const watchedName = props.name.map((name) => () => model[name]);
watch([hasFetchedData, ...watchedName], () => {
  if (!hasFetchedData.value) {
    return;
  }
  clearWhenValueOutOptions();
});

defineExpose({
  getCheckedNodes: () => containerRef.value?.getCheckedNodes(),
  compressMultipleModelValue() {
    if (!props.notcompressMultipleValue) {
      return;
    }
    const result = compressMultipleValue(
      model[name[0]] as ValueItem[][],
      optionsData?.value,
      props.useDeepPath
    );
    model[name[0]] = result;
  }
});
</script>

<style lang="scss" scoped>
@import './common.scss';
.fi-cascader {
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
  :deep(.el-cascader__tags) {
    width: calc(100% - 24px);
    overflow: hidden;
    flex-wrap: nowrap;

    .el-cascader__search-input {
      min-width: 0;
    }

    // .el-tag:not(.is-closable) + .el-cascader__search-input {
    //   display: none;
    // }
  }
  :deep(.el-cascader) {
    @include fi_container_width;
  }
}

.fi-cascader[double] {
  grid-column-start: span 2;
}
</style>

<style lang="scss" data-role="global-style">
.fi-cascader-virtual-list-wrap {
  .el-cascader-menu {
    [role='menuitem'] {
      &:nth-child(n + 20) {
        visibility: hidden;
      }
    }
  }
}
</style>
