import { CascaderOption } from 'element-plus';
import { clone } from 'lodash-es';

type ValueItem = string | number;

// 多选时构造压缩格式
function compressMultipleValue(
  arr: ValueItem[][],
  optionsData?: CascaderOption[],
  useDeepPath?: boolean
) {
  if (!optionsData) {
    return undefined;
  }
  const selected = toOptionTree(arr);
  // 标记全选状态
  const selAll = markSelectAll(selected, optionsData);
  if (selAll) {
    return undefined;
  }
  const result: any[][] = [];
  for (const item of selected) {
    const row: any[] = [];
    collect(item, row, result);
  }
  return useDeepPath ? getEffectivelyPath(result) : result;
}

function toOptionTree(arr: ValueItem[][] = []) {
  const tree: CascaderOption[] = [];
  for (const item of arr) {
    toOptionTree2(tree, item);
  }

  return tree;
}

function toOptionTree2(tree: CascaderOption[], arr: ValueItem[]) {
  for (let i = 0; i < arr.length; i++) {
    const item = toOptionTree1(tree, arr, i);
    if (i == arr.length - 1) {
      break;
    }

    if (!item.children) {
      tree = [];
      item.children = tree;
    } else {
      tree = item.children;
    }
  }
}

function toOptionTree1(tree: CascaderOption[], arr: ValueItem[], i: number) {
  const val = arr[i];
  let item = tree.find((e) => e.value == val);
  if (!item) {
    item = { value: val };
    tree.push(item);
  }
  return item;
}

function markSelectAll(
  selected?: CascaderOption[],
  optionsData?: CascaderOption[]
) {
  if (!selected || !optionsData) {
    return true;
  }
  let selAll = true;
  for (const item of selected) {
    if (!item.children || !item.children.length) {
      item.leaf = true;
    } else {
      const val = item.value;
      const options = optionsData.find((e) => e.value == val);

      if (!markSelectAll(item.children, options?.children)) {
        selAll = false;
      } else {
        item.leaf = true;
      }
    }
  }
  return selAll && selected.length == optionsData.length;
}

function collect(
  selected: CascaderOption | undefined,
  row: any[],
  result: any[][],
  all?: boolean
) {
  if (!selected) return;

  if (all) {
    row.push(null);
  } else {
    row.push(selected.value);
  }

  if (selected.leaf) {
    if (selected.children && selected.children.length) {
      pushNull(selected.children[0], row);
    }

    result.push(row);
  } else if (!selected.children || !selected.children.length) {
    result.push(row);
  } else {
    for (const item of selected.children || []) {
      const tmp = clone(row);
      collect(item, tmp, result, false);
    }
  }
}

function pushNull(selected: CascaderOption, row: any[]) {
  row.push(null);
  if (selected.children?.[0]) {
    pushNull(selected.children?.[0], row);
  }
}
function getEffectivelyPath(data?: ValueItem[][]) {
  if (!Array.isArray(data)) {
    return data;
  }
  const list = data.map((item) => {
    if (!Array.isArray(item)) {
      return item;
    }
    const index = item.findIndex((_) => _ === null);
    const effectivelyIndex = index == -1 ? item.length : index;
    return item[effectivelyIndex - 1];
  });
  return list;
}

function unCompressMultipleValue(
  arr: ValueItem[][],
  optionsData?: CascaderOption[],
  useDeepPath?: boolean
) {
  if (!optionsData) {
    return arr;
  }
  const result = [];
  for (let item of arr) {
    // 当 useDeepPath为true时数据为一维数组 此时需获取到上下级数据来实现数据补充完整
    if (!Array.isArray(item) && useDeepPath) {
      item = getCompletePath(item, optionsData) || [];
    }
    const nullIndex = item.findIndex((_) => _ == null);
    if (nullIndex == -1 && !useDeepPath) {
      result.push(item);
    } else {
      let currentValue: CascaderOption | null | undefined = null;
      item.forEach((value: any, index: number) => {
        if (value !== null) {
          const target =
            index == 0 ? optionsData : currentValue?.children ?? [];
          currentValue = target?.find((treeValue) => treeValue.value == value);
        }
      });
      const validList = item.filter((_) => _ !== null);
      rmNull(validList, currentValue, result);
    }
  }
  return result;
}

function getCompletePath(
  value: ValueItem,
  optionsData?: CascaderOption[]
): ValueItem[] | undefined {
  for (const item of optionsData || []) {
    if (item.value == value) {
      return [item.value];
    }
    if (item.children?.length) {
      const result: ValueItem[] | undefined = getCompletePath(
        value,
        item.children
      );
      if (result) {
        return [item.value as ValueItem, ...result];
      }
    }
  }
  return undefined;
}

function rmNull(
  initList: ValueItem[],
  currentTarget: any,
  result: ValueItem[][]
) {
  const children = currentTarget?.children;
  if (children && children.length) {
    for (const c of children) {
      const currentList = [...initList];
      currentList.push(c.value);
      rmNull(currentList, c, result);
    }
  } else {
    result.push(initList);
  }
}

export { unCompressMultipleValue, compressMultipleValue };

export type { ValueItem };
