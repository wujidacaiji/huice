import { onMounted, onBeforeUnmount } from 'vue';
import { escapeHtml } from '@vue/shared';
import {
  getLayout,
  saveLayout,
  mergeLayout,
  deleteLayout,
  mergeSubLayout
} from '../../core/LayoutPersistent';
import { getTableDefaultConfig } from '../../core/LayoutPersistentAsync';
import {
  GridApi,
  ColDef,
  ColumnApi,
  GridOptions,
  ColumnPinnedType
} from 'ag-grid-community';
import { ref, Ref, nextTick, reactive } from 'vue';
import * as _ from 'lodash-es';
import { useShareData } from '../../core/SharedData';
import { arrayMove } from '../../core/Common';
import { useAgColumnReactive } from './AgColumnReative';
import { restoreComplexColumn } from './ComplexColumn';
import { debounce } from 'lodash-es';
import { ColumnGroupItem } from '../table-config/type';

type PersistColumns = {
  id: string;
  show: boolean;
  width?: number;
  pinned?: ColumnPinnedType;
}[];
type PlainObject<T = any> = Record<string, T>;

function distinctPersistColumns(persistColumns: PersistColumns) {
  const result: PersistColumns = [];
  for (const column of persistColumns) {
    if (result.find((_) => _.id == column.id)) {
      continue;
    }
    result.push(column);
  }
  return result;
}

function filterOutNotInColumnData(
  persistColumns: PersistColumns,
  realColDefs: ColDef<any>[],
  configSubHeader = false
) {
  const result: PersistColumns = [];
  const fieldMap: Record<string, boolean> = {};
  for (const col of realColDefs) {
    fieldMap[col.field!] = true;
    const children = (col as any).children;
    if (configSubHeader && children?.length) {
      for (const child of children) {
        fieldMap[child.field] = true;
      }
    }
  }
  for (const column of persistColumns) {
    const isIn = fieldMap[column.id];
    if (isIn) {
      result.push(column);
    }
  }
  return result;
}

function sortByVisible(list: PersistColumns) {
  const pinnedLeftColumns: PersistColumns = [];
  const pinnedRigthColumns: PersistColumns = [];
  const visibleColumns: PersistColumns = [];
  const hideColumns: PersistColumns = [];
  for (const item of list) {
    if (item.pinned == 'left') {
      pinnedLeftColumns.push(item);
    } else if (item.pinned == 'right') {
      pinnedRigthColumns.push(item);
    } else if (item.show !== false) {
      visibleColumns.push(item);
    } else {
      hideColumns.push(item);
    }
  }
  return [
    ...pinnedLeftColumns,
    ...visibleColumns,
    ...pinnedRigthColumns,
    ...hideColumns
  ];
}

function disabledHideConfig(
  persistColumns: PersistColumns,
  realColDefs: ColDef<any>[]
) {
  for (const column of persistColumns) {
    const col = realColDefs.find((realColDef) => realColDef.field == column.id);
    column.show = !col?.hide;
    column.pinned = col?.pinned;
  }
}

/**
 * 获取本地缓存的列数据
 * 这里有个问题是对列进行排序时是通过索引进行缓存数据做的交换
 * 所以获取缓存数据时需将重复以及不存在的列缓存删除掉 否则会导致索引匹配错误的问题
 */
function getPersistColumns(
  name: string,
  realColDefs: ColDef<any>[] = [],
  configSubHeader = false
) {
  const result = getLayout<PersistColumns>(
    'table',
    ['columns', name],
    [],
    (v) => !!v.push
  );
  // 对缓存做去重 从旧版本迁移过来的数据可能会有重复
  const distinctResult = distinctPersistColumns(result);
  if (!realColDefs.length) {
    return distinctResult;
  }
  // 对缓存移除当前配置列中不存在的缓存 新页面会对列做组合 需要将这些被组合的列做删除
  const realResult = filterOutNotInColumnData(
    distinctResult,
    realColDefs,
    configSubHeader
  );
  const sortedResult = sortByVisible(realResult);
  return sortedResult;
}

type RseAgColumnReactiveReturnType = ReturnType<typeof useAgColumnReactive>;
type GetColumnOldHide = RseAgColumnReactiveReturnType['getColumnOldHide'];
type SetColumnOldHide = RseAgColumnReactiveReturnType['setColumnOldHide'];
type RestoreColumnOldHide =
  RseAgColumnReactiveReturnType['restoreColumnOldHide'];

type GetLastColDefsRefOpts = {
  persistColumns: PersistColumns;
  realColDefs: ColDef<any>[];
  getColumnOldHide: GetColumnOldHide;
  setColumnOldHide: SetColumnOldHide;
  configSubHeader?: boolean;
};

function getLastColDefsRef(ops: GetLastColDefsRefOpts) {
  const {
    persistColumns,
    realColDefs,
    getColumnOldHide,
    setColumnOldHide,
    configSubHeader
  } = ops;
  const method = configSubHeader ? mergeSubLayout : mergeLayout;
  const lastColDefsRef = ref(
    /**
     * 根据缓存设置列的隐藏/固定及顺序信息
     * 同时会将列按左侧固定/显示/右侧固定/隐藏分组后排序
     * 如果缓存为空则会根据列信息生成缓存数据
     */
    method(persistColumns, _.cloneDeep(realColDefs), {
      id: (col) => col.field!,
      pinned: (col) => {
        return col.pinned || col.field?.startsWith('__');
      },
      isShow: (col) => !getColumnOldHide(col), // 是否显示
      setShow: (col, show, p) => {
        col.hide = !show;
        const children = (col as any).children;
        if (children?.length) {
          children.forEach((field: any) => {
            field.hide = !show;
          });
        }

        // 设置响应式列的hide原值
        setColumnOldHide(col.field!, !show);

        // 还原宽度
        if (_.isNumber(p.width) && p.width > 0) {
          col.width = p.width;
          col.flex = undefined;
        }
      },
      setPinned: (col, pinned) => {
        col.pinned = pinned;
        const children = (col as any).children;
        if (children?.length) {
          children.forEach((field: any) => {
            field.pinned = pinned;
          });
        }
      }
    })
  );
  return lastColDefsRef;
}

type TableCtx = ReturnType<typeof useShareData>;
type ColumnItem = {
  name: string;
  title: string;
  children?: ColumnItem[];
};
type FillSettingOps = {
  tableCtx: TableCtx;
  persistColumns: PersistColumns;
  visibles: PlainObject<boolean | 'deleted'>;
  lastColDefs: Ref<any[]>;
  columns: ColumnItem[];
  getColumnApi: () => ColumnApi | undefined;
  setColumnOldHide: SetColumnOldHide;
  getColumnOldHide: GetColumnOldHide;
  restoreColumnOldHide: RestoreColumnOldHide;
  saveName: string;
  realColDefs: ColDef<any>[];
  pinneds: PlainObject<ColumnPinnedType>;
  configSubHeader?: boolean;
};

function fillSetting(ops: FillSettingOps) {
  const {
    tableCtx,
    persistColumns,
    visibles,
    lastColDefs,
    columns,
    getColumnApi,
    setColumnOldHide,
    restoreColumnOldHide,
    getColumnOldHide,
    saveName,
    realColDefs,
    pinneds,
    configSubHeader
  } = ops;
  for (const e of persistColumns) {
    // 前面已经设置deleted不用设置
    if (visibles[e.id] !== 'deleted') {
      visibles[e.id] = e.show;
    }
    pinneds[e.id] = e.pinned;
  }

  // 提供列配置
  tableCtx.$('visibles')(visibles);
  tableCtx.$('pinneds')(pinneds);

  // 计算固定列数
  let pinnedCount = 0;
  for (const col of lastColDefs.value) {
    if (
      // col.pinned == 'left' ||
      // col.pinned === true ||
      col.field?.startsWith('__')
    )
      pinnedCount++;
    else break;
  }

  const createColumnChildrenInfo = (column: any) => {
    return column.children?.map((_: any) => {
      return {
        name: _.field!,
        title: _.headerName!,
        belongGroupName: column.headerName!
      };
    });
  };

  lastColDefs.value
    .filter((e) => !e.field?.startsWith('__'))
    .forEach((e) => {
      columns.push({
        name: e.field!,
        title: e.headerName!,
        children: createColumnChildrenInfo(e)
      });
    });

  tableCtx.$('columns')(columns);

  // 隐藏函数
  tableCtx.$('showColumn')((name: string, visible: boolean, save = true) => {
    if (name) {
      const columnApi = getColumnApi();
      name.split(',').forEach((n: string) => {
        columnApi?.setColumnVisible(n, visible);
      });

      const p = _.find(persistColumns, (e) => e.id == name);
      if (p) {
        p.show = visible;
      }
      visibles[name] = visible;

      // 设置响应式列的hide原值
      setColumnOldHide(name, !visible);
    }

    if (save && saveName) {
      saveLayout('table', ['columns', saveName], persistColumns);
    }
  });

  // 字段固定函数
  tableCtx.$('pinneColumn')(
    (name: string, pinned: ColumnPinnedType, save = true) => {
      if (name) {
        const columnApi = getColumnApi();
        name.split(',').forEach((n: string) => {
          columnApi?.applyColumnState({
            state: [
              {
                colId: n,
                pinned
              }
            ]
          });
        });
        const p = _.find(persistColumns, (e) => e.id == name);
        if (p) {
          p!.pinned = pinned;
        }
      }
      pinneds[name] = pinned;
      if (save && saveName) {
        saveLayout('table', ['columns', saveName], persistColumns);
      }
    }
  );

  // 移动列
  tableCtx.$('moveColumn')((name: string, index: number) => {
    const columnApi = getColumnApi();
    // columnApi?.moveColumn(name, index + pinnedCount);
    columnApi?.moveColumns(name.split(','), index + pinnedCount);

    let oldIndex = _.findIndex(persistColumns, (e) => e.id == name);
    arrayMove(persistColumns, oldIndex, index);

    oldIndex = _.findIndex(columns, (e) => e.name == name);
    arrayMove(columns, oldIndex, index);
    if (saveName) {
      saveLayout('table', ['columns', saveName], persistColumns);
    }
  });

  // 还原配置
  tableCtx.$('restore')(async () => {
    if (saveName) {
      const defaultConfig = await getTableDefaultConfig(['columns', saveName]);
      if (defaultConfig) {
        saveLayout('table', ['columns', saveName], defaultConfig);
        const newColDefs = _.cloneDeep(realColDefs);
        const result = getLastColDefsRef({
          persistColumns: defaultConfig,
          realColDefs: newColDefs,
          getColumnOldHide,
          setColumnOldHide,
          configSubHeader
        });
        lastColDefs.value = result.value;
        columns.length = 0;
        for (const col of result.value) {
          if (col.field?.startsWith('__')) continue;
          const field = col.field!;
          // forceHide列不显示
          if (visibles[field] === 'deleted') {
            continue;
          }
          pinneds[field] = col.pinned;
          const _col: any = col;
          columns.push({
            name: field,
            title: col.headerName!,
            children: createColumnChildrenInfo(_col)
          });
          visibles[field] = !col.hide;
          if (configSubHeader && _col.children?.length) {
            for (const subCol of _col.children) {
              visibles[subCol.field] = !subCol.hide;
            }
          }
        }

        const columnApi = getColumnApi();
        nextTick(() => {
          columnApi?.resetColumnState();
        });
        return;
      }
    }

    if (saveName) {
      deleteLayout('table', ['columns', saveName]);
    }

    columns.length = 0;
    persistColumns.length = 0;
    const newColDefs = _.cloneDeep(realColDefs);
    const forceHideFields: string[] = [];
    for (const col of newColDefs) {
      if (col.field?.startsWith('__')) continue;

      const _col: any = col;
      const field = col.field!;
      // forceHide列不显示
      if (visibles[field] === 'deleted') {
        // col.hide = true;
        col.hide = ops.getColumnOldHide(col);
        forceHideFields.push(col.field!);
      } else {
        visibles[field] = !col.hide;
        col.hide = col.hide ?? false;
      }

      pinneds[field] = col.pinned;

      columns.push({
        name: field,
        title: col.headerName!,
        children: createColumnChildrenInfo(_col)
      });

      persistColumns.push({
        id: field,
        show: !col.hide,
        pinned: col.pinned
      });
      restoreComplexColumn(col);
      if (configSubHeader && _col.children?.length) {
        for (const subCol of _col.children) {
          persistColumns.push({
            id: subCol.field,
            show: !subCol.hide,
            pinned: subCol.pinned
          });
          visibles[subCol.field] = !subCol.hide;
        }
      }
    }
    const list = sortByVisible(persistColumns);
    persistColumns.length = 0;
    persistColumns.push(...list);

    // 还原oldHide
    restoreColumnOldHide();
    const result = getLastColDefsRef({
      persistColumns,
      realColDefs: newColDefs,
      getColumnOldHide,
      setColumnOldHide,
      configSubHeader
    });
    lastColDefs.value = result.value;
    const columnApi = getColumnApi();
    nextTick(() => {
      columnApi?.resetColumnState();

      for (const field of forceHideFields) {
        columnApi?.setColumnVisible(field, false);
      }
    });
  });
}

type UseColumnSettingOps = {
  realColDefs: ColDef<any>[];
  getColumnApi: () => ColumnApi;
  getAgApi: () => GridApi<any>;
  tableName: string;
  registerApi?: boolean;
  moreCloned: GridOptions<any>;
  disabledConfigColumns?: boolean;
  columnGroupConfig?: ColumnGroupItem[];
  configSubHeader?: boolean;
};

/**
 * SearchTable/FormTable/DataTable 三个table组件列排序显示控制
 */
function useTableColumnSetting(ops: UseColumnSettingOps) {
  const {
    realColDefs,
    getColumnApi,
    getAgApi,
    tableName,
    registerApi = true,
    moreCloned,
    disabledConfigColumns,
    columnGroupConfig,
    configSubHeader
  } = ops;
  // 控制设置抽屉弹窗选中状态
  const visibles: PlainObject<boolean | 'deleted'> = reactive({});
  const pinneds: PlainObject<ColumnPinnedType> = reactive({});
  // field => name映射
  const columns: { name: string; title: string }[] = [];
  const forbidHideColumns: string[] = [];

  // 处理响应式列
  const { getColumnOldHide, setColumnOldHide, restoreColumnOldHide } =
    useAgColumnReactive(
      realColDefs,
      moreCloned,
      visibles,
      columns,
      forbidHideColumns
    );

  const persistColumns = getPersistColumns(
    tableName,
    realColDefs,
    configSubHeader
  );
  // 未设置列可配置 则列配置展示信息及固定信息不在从缓存读取 使用代码中的列配置
  if (disabledConfigColumns) {
    disabledHideConfig(persistColumns, realColDefs);
  }

  // merge当前缓存信息和当前配置项 同时设置字段显示/固定
  // 如果缓存不存在则会反向修改缓存（恢复默认）
  const lastColDefs = getLastColDefsRef({
    persistColumns,
    realColDefs,
    getColumnOldHide,
    setColumnOldHide,
    configSubHeader
  });

  let tableCtx: TableCtx | null = null;
  if (registerApi) {
    // 提供 table 访问上下文, 共command使用
    tableCtx = useShareData('table', 'ctx');

    // 给列表配置提供api
    if (tableCtx) {
      // 提供api
      tableCtx.$('api')(getAgApi);
      tableCtx.$('forbidHideColumns')(forbidHideColumns);
      if (configSubHeader) {
        const result = lastColDefs.value
          .filter((_: any) => {
            return !_.field?.startsWith('__');
          })
          .map((_: any) => {
            return {
              groupName: _.headerName,
              groupKey: _.field,
              fieldKeys: _.children?.map((child: any) => child.field) || [
                _.field
              ]
            };
          });
        tableCtx.$('columnGroupConfig')(result);
      } else {
        tableCtx.$('columnGroupConfig')(columnGroupConfig);
      }
      tableCtx.$('configSubHeader')(configSubHeader);

      // 共享字段显示/固定信息 同时提供字段显示/固定方法
      fillSetting({
        tableCtx,
        persistColumns,
        visibles,
        lastColDefs,
        columns,
        getColumnApi,
        setColumnOldHide,
        getColumnOldHide,
        restoreColumnOldHide,
        saveName: tableName,
        realColDefs,
        pinneds,
        configSubHeader
      });
    }
  }
  appendEventToMoreCloned({
    moreCloned,
    persistColumns,
    visibles,
    tableName,
    columns,
    lastColDefs
  });

  for (const colDef of lastColDefs.value) {
    escapeColumnConvert(colDef as ColDef);
  }

  return {
    visibles,
    columns,
    getColumnOldHide,
    setColumnOldHide,
    restoreColumnOldHide,
    persistColumns,
    lastColDefs,
    tableCtx
  };
}

/**
 * ag-table的valueGetter等方法存在xss注入风险
 * 因为在easy种valueGetter/transform等方法会被赋值到cellRenderer方法
 * 故此处仅对cellRenderer做转义即可
 */
const needEscapeFunName = 'cellRenderer';
function escapeColumnConvert<T = any>(columnDef: ColDef<T>) {
  const target = columnDef[needEscapeFunName];
  if (_.isFunction(target)) {
    /**
     * cellRenderer 函数上的一些额外信息 如 transform/toCopyableText
     */
    const extraInfo = Object.keys(target).reduce((result, key) => {
      result[key] = (target as Record<string, any>)[key];
      return result;
    }, {} as Record<string, any>);

    columnDef[needEscapeFunName] = function (params: any) {
      const result = target(params);
      if (_.isString(result)) {
        return escapeHtml(result);
      }
      return result;
    };
    Object.assign(columnDef[needEscapeFunName], extraInfo);
  }
}

function createGroupName(event: any) {
  if (event.column) {
    return event.column!.getColId();
  } else if (event.columns) {
    return event.columns
      .map((item: any) => item.getColId())
      .sort()
      .join(',');
  }
  return '';
}

type AppendEventToMoreClonedOps = {
  moreCloned: GridOptions<any>;
  persistColumns: PersistColumns;
  visibles: PlainObject<boolean | 'deleted'>;
  tableName: string;
  columns: { name: string; title: string }[];
  lastColDefs: ReturnType<typeof getLastColDefsRef>;
};
function appendEventToMoreCloned(ops: AppendEventToMoreClonedOps) {
  const {
    moreCloned,
    persistColumns,
    visibles,
    tableName,
    columns,
    lastColDefs
  } = ops;

  const onColumnVisible = moreCloned.onColumnVisible;
  moreCloned.onColumnVisible = (event) => {
    onColumnVisible?.(event);
    if (!event.column && !event.columns) return;
    const name = createGroupName(event);
    if (event.source == 'api' || !Object.hasOwn(visibles, name)) {
      return;
    }
    const visible = event.visible!;
    const p = _.find(persistColumns, (e) => e.id == name);
    if (p) {
      p.show = visible;
    }
    visibles[name] = visible;
    if (tableName) {
      saveLayout('table', ['columns', tableName], persistColumns);
    }
  };

  // 用鼠标拖动列的处理
  const onColumnMoved = moreCloned.onColumnMoved;
  moreCloned.onColumnMoved = (event) => {
    onColumnMoved?.(event);
    if (!event.column && !event.columns) return;
    if (event.source == 'api' || columns.length == 0) {
      return;
    }
    const name = createGroupName(event);
    const columnsDefList = event.api.getColumnDefs();
    const hasColumn = columnsDefList?.find(
      (item: PlainObject) => item.field == name
    );
    if (!hasColumn) {
      return;
    }
    // 左侧固定列数量
    let pinnedLeftCount = 0;
    for (const col of lastColDefs.value) {
      if (
        // col.pinned == 'left' ||
        col.pinned === true ||
        col.field?.startsWith('__')
      ) {
        ++pinnedLeftCount;
      }
    }
    const index = event.toIndex! - pinnedLeftCount;
    let oldIndex = _.findIndex(persistColumns, (e) => e.id == name);
    arrayMove(persistColumns, oldIndex, index);
    oldIndex = _.findIndex(columns, (e) => e.name == name);
    arrayMove(columns, oldIndex, index);
    if (tableName) {
      saveLayout('table', ['columns', tableName], persistColumns);
    }
  };

  // 列宽度变化
  const onColumnResized = moreCloned.onColumnResized;
  moreCloned.onColumnResized = (event) => {
    onColumnResized?.(event);
    if (!event.column || !event.finished || event.source == 'flex') return;
    if (event.source == 'api' || columns.length == 0) {
      return;
    }
    const width = event.column.getActualWidth();
    const name = event.column!.getColId();
    const col = _.find(persistColumns, (e) => e.id == name);
    if (col) {
      col.width = width;
      // 保存配置
      if (tableName) {
        saveLayout('table', ['columns', tableName], persistColumns);
      }
    }
  };
}

function removeListItem(list: any[], excludeItems: any[]) {
  for (const item of excludeItems) {
    const index = list.findIndex((l) => l == item);
    list.splice(index, 1);
  }
}

type UseRangeSelectParams = {
  getTableDom: () => HTMLElement | undefined;
  getTableApi: () => GridApi<any>;
};
function useRangeSelect(params: UseRangeSelectParams) {
  const moveTrack: string[] = [];
  let hasMouseDown = false;
  let preMoveDom: HTMLElement | null = null;
  let startDom: HTMLElement | null = null;
  const { getTableDom, getTableApi } = params;
  const mousedownHandle = (e: any) => {
    const dom = getTableDom();
    if (!dom) {
      return;
    }
    const target = e.target;
    const classList = target.classList;
    if (classList) {
      // 有些元素不允许鼠标选择
      if (
        classList.contains('ag-row-drag') ||
        classList.contains('ag-icon-grip') ||
        classList.contains('no-select')
      ) {
        return;
      }
    }
    hasMouseDown = true;
    startDom = target;
    target.dataset.positionY = `${e.clientY}`;
  };
  const mouseupHandle = () => {
    const dom = getTableDom();
    if (!dom) {
      return;
    }
    hasMouseDown = false;
    preMoveDom = null;
    moveTrack.length = 0;
    if (startDom) {
      startDom.dataset.positionY = ``;
    }
  };
  const mousemoveHandle = (e: any) => {
    const dom = getTableDom();
    if (!hasMouseDown) {
      return;
    }
    if (preMoveDom == e.target) {
      return;
    }
    if (e.target.getAttribute('ref') != 'eInput') {
      return;
    }
    if (!dom?.contains(e.target)) {
      return;
    }
    // 有个win7各户点击选择框居然会触发mousemove事件
    // 故根据move元素坐标点判断是否为真move
    if (e.target == startDom && e.clientY == startDom?.dataset.positionY) {
      return;
    }
    preMoveDom = e.target;
    const rowDom = e.target?.closest('[row-index]');
    if (rowDom) {
      const index = rowDom.getAttribute('row-index');
      const api = getTableApi();
      const rowModel = api.getModel();
      if (!moveTrack.includes(index)) {
        moveTrack.push(index);
        const rowNode = rowModel.getRow(index);
        // rowNode?.setSelected(true);
        const hasSelected = rowNode?.isSelected();
        rowNode?.setSelected(!hasSelected);

        // 有时候滑动快了会漏掉中间部分得选中状态
        const numTrack = moveTrack.map((item) => Number(item));
        const [min, max] = [Math.min(...numTrack), Math.max(...numTrack)];
        for (let i = min; i <= max; i++) {
          if (!numTrack.includes(i)) {
            const rowNode = rowModel.getRow(i);
            const hasSelected = rowNode?.isSelected();
            rowNode?.setSelected(!hasSelected);
            moveTrack.push(`${i}`);
          }
        }
      } else {
        const afterIndexes = moveTrack.filter((item) => item > index);
        for (const lastIndex of afterIndexes) {
          // const lastIndex = moveTrack.pop() as unknown as number;
          const rowNode = rowModel.getRow(lastIndex as unknown as number);
          // rowNode?.setSelected(false);
          const hasSelected = rowNode?.isSelected();
          rowNode?.setSelected(!hasSelected);
        }
        removeListItem(moveTrack, afterIndexes);
      }
    }
  };
  function addEvent() {
    const dom = getTableDom();
    if (!dom) {
      return;
    }
    dom.addEventListener('mousedown', mousedownHandle, true);
    dom.addEventListener('mouseup', mouseupHandle, true);
    dom.addEventListener('pointerover', mousemoveHandle, true);
  }
  function removeEvent() {
    const dom = getTableDom();
    if (!dom) {
      return;
    }
    dom.removeEventListener('mousedown', mousedownHandle, true);
    dom.removeEventListener('mouseup', mouseupHandle, true);
    dom.removeEventListener('pointerover', mousemoveHandle, true);
  }
  onMounted(() => {
    addEvent();
  });
  onBeforeUnmount(() => {
    removeEvent();
  });
}

type InputElement = HTMLInputElement | HTMLTextAreaElement;
const inputTypeList = ['text', 'password', 'number'];
function isInputElement(target: HTMLElement): target is InputElement {
  const tagName = target.tagName.toLowerCase();
  if (tagName != 'input' && tagName != 'textarea') {
    return false;
  }
  const type = target.getAttribute('type');
  if (!type) {
    return true;
  }
  const lowerInputType = type.toLowerCase();
  if (inputTypeList.includes(lowerInputType)) {
    return true;
  }
  return false;
}

function getSelectionPosition(target: HTMLElement) {
  if (isInputElement(target)) {
    return {
      selectionStart: target.selectionStart,
      selectionEnd: target.selectionEnd
    };
  }
  const selection = window.getSelection();
  const range = selection?.getRangeAt(0);
  return {
    selectionStart: range?.startOffset,
    selectionEnd: range?.endOffset
  };
}

function checkIsCanInputCell(target: HTMLElement) {
  if (isInputElement(target)) {
    return !target.disabled && !target.readOnly;
  }
  let quickEditCell: HTMLElement | null = null;
  if (target?.classList.contains('js-cell-quick-edit')) {
    quickEditCell = target;
  } else if (target.parentElement?.classList.contains('js-cell-quick-edit')) {
    quickEditCell = target.parentElement;
  }
  if (!quickEditCell) {
    return false;
  }
  if (quickEditCell.classList.contains('disabled-edit')) {
    return false;
  }
  if (quickEditCell.closest('.disabled-edit')) {
    return false;
  }
  return true;
}

function getInputValue(target: HTMLElement) {
  if (isInputElement(target)) {
    return target.value || '';
  }
  return target.textContent || '';
}

function getCurrentRowIndex(target: HTMLElement) {
  if (target.dataset.rowIndex) {
    return target.dataset.rowIndex;
  }
  const rowDOM = target.closest('[row-index]');
  if (!rowDOM) {
    return;
  }
  const index = rowDOM.getAttribute('row-index');
  target.dataset.rowIndex = index!;
  return index;
}

function getCurrentRowInputs(target: HTMLElement, ops: Ops) {
  const container = ops.containerGetter();
  if (!container) {
    return;
  }
  const index = getCurrentRowIndex(target);
  if (!index) {
    return;
  }
  const rowDOMList = container.querySelectorAll(`[row-index="${index}"]`);
  const inputList: HTMLElement[] = [];
  rowDOMList.forEach((item) => {
    const list = item.querySelectorAll(
      `input, textarea, .js-cell-quick-edit span`
    );
    list.forEach((dom) => {
      if (checkIsCanInputCell(dom as HTMLElement)) {
        inputList.push(dom as HTMLElement);
      }
    });
  });
  return inputList;
}

function getSiblingInput(target: HTMLElement, step: number, ops: Ops) {
  const list = getCurrentRowInputs(target, ops);
  if (!list?.length) {
    return;
  }
  let index = list.findIndex((dom) => dom == target);
  if (index == -1) {
    index = Number(target.dataset.siblingIndex || '-1');
    if (index == -1) {
      return;
    }
  }
  target.dataset.siblingIndex = `${index}`;
  const siblingDOM = list[index + step];
  return siblingDOM;
}

function focusSiblingInput(
  target: HTMLElement,
  step: number,
  ops: Ops,
  timeHandle: FocusTimeHandle
) {
  const siblingDOM = getSiblingInput(target, step, ops);
  if (siblingDOM) {
    if (isInputElement(siblingDOM)) {
      timeHandle.focusHandle = setTimeout(() => {
        siblingDOM.focus();
        siblingDOM.select();
        const container = ops.containerGetter();
        if (!container!.contains(siblingDOM)) {
          const retryTime = Number(target.dataset.retryTime || '0');
          if (ops.maxRetryTime! < retryTime) {
            return;
          }
          target.dataset.retryTime = `${retryTime + 1}`;
          focusSiblingInput(target, step, ops, timeHandle);
        } else {
          target.dataset.retryTime = '0';
        }
      }, 0);
    } else {
      siblingDOM.setAttribute('contenteditable', 'true');
      timeHandle.focusHandle = setTimeout(() => {
        siblingDOM.focus();
        const selection = window.getSelection();
        selection?.removeAllRanges();
        const range = new Range();
        range.selectNodeContents(siblingDOM);
        selection?.addRange(range);
      }, 0);
    }
  }
}

function toNextInput(e: any, ops: Ops, timeHandle: FocusTimeHandle) {
  const target = e.target;
  if (!checkIsCanInputCell(target)) {
    return false;
  }
  const { selectionStart, selectionEnd } = getSelectionPosition(target);
  const value = getInputValue(target);
  // input number不能获取到selectionStart/End
  if ((selectionStart == 0 || selectionStart == null) && e.key == 'ArrowLeft') {
    focusSiblingInput(target, -1, ops, timeHandle);
    return true;
  }
  if (
    (selectionEnd == value.length || selectionEnd == null) &&
    e.key == 'ArrowRight'
  ) {
    focusSiblingInput(target, 1, ops, timeHandle);
    return true;
  }
  return false;
}

/**
 * 当焦点在表格编辑框中时，通过 上下/回车 按键使得上下一行同列输入框获得焦点
 */
type ContainerGetter = () => HTMLElement | undefined;
type APIGetter = () => GridApi<any> | undefined;
type Ops = {
  containerGetter: ContainerGetter;
  apiGetter: APIGetter;
  tableMore: PlainObject;
  horizontalMovement?: boolean;
  /**
   * 寻找下一个/上一个兄弟输入框重试次数
   * 有些表格输入框会在失去焦点后重新绘制dom导致改行所有input重新生成
   * 此时在点击左右键时在下一个任务队列里尝试重新获取相应input
   */
  maxRetryTime?: number;
};
type FocusEl = HTMLInputElement | null;
type TimeHandle = ReturnType<typeof setTimeout> | null;
type FocusTimeType = 'focusHandle' | 'clickHandle';
type FocusTimeHandle = Record<FocusTimeType, TimeHandle>;

function useNextRowFocus(ops: Ops) {
  let container: HTMLElement | undefined = undefined;
  let api: GridApi<any> | undefined = undefined;
  let colId: string | undefined = undefined;
  let rowIndex: number | undefined = undefined;
  const oldViewportChanged = ops.tableMore.onViewportChanged;
  ops.tableMore.onViewportChanged = function (event: any) {
    oldViewportChanged?.(event);
    delayFocusNextRow(0, false);
  };

  const clearFocuInput = () => {
    colId = undefined;
    rowIndex = undefined;
  };

  function rmDefaultUpDownEvent(target: HTMLInputElement) {
    if (target.dataset.prevent == 'arrow_keydown_change_number') {
      return;
    }
    target.addEventListener(
      'keydown',
      (e: any) => {
        const code = e.code.toLocaleLowerCase();
        if (code == 'arrowup' || code == 'arrowdown') {
          e.preventDefault();
          e.stopPropagation();
          target.dataset.prevent = 'arrow_keydown_change_number';
        }
      },
      true
    );
  }

  const getInputCellInfo = (target: Element | null) => {
    if (!target) {
      return false;
    }
    if (!container?.contains(target)) {
      return false;
    }
    const isInput = target?.tagName.toLocaleLowerCase() == 'input';
    if (!isInput) {
      return false;
    }
    if (!target?.closest('.ag-cell-value')) {
      return false;
    }
    const colDOM = target?.closest('[col-id]');
    if (!colDOM) {
      return false;
    }
    const rowDOM = target?.closest('[row-index]');
    if (!rowDOM) {
      return false;
    }
    return {
      colDOM,
      rowDOM
    };
  };

  const clickHandle = () => {
    const target = document.activeElement;
    const rowInfo = getInputCellInfo(target);
    if (!rowInfo) {
      clearFocuInput();
      return;
    }
    const { colDOM, rowDOM } = rowInfo;
    rmDefaultUpDownEvent(target as unknown as HTMLInputElement);
    colId = colDOM.getAttribute('col-id')!;
    rowIndex = Number(rowDOM.getAttribute('row-index'));
  };

  const focusNextRow = (
    num: number,
    ensureIndexVisible = true,
    target?: HTMLElement
  ) => {
    api = ops.apiGetter();
    if (
      !api ||
      rowIndex == undefined ||
      colId == undefined ||
      !container ||
      !num
    ) {
      return;
    }
    const nextRowIndex = rowIndex + num;
    if (ensureIndexVisible) {
      api.ensureIndexVisible(nextRowIndex);
    }
    const selector = `[row-index="${nextRowIndex}"] [col-id="${colId}"] input`;
    const nextInput: FocusEl = container.querySelector(selector);
    if (nextInput) {
      nextInput.focus();
      nextInput.select();
      clickHandle();
      return;
    } else {
      target?.focus?.();
    }
  };
  const delayFocusNextRow = debounce(focusNextRow, 50);
  const timeHandle: FocusTimeHandle = {
    focusHandle: null,
    clickHandle: null
  };

  const clearTimeHandle = () => {
    Object.keys(timeHandle).forEach((key) => {
      const type = key as FocusTimeType;
      if (timeHandle[type]) {
        clearTimeout(timeHandle[type]);
        timeHandle[type] = null;
      }
    });
  };

  const focusPreRowCode = new Set(['arrowup']);
  const focusNextRowCode = new Set(['arrowdown', 'enter', 'numpadenter']);
  const moveFocusRowCode = new Set([...focusPreRowCode, ...focusNextRowCode]);
  const keyDowHandle = (e: any) => {
    if (isInComposition) {
      return;
    }
    const code = e.code.toLocaleLowerCase();
    if (moveFocusRowCode.has(code)) {
      /**
       * 先让当前元素失去焦点 因为可能存在当前元素失去焦点重新渲染表格饿可能
       * 如果通过下一行获得焦点使得当前元素失去焦点 由于重绘原因会导致获取重绘前的元素
       */
      const target = e.target;
      target?.blur?.();
      let num = 0;
      if (focusPreRowCode.has(code)) {
        num = -1;
      } else if (focusNextRowCode.has(code)) {
        num = 1;
      }
      if (!num) {
        return;
      }
      nextTick(() => {
        focusNextRow(num, true, target);
      });
      return;
    }
    if (
      ops.horizontalMovement &&
      (code === 'arrowleft' || code === 'arrowright')
    ) {
      clearTimeHandle();
      ops.maxRetryTime = ops.maxRetryTime || 1;
      const isFocusSibling = toNextInput(e, ops, timeHandle);
      if (isFocusSibling) {
        timeHandle.clickHandle = setTimeout(() => {
          clickHandle();
        }, 0);
      }
    }
  };

  let isInComposition = false;
  const compositionstartHandle = () => {
    isInComposition = true;
  };
  const compositionendHandle = () => {
    isInComposition = false;
  };

  const init = () => {
    container = ops.containerGetter();
    if (!container) {
      return;
    }
    container.addEventListener('click', clickHandle, true);
    container.addEventListener('keydown', keyDowHandle, true);
    container.addEventListener('compositionstart', compositionstartHandle);
    container.addEventListener('compositionend', compositionendHandle);
  };

  onMounted(init);
  onBeforeUnmount(() => {
    container = ops.containerGetter();
    if (!container) {
      return;
    }
    container.removeEventListener('click', clickHandle, true);
    container.removeEventListener('keydown', keyDowHandle, true);
    container.removeEventListener('compositionstart', compositionstartHandle);
    container.removeEventListener('compositionend', compositionendHandle);
    // clearTimeHandle();
  });
}

export {
  fillSetting,
  getLastColDefsRef,
  getPersistColumns,
  useTableColumnSetting,
  useRangeSelect,
  useNextRowFocus
};
