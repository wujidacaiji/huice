/**
 * 租户隔离的sessionStorage
 */
import { getTenantContext } from './TenantContext';

// 租户前缀
function getTenantPrefix() {
  const { tenantId, userId } = getTenantContext();
  return `${tenantId}:${userId}:`;
}

function getItem(key: string) {
  return sessionStorage.getItem(getTenantPrefix() + key);
}

function setItem(key: string, value: string) {
  sessionStorage.setItem(getTenantPrefix() + key, value);
}

function removeItem(key: string) {
  sessionStorage.removeItem(getTenantPrefix() + key);
}

export default {
  getItem,
  setItem,
  removeItem
};
