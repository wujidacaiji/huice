/**
 * 租户隔离的indexdb
 */
import { getTenantContext } from './TenantContext';

import { get, set, del, entries, clear, createStore } from 'idb-keyval';

// 用于识别用户是否手工清除了indexdb
const notClearKey = '__not-clear__';

const customStore = createStore('userconfig-db', 'userconfig-store');

// 租户前缀
function getTenantPrefix() {
  const { tenantId, userId } = getTenantContext();
  return tenantId + ':' + userId + ':';
}

async function getItem(key: string, useConfigStore?: boolean) {
  let value = await get<string>(
    getTenantPrefix() + key,
    useConfigStore ? customStore : undefined
  );
  // TODO 过渡, 后面要删除
  if (value === undefined) {
    // 查老key
    const { tenantId } = getTenantContext();
    const prefix = tenantId + ':';

    value = localStorage.getItem(prefix + key) as any;
    // 老key存在, 换成新key
    if (value !== null) {
      await set(key, value);
      localStorage.removeItem(prefix + key);
    }
  }

  return value;
}

function setItem(key: string, value: string, useConfigStore?: boolean) {
  return set(
    getTenantPrefix() + key,
    value,
    useConfigStore ? customStore : undefined
  );
}

function removeItem(key: string, useConfigStore?: boolean) {
  return del(getTenantPrefix() + key, useConfigStore ? customStore : undefined);
}

async function getAll(useConfigStore?: boolean) {
  const store = useConfigStore ? customStore : undefined;

  const list = await entries<string, string>(store);

  const prefix = getTenantPrefix();

  // 如果没有__not-clear__, 说明用户手工清除了
  const prefixNotClearKey = prefix + notClearKey;
  if (!list.find(([key]) => key == prefixNotClearKey)) {
    // 清空store
    await clear(store);

    // 设置一个__not-clear__
    await set(prefixNotClearKey, 1, store);

    return { success: false, list: [] };
  }

  const prefixLen = prefix.length;

  const filterList = list
    // 只保留当前用户的
    .filter(([key]) => key.startsWith(prefix))
    // 去掉prefix前缀
    .map(([key, value]) => [key.substring(prefixLen), value]);

  return { success: true, list: filterList };
}

export default {
  getItem,
  setItem,
  removeItem,
  getAll
};
