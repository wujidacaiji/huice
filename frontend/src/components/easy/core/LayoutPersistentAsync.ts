import * as _ from 'lodash-es';
import tenantLocalStorageAsync from './TenantLocalStorageAsync';

import {
  getRemotePersistApi,
  getLoadDefaultConfigApi
} from './LayoutPersistent';

// 读取布局
export async function getLayout<T>(
  scope: string,
  path: string[],
  def?: any,
  check?: (v: T) => boolean
): Promise<T> {
  const key = [scope, ...path].join('~');
  const value = await tenantLocalStorageAsync.getItem(key);
  if (!value) {
    return def;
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

export async function saveLayout(scope: string, path: string[], data: any) {
  const key = [scope, ...path].join('~');
  const value = JSON.stringify(data);

  const remotePersistApi = getRemotePersistApi();
  if (remotePersistApi) {
    await remotePersistApi(scope, path, value);
  }

  await tenantLocalStorageAsync.setItem(key, value);
}

export async function deleteLayout(scope: string, path: string[]) {
  const key = [scope, ...path].join('~');

  const remotePersistApi = getRemotePersistApi();
  if (remotePersistApi) {
    await remotePersistApi(scope, path, undefined);
  }

  await tenantLocalStorageAsync.removeItem(key);
}

async function getDefaultConfig(scope: string, path: string[]) {
  const api = getLoadDefaultConfigApi();
  if (!api) {
    return null;
  }
  try {
    const result = await api([[scope, ...path].join('~')]);
    return result;
  } catch (e) {
    return null;
  }
}

// 获取表格列恢复默认时列模板信息
export async function getTableDefaultConfig(path: string[]) {
  const result = await getDefaultConfig('table', path);
  return result;
}

// 获取查询项恢复默认时查询项模板信息
export async function getFieldDefaultConfig(path: string[]) {
  const result = await getDefaultConfig('search', path);
  return result;
}

interface DataOperator<D> {
  id: (data: D) => string;
  pinned: (data: D) => boolean | 'left' | 'right' | null | undefined; // 固定不可动
  isShow: (data: D) => boolean; // 是否显示
  setShow: (data: D, show: boolean, pd: any) => void;
}

// 将保存的配置，与当前存在的配置融合
export function mergeLayout<D>(
  persistDatas: { id: string; show: boolean }[],
  datas: D[],
  operator: DataOperator<D>
) {
  let prevId: string | undefined;

  const leftPinned: D[] = [];
  const middle: D[] = [];
  const rightPinned: D[] = [];

  for (const data of datas) {
    const id = operator.id(data);
    const pinned = operator.pinned(data);

    if (pinned) {
      // 固定列不可设置
      if (pinned == 'right') {
        rightPinned.push(data);
      } else {
        leftPinned.push(data);
      }

      _.remove(persistDatas, (e) => e.id == id);
      continue;
    }

    // vnode是comment
    if ((data as any).type && _.isSymbol((data as any).type)) {
      continue;
    }

    middle.push(data);

    const p = _.find(persistDatas, (e) => e.id == id);
    if (p) {
      operator.setShow(data, p.show, p);
      prevId = id;
    } else {
      // 新增列
      if (prevId) {
        const i = _.findIndex(persistDatas, (e) => e.id == prevId);
        if (i >= 0) {
          // 在中间插入
          persistDatas.splice(i + 1, 0, { id, show: operator.isShow(data) });
          continue;
        }
      }

      persistDatas.push({ id, show: operator.isShow(data) });
      prevId = undefined;
    }
  }

  // 执行排序
  const sorted = _.sortBy(middle, (d) => {
    const id = operator.id(d);
    return _.findIndex(persistDatas, (x) => x.id == id);
  });

  return [...leftPinned, ...sorted, ...rightPinned];
}
