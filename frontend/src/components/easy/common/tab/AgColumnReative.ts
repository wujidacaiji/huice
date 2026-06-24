import { Ref, watch, nextTick } from 'vue';
import { GridApi, GridOptions, ColDef, ColumnApi } from 'ag-grid-community';
import { isFunction, cloneDeep, debounce } from 'lodash-es';
import { copyObject } from '../../core/Common';
import { $t } from '../../core/i18n';

// ag-grid的ColDef定义，增加两项响应式:
// 1. headerName为Ref<string>
// 2. forceHide:Ref<boolean> 是否强制隐藏列
export function useAgColumnReactive(
  realColDefs: ColDef<any>[],
  gridOptions: GridOptions,
  visibles: Record<string, boolean | 'deleted'>, // 列是否显示
  columns: { name: string; title: string }[], // field => name映射
  forbidHideColumns: string[] // 禁止隐藏的列
) {
  // hide的原值
  const oldHideMap: Record<string, boolean | undefined> = {};
  // 是否强制隐藏
  const forceHideColumns: string[] = [];

  let agApi: GridApi;
  let columnApi: ColumnApi;

  let pendingNameMap: Record<string, string> = {};
  let pendingVisibleMap: Record<string, boolean> = {};
  const localConfigFields = new Set<string>(); // 本地配置的字段

  const onGridReady = gridOptions.onGridReady;
  gridOptions.onGridReady = (event) => {
    agApi = event.api;
    columnApi = event.columnApi;

    onGridReady?.(event);

    // 更新缓存的
    for (const [fieldName, newName] of Object.entries(pendingNameMap)) {
      const colDef = agApi.getColumnDef(fieldName);
      if (colDef) {
        colDef.headerName = newName;
      }
    }

    if (Object.keys(pendingNameMap).length) {
      agApi.refreshHeader();
      pendingNameMap = {};
    }

    for (const [fieldName, newVisible] of Object.entries(pendingVisibleMap)) {
      columnApi.setColumnVisible(fieldName, newVisible);
    }

    pendingVisibleMap = {};
  };

  const refreshHeaderDebounced = debounce(() => {
    agApi.refreshHeader();
  });

  function initEffectField(defs: ColDef<any>[]) {
    for (const field of defs) {
      if ((field as any).children?.length) {
        initEffectField((field as any).children);
      }
      // 字段名
      const fieldName = field.field!;

      // headerName reactive处理
      if (isFunction(field.headerName)) {
        const nameRef = field.headerName() as Ref<string>;
        // 初始化
        field.headerName = $t(nameRef.value);

        watch(nameRef, (newName) => {
          newName = $t(newName)!;
          field.headerName = newName;

          if (agApi) {
            const colDef = agApi.getColumnDef(fieldName);
            if (colDef) {
              colDef.headerName = newName;
              // 表头刷新时做截流
              // 可能存在多个header的name属性同时发生变化
              // 此时调用多次refreshHeader会导致表头渲染重复
              refreshHeaderDebounced();
            }
          } else {
            // ag 没有ready, 缓存起来
            pendingNameMap[fieldName] = newName;
          }

          // 更新columns中更名
          if (columns) {
            const column = columns.find((e) => e.name == fieldName);
            if (column) column.title = newName;
          }
        });
      }

      // hide可以是ref, 可动态控制是否默认显示
      if (isFunction(field.hide)) {
        const hideRef = field.hide() as Ref<boolean>;
        field.hide = hideRef.value;
        visibles[fieldName] = !field.hide;

        watch(hideRef, (newValue) => {
          // 设置原始值, 用于“恢复默认”
          field.hide = newValue;

          // 本地配置优先
          if (localConfigFields.has(fieldName)) {
            return;
          }
          visibles[fieldName] = !newValue;

          if (columnApi) {
            nextTick(() => {
              columnApi.setColumnVisible(fieldName, !newValue);
            });
          }
        });
      }

      // forceHide reactive处理
      if ((field as any).forceHide) {
        // 记录forceHide列
        forceHideColumns.push(fieldName);

        // 记录原值
        oldHideMap[fieldName] = field.hide;

        const forceHide = (field as any).forceHide() as Ref<boolean>;
        Reflect.deleteProperty(field, 'forceHide');

        if (forceHide.value) {
          field.hide = true;
          visibles[fieldName] = 'deleted';

          // ag 没有ready, 缓存起来
          pendingVisibleMap[fieldName] = false;
        }

        watch(forceHide, (newForce) => {
          // 从visibles删除, 使列配置界面不显示
          if (newForce) {
            visibles[fieldName] = 'deleted';
          } else {
            visibles[fieldName] = !oldHideMap[fieldName];
          }

          if (columnApi) {
            nextTick(() => {
              // 更新列显示
              columnApi.setColumnVisible(
                fieldName,
                newForce ? false : !oldHideMap[fieldName]
              );
            });
          } else {
            // ag 没有ready, 缓存起来
            pendingVisibleMap[fieldName] = newForce
              ? false
              : !oldHideMap[fieldName];
          }
        });
      }

      if ((field as any).forbidHide) {
        field.lockVisible = true;
        forbidHideColumns.push(fieldName);
        Reflect.deleteProperty(field, 'forbidHide');
      }
    }
  }

  // 处理ColDef中reactive属性
  initEffectField(realColDefs);

  // 修改oldHide
  function setColumnOldHide(name: string, hide: boolean | undefined) {
    if (forceHideColumns.includes(name)) {
      oldHideMap[name] = hide;
    }
    localConfigFields.add(name);
  }

  function getColumnOldHide(col: ColDef<any>) {
    const name = col.field!;
    if (forceHideColumns.includes(name)) {
      return oldHideMap[name];
    }
    return col.hide;
  }

  // 复制一份用于恢复
  const oldHideMapBak = cloneDeep(oldHideMap);
  function restoreColumnOldHide() {
    copyObject(oldHideMap, oldHideMapBak);
    localConfigFields.clear();
  }

  return { getColumnOldHide, setColumnOldHide, restoreColumnOldHide };
}
