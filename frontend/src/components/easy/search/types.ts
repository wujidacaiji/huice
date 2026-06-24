import { Ref, computed } from 'vue';
import { GridApi } from 'ag-grid-community';
import { PlainObject } from '../core/types';

// 分页参数
export interface Pagination {
  page: number;
  size: number;
  showTotal: boolean;
}

// SearchPanel对外暴露的方法
export type ISearchPanel = {
  // 执行搜索
  search(keepPage?: boolean /**保存页码 */): void;

  // 取指定参数值
  param(name?: string): any;

  // 使用中的参数
  usedParams(): Readonly<Ref<PlainObject | undefined>>;

  // 设置参数
  setParams(params: PlainObject, autoSearch?: boolean): Promise<void>;

  // 重置查询参数并发起查询请求
  reset: () => void;

  // 重置查询参数
  resetParams: () => void;
};

// SearchTable对外暴露的方法
export type ISearchTable<D = any> = {
  /**
   * @deprecated 将下线, 用api替代
   */
  agApi: () => GridApi<D>;
  api: () => GridApi<D>;
  data: () => D[];
  redraw(): void; // 重新渲染
  print: (options?: { title?: string; styles?: string }) => Promise<void>; // 打印
  refreshSummaryRow: () => void; // 刷新汇总行
  totalRows: () => number; // 总数量
};

// 取ISearchPanel的查询参数
function useSearchParam(
  searchPanel: Ref<ISearchPanel | undefined>
): Ref<PlainObject>;

function useSearchParam(
  searchPanel: Ref<ISearchPanel | undefined>,
  name: string
): Ref<any>;

function useSearchParam(
  searchPanel: Ref<ISearchPanel | undefined>,
  name?: string
) {
  return computed(() => {
    return searchPanel.value?.param(name);
  });
}

// 已经调用搜索接口的参数
function useSearchedParam(
  searchPanel: Ref<ISearchPanel | undefined>
): Ref<PlainObject | undefined> {
  return computed(() => {
    return searchPanel.value?.usedParams()?.value;
  });
}

// 快捷保存中 使用当前选中的查询条件值的key
// 当快捷保存参数项的值为改值时 使用当前查询项中对应查询信息的值
const SHORTCUT_USE_CURRENT_VALUE_KEY = '@__current_value__';

const COMPLEX_VALUE_SIGN = Symbol('COMPLEX_VALUE_SIGN');

export {
  useSearchParam,
  useSearchedParam,
  SHORTCUT_USE_CURRENT_VALUE_KEY,
  COMPLEX_VALUE_SIGN
};
