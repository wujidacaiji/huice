/* eslint-disable vue/one-component-per-file */
// 汇总行
import { ColDef, GridOptions, GridApi } from 'ag-grid-community';
import { PlainObject } from '../../core/types';
import { isString, noop } from 'lodash-es';
import { add } from '../../core/decimal';
import { $t } from '../../core/i18n';
import SummarySubtotal from './SummarySubtotal.vue'

type RealSummaryFunc = {
  init: () => any;
  func: (v: any, r: any, row: PlainObject) => any;
  finalize: (r: any) => any;
};

export type SummaryFunc = 'sum' | 'count' | 'sumFloat' | RealSummaryFunc;

export type SummaryConfig = {
  titleName?: string;
};

// 内置函数
const builtinFuncs: Record<string, RealSummaryFunc> = {
  sum: {
    init: () => 0,
    func: (v, r) => {
      if (isNaN(v)) return r;
      return Number(v) + r;
    },
    finalize: (r: any) => r
  },

  sumFloat: {
    init: () => '0',
    func(v, r) {
      return add(v, r);
    },
    finalize(r) {
      return r;
    }
  },

  count: {
    init: () => 0,
    func: (v, r) => {
      if (v === '' || v === 'undefined' || v === null) return r;

      return r + 1;
    },
    finalize: (r: any) => r
  }
};

function calculate(
  api: GridApi,
  summaryColumns: Record<string, SummaryFunc>,
  forEach: (cb: (row: PlainObject) => void) => void,
  titleColName: string | undefined,
  summaryConfig: SummaryConfig
) {
  // __summary=true标记该行为汇总行
  const pinnedRow: PlainObject = { __summary: true };

  for (const [name, func] of Object.entries(summaryColumns)) {
    let realFunc: RealSummaryFunc;
    if (isString(func)) {
      realFunc = builtinFuncs[func];
    } else {
      realFunc = func;
    }

    // 计算值
    let s = realFunc.init();

    forEach((row: PlainObject) => {
      s = realFunc.func(row[name], s, row);
    });

    pinnedRow[name] = realFunc.finalize(s);
  }

  if (titleColName) {
    pinnedRow[titleColName] = $t(summaryConfig.titleName || '合计');
  }

  api.setPinnedBottomRowData([pinnedRow]);
}

// 检查聚合列子项是否有汇总设置
function checkChildrenHasSummary(colDef: any) {
  if (!colDef.marryChildren) {
    return false;
  }
  const children = colDef.children;
  for (const item of children) {
    if (item.summary) {
      return true;
    }
  }
  return false;
}

function appendSummaryRow(
  colDefs: ColDef[],
  summaryColumns: Record<string, SummaryFunc>
) {
  for (const colDef of colDefs) {
    const summaryFunc = (colDef as any).summary as SummaryFunc;
    if (summaryFunc) {
      summaryColumns[colDef.field!] = summaryFunc;

      Reflect.deleteProperty(colDef, 'summary');
    }

    // 修正显示
    const cellRendererSelector = colDef.cellRendererSelector;
    colDef.cellRendererSelector = (params) => {
      const data = params.data;
      const fieldName = params.colDef?.field;
      // master
      if (
        data['__summary'] &&
        !['__checkbox', '__seq'].includes(fieldName || '')
      ) {
        // 指定了汇总列
        if (summaryFunc) {
          return {
            component: (ps: any) => ps.value
          };
        }

        // 没指定显示空
        return {
          component: () => ''
        };
      }

      if (data['__summary'] &&
        ['__checkbox', '__seq'].includes(fieldName || '')
      ) {
        return {
          component: SummarySubtotal
        }
      }

      // 以下为非汇总行
      if (cellRendererSelector) {
        const result = cellRendererSelector(params);
        if (result) {
          const { component, params } = result;

          return {
            component,
            params
          };
        }
      }

      return undefined;
    };
    if ((colDef as any).marryChildren) {
      appendSummaryRow((colDef as any).children, summaryColumns);
    }
  }
}

export function useSummaryRow(
  colDefs: ColDef[],
  options: GridOptions<any>,
  summaryConfig: SummaryConfig = {}
) {
  const summaryColumns: Record<string, SummaryFunc> = {};

  // 检查是否有汇总列
  let hasSummary = false;
  for (const colDef of colDefs) {
    if ((colDef as any).summary) {
      hasSummary = true;
      break;
    }
    const hasChildSummary = checkChildrenHasSummary(colDef);
    if (hasChildSummary) {
      hasSummary = true;
      break;
    }
  }

  if (!hasSummary) {
    return {
      enableSummaryRow: false,
      refresh: noop
    };
  }

  appendSummaryRow(colDefs, summaryColumns);

  const leftFixCol =
    colDefs.find((c) => c.field == '__checkbox') ||
    colDefs.find((c) => c.field == '__seq');

  // 显示“合计”两个字的列
  const titleColName = leftFixCol?.field;

  // 取api
  let api: GridApi;
  // 重算汇总行
  const refreshSummaryRow = () => {
    if (!api) return;

    const forEach = (cb: (row: PlainObject) => void) => {
      api.forEachNode((node) => cb(node.data));
    };

    calculate(api, summaryColumns, forEach, titleColName, summaryConfig);
  };

  const onGridReady = options.onGridReady;
  options.onGridReady = (params) => {
    onGridReady?.(params);
    api = params.api;
  };

  // 行数据改造变化
  const onRowDataUpdated = options.onRowDataUpdated;
  options.onRowDataUpdated = (params) => {
    onRowDataUpdated?.(params);

    refreshSummaryRow();
  };

  const getRowClass = options.getRowClass;
  options.getRowClass = (params) => {
    const result = getRowClass?.(params);
    const summaryClassName = params.data.__summary ? 'easy-summary-row' : '';
    if (Array.isArray(result)) {
      return [...result, summaryClassName];
    }
    if (typeof result == 'string') {
      return `${result} ${summaryClassName}`;
    }
    return summaryClassName;
  };

  // const onVirtualRowRemoved = options.onVirtualRowRemoved;
  // options.onVirtualRowRemoved = (params) => {
  //   onVirtualRowRemoved?.(params);
  //   refreshSummaryRow();
  // };

  const refresh = (rows: any[] | undefined) => {
    if (!rows) {
      refreshSummaryRow();
      return;
    }

    const forEach = (cb: (row: PlainObject) => void) => {
      rows.forEach(cb);
    };

    calculate(api, summaryColumns, forEach, titleColName, summaryConfig);
  };

  return {
    enableSummaryRow: true,
    refresh
  };
}
