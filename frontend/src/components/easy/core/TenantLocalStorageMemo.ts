/**
 * 租户隔离的内存数据
 */
import { pull } from 'lodash-es';
import { getTenantContext } from './TenantContext';
import tenantLocalStorageAsync from './TenantLocalStorageAsync';

const storageCache = new Map<string, string>();

type Listener = (key: string, value: string) => void;
const listenerList: Listener[] = [];
const addListener = (callback: Listener) => {
  listenerList.push(callback);
};
const removeListener = (callback: Listener) => {
  pull(listenerList, callback);
};

const sendValueChange = (key: string, value: string) => {
  for (const callback of listenerList) {
    callback(key, value);
  }
};

// 租户前缀
let tenantPrefix = '';
// 判断租户有没更换
function checkTenantChanged() {
  const { tenantId, userId } = getTenantContext();
  const prefix = tenantId + ':' + userId + ':';
  if (tenantPrefix == prefix) return false;

  tenantPrefix = prefix;
  return true;
}

function setItem(key: string, value: string) {
  tryRestore();
  storageCache.set(key, value);
  sendValueChange(key, value);
  return value;
}

function removeItem(key: string) {
  tryRestore();
  storageCache.delete(key);
}

function getItem(key: string) {
  tryRestore();
  return storageCache.get(key);
}

async function restoreFromIndexDb() {
  // 清空内存
  storageCache.clear();

  // 读indexdb
  const { success, list } = await tenantLocalStorageAsync.getAll(true);

  for (const it of list) {
    storageCache.set(it[0], it[1]);
  }

  return success;
}

function tryRestore() {
  if (checkTenantChanged()) {
    restoreFromIndexDb();
  }
}

async function restoreFromLocal() {
  checkTenantChanged();
  return restoreFromIndexDb();
}

function entries() {
  return storageCache.entries();
}

export default {
  getItem,
  setItem,
  removeItem,
  restoreFromLocal,
  addListener,
  removeListener,
  entries
};
