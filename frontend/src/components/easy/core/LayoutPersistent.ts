import * as _ from 'lodash-es';
import tenantLocalStorage from './TenantLocalStorage';
import tenantLocalStorageAsync from './TenantLocalStorageAsync';
import tenantLocalStorageMemo from './TenantLocalStorageMemo';
import { ColumnPinnedType } from 'ag-grid-community';

// layout的远程存储Api
export type RemotePersistApi = (
  scope: string,
  path: string[],
  data: string | undefined
) => Promise<any>;

let remotePersistApi: RemotePersistApi | undefined;

export function setRemotePersistApi(api: RemotePersistApi) {
  remotePersistApi = api;
}

export function getRemotePersistApi() {
  return remotePersistApi;
}

export type LoadDefaultConfigApi = (pathList: string[]) => Promise<any>;

let loadDefaultConfigApi: LoadDefaultConfigApi | undefined;

export function setLoadDefaultConfigApi(api: LoadDefaultConfigApi) {
  loadDefaultConfigApi = api;
}

export function getLoadDefaultConfigApi() {
  return loadDefaultConfigApi;
}

const insertValueIntoMemo = (key: string, newValue: string) => {
  tenantLocalStorageMemo.setItem(key, newValue);
  tenantLocalStorageAsync.setItem(key, newValue, true);
  tenantLocalStorage.removeItem(key);
};

// 读取布局
export function getLayout<T>(
  scope: string,
  path: string[],
  def?: any,
  check?: (v: T) => boolean
): T {
  const key = [scope, ...path].join('~');
  let value = tenantLocalStorageMemo.getItem(key); //tenantLocalStorage.getItem(key);
  if (!value) {
    const storagedValue = tenantLocalStorage.getItem(key);
    if (!storagedValue) {
      return def;
    }
    value = storagedValue;
    insertValueIntoMemo(key, value);
  }

  const data = JSON.parse(value);
  if (check) {
    try {
      if (!check(data)) {
        return def;
      }
    } catch (e) {
      return def;
    }
  }

  return data;
}

export async function saveLayout(
  scope: string,
  path: string[],
  data: any,
  remotePersistFirst = false
) {
  const key = [scope, ...path].join('~');
  const value = JSON.stringify(data);

  // 需后端保存成功后才存入前端缓存
  if (remotePersistFirst) {
    await remotePersistApi?.(scope, path, value);
  } else {
    remotePersistApi?.(scope, path, value);
  }
  tenantLocalStorageMemo.setItem(key, value);
  tenantLocalStorageAsync.setItem(key, value, true);
}

export async function deleteLayout(
  scope: string,
  path: string[],
  remotePersistFirst = false
) {
  const key = [scope, ...path].join('~');

  // 需后端保存成功后才存入前端缓存
  if (remotePersistFirst) {
    await remotePersistApi?.(scope, path, undefined);
  } else {
    remotePersistApi?.(scope, path, undefined);
  }
  tenantLocalStorage.removeItem(key);
  tenantLocalStorageMemo.removeItem(key);
  tenantLocalStorageAsync.removeItem(key, true);
}

interface DataOperator<D> {
  // 获取当前存储数据唯一id的方法
  id: (data: D) => string;
  // 获取当前存储数据是否被固定的方法
  pinned: (data: D) => boolean | 'left' | 'right' | null | undefined; // 固定不可动
  // 获取当前缓存数据是否显示的方法
  isShow: (data: D) => boolean;
  // 设置当前缓存字段是否显示的方法
  setShow: (data: D, show: boolean, pd: any) => void;
  // 设置当前缓存数据固定方法
  setPinned?: (data: D, pinned: ColumnPinnedType, pd: any) => void;
}

function getPersistentPinned(
  persistDatas: { id: string; show: boolean; pinned?: ColumnPinnedType }[],
  id: string
) {
  const p = _.find(persistDatas, (e) => e.id == id);
  return p?.pinned;
}

function getPersistentShown(
  persistDatas: { id: string; show: boolean; pinned?: ColumnPinnedType }[],
  id: string
) {
  const p = _.find(persistDatas, (e) => e.id == id);
  return p?.show;
}

// 将保存的配置，与当前存在的配置融合
// 同时根据缓存信息设置字段显示/固定
type PersistDatas = { id: string; show: boolean; pinned?: ColumnPinnedType };
export function mergeLayout<D>(
  persistDatas: PersistDatas[],
  datas: D[],
  operator: DataOperator<D>,
  ignoreShownSort = false
) {
  let prevId: string | undefined;

  const leftPinned: D[] = [];
  const shownList: D[] = [];
  const rightPinned: D[] = [];
  const hiddenList: D[] = [];

  for (const data of datas) {
    const id = operator.id(data);
    const persistentPinned = getPersistentPinned(persistDatas, id);
    const persistentShown = getPersistentShown(persistDatas, id);
    const pinned =
      persistentPinned === undefined ? operator.pinned(data) : persistentPinned;
    const shown =
      persistentShown === undefined ? operator.isShow(data) : persistentShown;
    if (pinned) {
      // 固定列不可设置
      if (pinned == 'right') {
        rightPinned.push(data);
      } else {
        leftPinned.push(data);
      }

      if (id.startsWith('__')) {
        _.remove(persistDatas, (e) => e.id == id);
        continue;
      }
    }

    // vnode是comment
    if ((data as any).type && _.isSymbol((data as any).type)) {
      continue;
    }

    if (pinned != 'left' && pinned != 'right') {
      if (shown || ignoreShownSort) {
        shownList.push(data);
      } else {
        hiddenList.push(data);
      }
    }

    const p = _.find(persistDatas, (e) => e.id == id);
    if (p) {
      operator.setShow(data, p.show, p);
      operator.setPinned?.(data, p.pinned, p);
      prevId = id;
    } else {
      // 新增列
      if (prevId) {
        const i = _.findIndex(persistDatas, (e) => e.id == prevId);
        if (i >= 0) {
          // 在中间插入
          persistDatas.splice(i + 1, 0, {
            id,
            show: operator.isShow(data),
            pinned: operator.pinned(data)
          });
          continue;
        }
      }

      persistDatas.push({
        id,
        show: operator.isShow(data),
        pinned: operator.pinned(data)
      });
      prevId = undefined;
    }
  }

  // 根据缓存顺序执行排序
  const sortedByPersist = (list: D[]) => {
    const result = _.sortBy(list, (d) => {
      const id = operator.id(d);
      return _.findIndex(persistDatas, (x) => x.id == id);
    });
    return result;
  };

  const sortedLeftPinned = sortedByPersist(leftPinned);
  const sortedShown = sortedByPersist(shownList);
  const sortedRightPinned = sortedByPersist(rightPinned);
  const sortedHidden = sortedByPersist(hiddenList);

  /**
   * 根据状态对缓存重新做一次排序
   * 由于缓存可能一开始不存在（恢复默认等），此时会根据列的设置填充缓存
   * 列采用了 左侧固定/显示/右侧固定/隐藏的顺序，故需对缓存也采用改顺序
   */
  const sortPersist = function () {
    const leftPinned: PersistDatas[] = [];
    const shownList: PersistDatas[] = [];
    const rightPinned: PersistDatas[] = [];
    const hiddenList: PersistDatas[] = [];
    for (const item of persistDatas) {
      if (item.pinned == 'left') {
        leftPinned.push(item);
      } else if (item.pinned == 'right') {
        rightPinned.push(item);
      } else if (item.show || ignoreShownSort) {
        shownList.push(item);
      } else {
        hiddenList.push(item);
      }
    }
    persistDatas.length = 0;
    persistDatas.push(
      ...leftPinned,
      ...shownList,
      ...rightPinned,
      ...hiddenList
    );
  };
  sortPersist();

  return [
    ...sortedLeftPinned,
    ...sortedShown,
    ...sortedRightPinned,
    ...sortedHidden
  ];
}

export function mergeSubLayout<D>(
  persistDatas: PersistDatas[],
  datas: D[],
  operator: DataOperator<D>
) {
  const result: PersistDatas[] = [];

  const iteratorSubLayout = (datas: any[]) => {
    for (const data of datas) {
      if (!data.children?.length) {
        const id = operator.id(data);
        if (id.startsWith('__')) {
          continue;
        }
        if ((data as any).type && _.isSymbol((data as any).type)) {
          continue;
        }
        const p = _.find(persistDatas, (e) => e.id == id);
        if (p) {
          operator.setShow(data, p.show, p);
          result.push({
            id,
            show: p.show,
            pinned: false
          });
        } else {
          result.push({
            id,
            show: operator.isShow(data),
            pinned: false
          });
        }
      } else {
        iteratorSubLayout(data.children);
      }
    }
  };

  iteratorSubLayout(datas);

  const resultColDef: D[] = [];
  for (const data of datas) {
    if ((data as any).type && _.isSymbol((data as any).type)) {
      continue;
    }
    resultColDef.push(data);
  }

  persistDatas.length = 0;
  persistDatas.push(...result);
  return resultColDef;
}
