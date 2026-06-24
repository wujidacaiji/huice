<!--搜索总容器-->
<template>
  <div class="sp-cont">
    <slot />
  </div>
</template>

<script setup lang="ts">
/**
 * ### 搜索总容器
 */
import { onMounted, reactive, nextTick, ref, readonly } from 'vue';
import { shareData, protectedReactive } from '../core/SharedData';
import { getLayout, saveLayout, deleteLayout } from '../core/LayoutPersistent';
import { cloneDeep } from 'lodash-es';
import { PlainObject } from '../core/types';
import { getUiTheme } from '../core/uiTheme';
import { LayoutItem } from './condition/type';
import AbstractQueryParam from './AbstractQueryParam';
import { getFieldDefaultConfig } from '../core/LayoutPersistentAsync';

// 属性定义
const props = withDefaults(
  defineProps<{
    /**
     * ### 查询面板名称
     * <warning> 请确保各个页面该名称不重复
     * <warning> 查询条件/按钮/表格列配置等信息的缓存会和该属性绑定
     */
    name: string;
    /**
     * ### 首次打开时是否自动执行查询
     */
    autoSearch?: boolean;
    /**
     * ### 表格数据查询前的钩子函数
     * 对于查询前参数处理等可在该钩子中做处理
     */
    // eslint-disable-next-line vue/require-default-prop
    before?: (sp: PlainObject) => void;
    /**
     * ### 表格数据查询完成后的钩子函数
     */
    // eslint-disable-next-line vue/require-default-prop
    after?: (sp: PlainObject) => void; // 查询后回调
    /**
     * ### 是否使用popup模式查询
     * 如果为使用popup模式查询则show字段不再影响组件的显示与隐藏 一直保持显示
     * 同时show为false的查询条件展示在popup弹窗中
     */
    usePopupMode?: boolean;
    showCollapseConditionButton?: boolean;
  }>(),

  // 属性默认值
  {
    autoSearch: true,
    usePopupMode: () => getUiTheme('searchConditionMode') == 'popup'
  }
);

const resetParams = (optons?: OptType) => {
  prevSearchParams.value = undefined;

  const regionGetter = searchParams.$region;
  // 重置所有input条件
  // eslint-disable-next-line @typescript-eslint/no-unused-vars

  const notRestRegion: (string | undefined)[] = ['mid-reset-only', 'not-reset'];
  for (let [_, item] of Object.entries(fieldInterfaceMap)) {
    const name = Array.isArray(item.name) ? item.name[0] : item.name;
    if (
      optons?.excludesMidResetOnly &&
      notRestRegion.includes(regionGetter(name))
    ) {
      continue;
    }
    item.reset?.();
  }
};
type OptType = {
  excludesMidResetOnly?: boolean; // mid-reset-only内的数据，不清空
};
const resetCommand = async (optons?: OptType) => {
  resetParams(optons);
  await searchCommand();
};

// 暴露方法
defineExpose({
  /**
   * ### 表格数据重新请求方法
   */
  search: (keepPage?: boolean) => searchCommand(keepPage),
  /**
   * ### 获取当前查询参数方法
   */
  param: (name?: string) => {
    const sp = AbstractQueryParam.transformQueryValue(searchParams, {
      from: 'getParam',
      key: name
    });
    if (name) return sp[name];
    return { ...sp };
  },
  /**
   * ### 获取上一次查询参数方法
   */
  usedParams: () => readonly(prevSearchParams),
  /**
   * ### 设置查询参数方法
   * <warning> 若查询组件设置unset属性则对应的参数项设置不生效
   */
  setParams: (params: PlainObject, autoSearch?: boolean) => {
    return setAndQueryCommand(params, !autoSearch);
  },
  reset: resetCommand,
  resetParams: resetParams
});

// 查询参数
const searchParams = protectedReactive();

// 分页参数
const pagination = reactive({ page: 0, size: 50, showTotal: true });

// 由SearchTable注册下来，包含{execute:/*执行查询*/}
const searchTable = protectedReactive<{
  execute?: (sp: PlainObject, keepPage?: boolean) => void;
}>();

// 上一次的查询条件
const prevSearchParams = ref<PlainObject | undefined>();

const loading = ref(false);

const searchCommand = (keepPage?: boolean /*保存页码不变 */) => {
  // 页码复位
  if (!keepPage) {
    pagination.page = 1;
  }

  return nextTick(async () => {
    // 翻页时, 不能因为修改了查询条件就是使用新查询
    if (keepPage === true && prevSearchParams.value) {
      const sp: PlainObject = {};
      for (let key of Object.keys(searchParams)) {
        sp[key] = prevSearchParams.value[key];
      }

      await props.before?.(sp);
      try {
        loading.value = true;
        await searchTable.execute?.(sp, keepPage);
      } finally {
        loading.value = false;
      }
      if (props.after) {
        await nextTick(async () => await props.after?.(sp));
      }
      return;
    }

    let sp = AbstractQueryParam.transformQueryValue(searchParams, {
      from: 'startSearch'
    });
    await props.before?.(sp);
    sp = AbstractQueryParam.transformQueryValue(searchParams, {
      from: 'beforeSearch'
    });
    try {
      loading.value = true;
      await searchTable.execute?.(sp, keepPage);
    } finally {
      loading.value = false;
    }

    // 保存本次查询
    prevSearchParams.value = cloneDeep(sp);
    if (props.after) {
      await nextTick(async () => await props.after?.(sp));
    }

    // 保存搜索条件
    // eslint-disable-next-line @typescript-eslint/no-unused-vars
    for (let [_, item] of Object.entries(fieldInterfaceMap)) {
      item.persist?.();
    }
  });
};

////////////////////////////////////////////////////////
// 从持久化中加载字段是否显示
const fieldShowMap = new Map<string, boolean>();
(function () {
  const items = getLayout<LayoutItem[]>(
    'search',
    ['fields', props.name],
    [],
    (v) => !!v.push
  );

  items.forEach((e) => fieldShowMap.set(e.id, e.show));
})();

// 用于子元素注册, 执行重新搜索条件
const control = protectedReactive<{
  move?: (name: string, index: number) => void;
  reload?: (defaultTempMap?: Map<string, number>) => void;
  sorted?: () => { name: string; label: string }[];
  fixedPosition?: (fixed: boolean) => void;
  getFixedPosition?: () => boolean;
}>();

function saveLayoutData() {
  saveLayout(
    'search',
    ['fields', props.name],

    control
      .sorted?.()
      .map((e) => ({ id: e.name, show: fieldShowMap.get(e.name) !== false }))
  );
}

// field 提供的接口
interface FieldInterface {
  label: string; // 字段名
  name: string | string[]; // 注册name
  hideNotify: (hidden: boolean) => void; // 隐藏通知
  reset: () => void; // 重置输入
  set: (val: any, params: PlainObject) => void; // 设置参数
  persist?: () => void; // 保持搜索条件
  defaultHide?: boolean; // 默认隐藏
}

// 用于触发变更重算
const fieldChangeRef = ref(0);

const fieldInterfaceMap: Record<string, FieldInterface> = protectedReactive(
  {},
  (name: string, field: FieldInterface) => {
    if (!field) {
      return;
    }

    let show = fieldShowMap.get(name);
    if (show === undefined) {
      show = !field.defaultHide;
      fieldShowMap.set(name, !!show);
      field.hideNotify(!props.usePopupMode && !show);
      ++fieldChangeRef.value;
      return;
    }

    field.hideNotify(!props.usePopupMode && !show);
  }
);

// 隐藏项
const isHidden = function (name: string) {
  // eslint-disable-next-line @typescript-eslint/ban-ts-comment
  // @ts-ignore
  return [fieldChangeRef.value] && fieldShowMap.get(name) === false;
};

const showItem = (name: string, visible: boolean, save = true) => {
  if (name) {
    fieldShowMap.set(name, visible);

    fieldInterfaceMap[name]?.hideNotify?.(!props.usePopupMode && !visible);
    ++fieldChangeRef.value;
  }

  if (save) {
    saveLayoutData();
  }
};

let originShortcutParams: PlainObject | null = null;
const setAndQueryCommand = async (
  params: PlainObject,
  notSearch?: boolean,
  fullSet?: boolean
) => {
  /**
   * 此处params参数未必同查询条件中的参数一致
   * 暴露出去的setParams方法也会调用此方法，但是setParams只会传入欲修改的参数，而不是完整的参数
   *
   * 存在一个bug，当组件为多个name的组件，如sf-number-range组件，此时若值输入最大值没填最小值，由于组件注册是根据组件name中的第一个值注册的
   * 所以会导致只输入最大值没输入最小值时找不到注册的组件，从而导致快捷筛选回填失败，此时通过searchParams将全部查询条件key设置为undefined来实现该问题修复
   * 通过regionGetter方法返回值确定哪些key不应被设置为undefined 如隐藏项/顶部异常快捷筛选项
   */
  if (fullSet) {
    const regionGetter = searchParams.$region;
    const allParams = Object.keys(searchParams).reduce((obj, key) => {
      /**
       * 此处调用 regionGetter 方法目的在于当点击自定义快捷筛选项的时候 应将默认插槽里的数据置为undefined
       * 但如顶部的快捷少选项（有供应商/无供应商等）不做修改，因为这些项本身不会保存到自定义快捷项中
       */
      /**
       * mid/mid-reset-only/not-reset
       * mid/mid-reset-only 都会在点击快捷筛选时清空当前输入内容 但不会清除 not-reset 区的内容
       * 保存快捷筛选时会保存mid区的内容 但不保存 mid-reset-only/not-reset 区的内容
       * 取消快捷筛选会清除 mid 区的内容 但不会清除 mid-reset-only/not-reset 区的内容
       */
      if (regionGetter(key) == 'mid' || regionGetter(key) == 'mid-reset-only') {
        obj[key] = undefined;
      }
      return obj;
    }, {} as PlainObject);

    params = {
      ...allParams,
      ...params
    };
  }
  originShortcutParams = params;
  for (let [name, val] of Object.entries(params)) {
    fieldInterfaceMap[name]?.set(val, params);
  }

  if (!notSearch) {
    await searchCommand();
  }
  originShortcutParams = null;
};

const moveItem = (name: string, newIndex: number) => {
  // 触发ui移动 此处与页面元素索引一致 同为通过遍历slot获得
  control.move?.(name, newIndex);

  // 保存配置
  saveLayoutData();

  ++fieldChangeRef.value;
};

// 恢复配置
const restore = async () => {
  const result = await getFieldDefaultConfig(['fields', props.name]);
  if (result) {
    saveLayout('search', ['fields', props.name], result);
    const map = new Map<string, number>();
    for (let index = 0; index < result.length; index++) {
      const item = result[index];
      showItem(item.id, item.show, false);
      map.set(item.name, index);
    }
    control.reload?.(map);

    ++fieldChangeRef.value;
    return;
  }
  deleteLayout('search', ['fields', props.name]);

  fieldShowMap.clear();

  control.reload?.();

  ++fieldChangeRef.value;
};

const handleSymbol = Symbol('search-visibility-handle-key');
interface SearchVisibilityHandle {
  (expand: boolean): void;
  [handleSymbol]: string;
}
const searchVisibilityHandle = new Set<SearchVisibilityHandle>();
const registerSearchVisibilityHandle = (
  handle: SearchVisibilityHandle,
  from: string
) => {
  if (props.showCollapseConditionButton) {
    handle[handleSymbol] = from;
    searchVisibilityHandle.add(handle);
  }
};
const removeSearchVisibilityHandle = (handle: SearchVisibilityHandle) => {
  searchVisibilityHandle.delete(handle);
};
const clearSearchVisibilityHandle = () => {
  searchVisibilityHandle.clear();
};
type DispatchTarget = {
  include?: string[];
  exclude?: string[];
};
const dispatchSearchVisibilityChange = (
  expand: boolean,
  target?: DispatchTarget
) => {
  searchVisibilityHandle.forEach((item) => {
    if (!target) {
      item(expand);
    } else if (target.include?.length) {
      if (target.include.includes(item[handleSymbol])) {
        item(expand);
      }
    } else if (target.exclude?.length) {
      if (!target.exclude.includes(item[handleSymbol])) {
        item(expand);
      }
    }
  });
};
onBeforeUnmount(() => {
  clearSearchVisibilityHandle();
});

///////////////////////////////////////////////////////////////////////////

// 给子组件share数据
shareData('search', {
  name: props.name,

  // 查询条件参数
  params: searchParams,

  originShortcutParams: () => originShortcutParams,

  // 查询条件参数
  pagination: pagination,

  // SearchTable注册search执行函数
  table: searchTable,

  // submit按钮调用此方法执行
  submit: searchCommand,

  // 重置函数
  reset: resetCommand,

  // 设置条件并查询
  set: setAndQueryCommand,

  loading, // 搜索中状态

  scrollContainer: protectedReactive(), // 用于滚动吸顶

  layout: {
    // field注册进来的接口
    fieldInterfaceMap,

    // 可控制隐藏指定项
    showItem,

    // 判断是否隐藏
    isHidden,

    // 移动位置
    moveItem,

    // 恢复初始状态
    restore,

    // SearchCondition 中注册下来, 移动条件项
    control // {"move": () => void, "reload": () => void, "sorted":{name:, label: } }
  },

  searchConditionVisibilityHandle: {
    register: registerSearchVisibilityHandle,
    remove: removeSearchVisibilityHandle,
    clear: clearSearchVisibilityHandle,
    dispatch: dispatchSearchVisibilityChange,
    showCollapseButton: props.showCollapseConditionButton
  }
});

// 共cmdbar使用, cmdbar是可复用的， 不一定在search环境下使用
shareData('table', {
  name: props.name,

  // 包含api, columns描述, 由searchTable注册上来
  ctx: protectedReactive(),

  // 由cmdbar注册上来，searchTable中contextmenu调用
  cmd: protectedReactive(),

  // 组合列定义
  // field => {subField => title}
  complexLabels: protectedReactive<Record<string, Record<string, string>>>(),

  // 组合列: visible列名
  // field => {subField => visible}
  complexVisibles: protectedReactive<Record<string, Record<string, boolean>>>(),

  // 扩展配置
  //  showColumnConfig 显示列配置
  //  disabledEdit 禁止单元格中edit
  setting: protectedReactive()
});

// 执行首次搜索
if (props.autoSearch) {
  onMounted(() => searchCommand());
}
</script>

<style scoped>
.sp-cont {
  display: flex;
  flex-direction: column;
  flex-grow: 1;
  overflow-y: auto;
  padding-bottom: 12px;
  --easy-cmdbar-border-color: white;
}

.easy-popup .sp-cont {
  --easy-cmdbar-border-color: #e6e9ef;

  background-color: white;
}
</style>
