import { ref, onBeforeUnmount } from 'vue';
import tenantLocalStorageMemo from './TenantLocalStorageMemo';

type Callback = (data: string) => void;

function useTenantLocalStorageItem(key: string) {
  const result = ref(tenantLocalStorageMemo.getItem(key));
  const callback = (storageKey: string, value: string) => {
    if (key == storageKey) {
      result.value = value;
    }
  };

  tenantLocalStorageMemo.addListener(callback);

  onBeforeUnmount(() => {
    tenantLocalStorageMemo.removeListener(callback);
  });

  return result;
}

function watchTenantLocalStorageItem(key: string, cb: Callback) {
  const callback = (storageKey: string, value: string) => {
    if (key == storageKey) {
      cb(value);
    }
  };

  onBeforeUnmount(() => {
    tenantLocalStorageMemo.removeListener(callback);
  });
}

export { useTenantLocalStorageItem, watchTenantLocalStorageItem };
