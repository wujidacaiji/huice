<template>
  <span
    v-if="visible"
    ref="cascaderRef"
    class="sf-cascader-cont sf"
    :double="doubleWidth"
  >
    <ElCascader
      ref="containerRef"
      v-model="input"
      :options="optionsData"
      :props="cascaderProps"
      :placeholder="t(placeholder!)"
      :show-all-levels="showAllLevels"
      :collapse-tags-tooltip="collapseTagsTooltip"
      :popper-class="`sf-cascader-popper ${popperClass}`"
      clearable
      filterable
      collapse-tags
      :filter-method="filterHandle"
      @expand-change="expandChangeHandle"
      v-bind="$attrs"
      @visible-change="visibleChangeHandle"
    >
      <template #default="{ node, data }">
        <span :data-key="data.value">{{ data.label }}</span>
      </template>
    </ElCascader>
  </span>
</template>

<script lang="ts">
/**
 * ### 级联查询组件
 * <warning> 当为多选时 如果某一级所有项都被选中 则在提交数据时该级数据会传null
 * <warning> name属性为一字符串数组 需注意当设置emitPath和multiple对name数组长度要求不相同
 */
import { ref, computed, Ref, PropType, defineComponent } from 'vue';
import {
  computedAsync,
  useMutationObserver,
  useElementSize
} from '@vueuse/core';
import {
  ElCascader,
  CascaderOption,
  CascaderProps,
  CascaderNode
} from 'element-plus';
import {
  buildArraySearchFieldProps,
  setupArraySearchField
} from '../SearchField';
import { toInteger, debounce, cloneDeep } from 'lodash-es';
import {
  compressMultipleValue,
  unCompressMultipleValue,
  ValueItem
} from '../../../core/cascaderCompressUtil';
import { $t } from '../../../core/i18n';
import { pinyinMatch } from '../../../core/CommonInternal';
import useCascaderVirtualList from '../../../core/useCascaderVirtualList';
import useCascaderSelectContainer from '../../../core/useCascaderSelectContainer';

const ValueCtor = (): ValueItem => {
  return undefined as any;
};

type CascaderItem = {
  label: string | undefined;
  value: number | string | undefined;
  children?: CascaderItem[];
  // 搜索时命中在第几层
  hitLevel?: number;
};

const filterValue = (optionData: CascaderOption[], fw: string) => {
  const result: Record<string, boolean> = {};
  for (const item of optionData) {
    const { label = '', value, children } = item;
    if (pinyinMatch($t(label), fw)) {
      result[`${value}`] = true;
    } else if (children?.length) {
      const _ = filterValue(children, fw);
      Object.assign(result, _);
    }
  }
  return result;
};

const accParent = (parent: CascaderItem[]) => {
  parent.reduce((a, b) => {
    a.children = [b];
    return b;
  });
  return parent[0];
};
const filterTreeListByValue = (
  optionData: CascaderOption[],
  valuesMap: Record<string, boolean>,
  parent: CascaderItem[]
): CascaderItem[] => {
  const result: CascaderItem[] = [];
  for (const item of optionData) {
    const { value, children, label } = item;
    if (valuesMap[`${value}`]) {
      if (!parent.length) {
        const _ = { ...item, hitLevel: 1 } as CascaderItem;
        result.push(_);
      } else {
        const cloneParent = cloneDeep(parent);
        const lastParentItem = cloneParent[cloneParent.length - 1];
        if (!lastParentItem.children) {
          lastParentItem.children = [];
        }
        lastParentItem.children.push(item as CascaderItem);
        const data = accParent(cloneParent);
        data.hitLevel = cloneParent.length + 1;
        result.push(data);
      }
    } else if (children?.length) {
      parent.push({ label, value });
      const _ = filterTreeListByValue(children, valuesMap, parent);
      result.push(..._);
      parent.pop();
    }
  }
  return result;
};
const filterTreeByValue = (
  optionData: CascaderOption[],
  valuesMap: Record<string, boolean>,
  parent: CascaderItem[]
): CascaderItem | undefined => {
  for (const item of optionData) {
    const { value, children, label } = item;
    if (valuesMap[`${value}`]) {
      if (!parent.length) {
        return { ...item, hitLevel: 1 } as CascaderItem;
      } else {
        const lastParentItem = parent[parent.length - 1];
        if (!lastParentItem.children) {
          lastParentItem.children = [];
        }
        lastParentItem.children.push(item as CascaderItem);
        const data = accParent(parent);
        return { ...data, hitLevel: parent.length + 1 };
      }
    } else if (children?.length) {
      parent.push({ label, value });
      const _ = filterTreeByValue(children, valuesMap, parent);
      if (_) {
        return _;
      }
      parent.pop();
    }
  }
};

const expandCascaderItem = (
  dom: HTMLElement,
  data: CascaderItem,
  level: number,
  i = 1
) => {
  if (!dom) {
    return;
  }
  if (i <= level && data.value) {
    const item = dom.querySelector(
      `.el-cascader-menu:nth-child(${i}) .el-cascader-node__label [data-key="${data.value}"]`
    ) as HTMLSpanElement;
    if (item) {
      item.dispatchEvent(new CustomEvent('click', { bubbles: true }));
      item.style.color = 'red';
      item.scrollIntoView({ behavior: 'smooth' });
      if (data.children?.length) {
        nextTick(() => {
          expandCascaderItem(dom, data.children![0], level, i + 1);
        });
      }
    }
  }
};

const clearCascaderItem = (dom: HTMLElement, data: CascaderItem) => {
  if (!dom) {
    return;
  }
  const item = dom.querySelector(
    `[data-key="${data.value}"]`
  ) as HTMLSpanElement;
  if (item) {
    item.style.color = '';
    if (data.children?.length) {
      clearCascaderItem(dom, data.children![0]);
    }
  }
};

const props = buildArraySearchFieldProps(ValueCtor, {
  /**
   * ### 级联属性 同element-plus
   * <a> https://element-plus.org/zh-CN/component/cascader.html#cascaderprops
   */
  cascaderProps: { type: Object as PropType<CascaderProps> },
  /**
   * ### 通过回调函数提供数据源
   */
  callback: {
    type: Function as PropType<
      (...args: Ref<any>[]) => Promise<CascaderOption[]>
    >
  },
  /**
   * ### 文本框描述文字
   */
  placeholder: { type: String },
  /**
   * ### 输入框中是否显示选中值的完整路径
   */
  showAllLevels: { type: Boolean, default: true },
  collapseTags: { type: Boolean, default: true },
  collapseTagsTooltip: { type: Boolean, default: true },
  /**
   * ### 组件是否双倍宽度
   */
  double: { type: Boolean },
  /**
   * ### 保持原始id类型，默认会转成number
   */
  rawId: { type: Boolean },
  /**
   * ### 是否只返回可代表当前选中项选中值得最具代表性得值
   * 如
   *   选中 a节点下的所有节点 则返回a
   *   选中 a节点下的b节点下的所有节点 则回 b
   *   选中 a节点下b节点下的c和d节点 则返回 c和d
   */
  useDeepPath: { type: Boolean, require: false },
  /**
   * ### 使用原始值 不对数据做压缩
   */
  notNeedcompress: { type: Boolean, require: false },
  /**
   * ### 弹出内容的自定义类名
   */
  popperClass: { type: String, require: false, default: '' },
  /**
   * ### 是否使用延迟渲染
   * 当下拉项较多时，点击输入框下拉展示会等到很久才展示出来
   * 这里初始仅将前20项展示出来，其他项设置visibility为hidden，根据滚动位置设置下拉项的展示隐藏
   */
  useVirtualList: { type: Boolean, require: false, default: false },
  /**
   * ### 是否展示全选/反选按钮
   */
  showSelectButton: { type: Boolean, require: false, default: false },
  /**
   * ### 是否展示 过滤 输入框
   * 默认只会将第一个搜索结果高亮
   */
  showFilterInput: { type: Boolean, require: false, default: false },
  /**
   * ### 是否过滤出全部结果 通过在搜索框中回车下一个搜索结果获得焦点
   *<warning> 可能会卡
   */
  filterAllItems: { type: Boolean, require: false, default: false }
} as const);

export default defineComponent({
  extends: [ElCascader],
  props,
  setup(props, ctx) {
    let list: CascaderOption[] = [];
    return setupArraySearchField(
      ValueCtor,
      props,
      ctx,
      ({ input }) => {
        let optionsData: Ref<CascaderOption[]> | undefined;
        if (!props.callback) {
          optionsData = undefined;
        } else {
          function fixCascaderOption(node: CascaderOption) {
            if (props.rawId) return;
            node.value = toInteger(node.value);
            if (!node.children) return;

            node.children.map(fixCascaderOption);
          }

          optionsData = computedAsync(async () => {
            const res = await props.callback!();
            res.map(fixCascaderOption);
            list = res;
            return res;
          });
        }

        // 双倍宽度
        const doubleWidth = props.double ? '' : undefined;

        // 计算tag宽度
        const cascaderRef = ref<HTMLElement>();
        const numTagRef = ref<HTMLElement | null>();

        useMutationObserver(
          cascaderRef,
          () => {
            const child = cascaderRef.value?.querySelector(
              '.el-tag:not(.is-closable)'
            );

            numTagRef.value = child as HTMLElement;
          },
          {
            attributes: true,
            subtree: true,
            childList: true
          }
        );

        const { width: numTagWidth } = useElementSize(numTagRef);
        const numTagWidthPx = computed(() => {
          if (!numTagRef.value) return '0px';

          return numTagWidth.value + 40 + 'px';
        });

        const filterHandle = (node: CascaderNode, word: string) => {
          return pinyinMatch($t(node.text), word);
        };

        const { containerRef, expandChangeHandle } = useCascaderVirtualList(
          props.useVirtualList,
          {
            virtualListClassName: 'sf-cascader-virtual-list-wrap'
          }
        );

        const isShownPanel = ref(false);
        const visibleChangeHandle = (isShown: boolean) => {
          isShownPanel.value = isShown;
        };
        const filteredTotalNum = ref(0);

        if (props.showSelectButton || props.showFilterInput) {
          let preFilterResult: CascaderItem | null = null;
          let filteredListItem: CascaderItem[] = [];
          const _filterHandle = (fw = '', enterNum = 0) => {
            if (preFilterResult) {
              clearCascaderItem(
                containerRef.value?.cascaderPanelRef,
                preFilterResult
              );
            }
            if (!fw.trim()) {
              return;
            } else {
              let result: CascaderItem | undefined = undefined;
              const originOptionData = optionsData?.value || [];
              const filteredValue = filterValue(originOptionData, fw);

              if (!enterNum && props.filterAllItems) {
                filteredListItem = filterTreeListByValue(
                  originOptionData,
                  filteredValue,
                  []
                );
                filteredTotalNum.value = filteredListItem.length;
              }

              if (!props.filterAllItems) {
                result = filterTreeByValue(originOptionData, filteredValue, []);
              } else {
                const num = filteredListItem.length
                  ? enterNum % filteredListItem.length
                  : 0;
                result = filteredListItem[num];
              }

              if (result) {
                nextTick(() => {
                  expandCascaderItem(
                    containerRef.value?.cascaderPanelRef,
                    result,
                    result.hitLevel || 0
                  );
                  preFilterResult = result;
                });
              }
            }
          };
          const filterHandle = debounce(_filterHandle, 300);
          useCascaderSelectContainer<ValueItem>({
            cascaderRef: containerRef,
            cascaderProps: props.cascaderProps,
            getOptionData() {
              return optionsData?.value || [];
            },
            getSelectedList() {
              return input.value || [];
            },
            setSelected(data: ValueItem[]) {
              input.value = data;
            },
            showSelectButton: props.showSelectButton,
            showFilterInput: props.showFilterInput,
            filterHandle,
            isShownPanel,
            filterAllItems: props.filterAllItems,
            filteredTotalNum
          });
        }

        return {
          optionsData,
          doubleWidth,
          cascaderRef,
          numTagWidthPx,
          t: $t,
          filterHandle,
          popperClass: props.popperClass,
          containerRef,
          expandChangeHandle,
          visibleChangeHandle
        };
      },
      {
        defaultTranslate(v) {
          if (props.notNeedcompress) {
            return v?.[0];
          }
          if (!props.cascaderProps?.multiple) {
            return v as any;
          }
          const realValue = v?.[0];
          if (!realValue) {
            return realValue;
          }
          if (props.cascaderProps?.emitPath === false) {
            return realValue;
          }
          const result = unCompressMultipleValue(
            realValue as unknown as ValueItem[][],
            list,
            props.useDeepPath
          );
          return result;
        },

        // 格式转换
        valueTranslate: (v: any, { optionsData }) => {
          if (props.notNeedcompress) {
            return [v];
          }
          /**
           * 此处 v 类型
           *   multiple=true
           *      emitPath=true
           *        二维数组 数组子项每一项为完整路径数组 [[130000, 130100, 130102],[130000, 130100, 130103]]
           *      emitPath=false
           *        一维数组 数组每一项为路径最后一个节点数据 [130102,130103]
           *   multiple=false
           *      emitPath=true
           *        一维数组 数组多个子项 每一项为完整路径code [130000, 130100, 130102]
           *      emitPath=false
           *        单个值 130102
           * 组件使用的 setupArraySearchField 方法，所以传入进来的name为一数组 之后解构v数组将对应的值赋值到对应的name中
           *  类似 [name, name2, name3] = v
           * 所以需先返回 emitPath==false情况，以使 multiple=false 的v转为为数组 供name解构
           */

          if (props.cascaderProps?.emitPath === false) {
            return [v];
          }
          // 单选不用处理
          if (!props.cascaderProps?.multiple) {
            return v;
          }
          const result = compressMultipleValue(
            v,
            optionsData?.value,
            props.useDeepPath
          );
          return [result];
        }
      }
    );
  }
});
</script>

<style lang="scss" scoped>
.sf-cascader-cont {
  height: var(--sf-line-height);
  font-size: var(--sf-font-size);

  :deep(.el-cascader) {
    width: 100%;
  }

  :deep(.el-input) {
    height: var(--sf-line-height);

    --el-input-height: calc(var(--sf-line-height) - 2px);
    --el-font-size-base: var(--sf-font-size);
    --el-input-icon-color: #8f959e;
  }

  :deep(.el-input__wrapper) {
    box-shadow: none;
    box-sizing: border-box;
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
    padding-left: 12px;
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

  .el-select + .el-icon {
    margin-left: 8px;
  }

  :deep(.el-cascader__tags) {
    width: calc(100% - 24px);
    overflow: hidden;
    flex-wrap: nowrap;

    .el-tag.is-closable {
      width: calc(100% - v-bind(numTagWidthPx));
    }

    .el-tag:not(.is-closable) + .el-cascader__search-input {
      display: none;
    }
  }
}

.sf-cascader-cont[double] {
  grid-column-start: span 2;
}
</style>

<style lang="scss" data-role="global-style">
.sf-cascader-virtual-list-wrap {
  .el-cascader-menu {
    [role='menuitem'] {
      &:nth-child(n + 20) {
        visibility: hidden;
      }
    }
  }
}
.sf-cascader-popper {
  .buttons-container {
    > div {
      padding: 0 12px;
      height: 32px;
      display: flex;
      border-top: 1px solid var(--easy-dividing-line-bg-color, #e9e9ea);
      align-items: center;
      min-width: 600px;
      .reset {
        margin-left: auto;
      }
      .filter-input {
        width: 200px;
        margin-inline: 10px;
        height: 28px;
      }
      .hide {
        display: none;
      }
    }
  }
}
</style>
