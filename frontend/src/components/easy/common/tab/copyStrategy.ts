import { ColDef } from 'ag-grid-community';
import { PlainObject } from '../../core/types';
import { getTransformData } from '../../core/Transform';
import * as _ from 'lodash-es';
import { defaultValueGetter } from '../../core/TableUtil';

const virtuallyKeyReg = /^v([A-Z])/;
function getColumnKey(key: string) {
  if (!virtuallyKeyReg.test(key)) {
    return key;
  }
  const result = key.replace(virtuallyKeyReg, (_, $1) => {
    return $1.toLowerCase();
  });
  return result;
}

function adjustWhitespace(value: any) {
  if (typeof value !== 'string') {
    return value;
  }
  return value.replace(/\n|\t/g, ' ');
}

type ComplexTextItemMap = (
  key: string,
  value: any,
  label: string,
  data: PlainObject,
  show: boolean | number
) => string;
function complexTextItemMap(
  key: string,
  value: any,
  label: string,
  data: PlainObject,
  show: boolean | number
) {
  if (value && label) {
    return `${label}:${value}`;
  }
  return '';
}
function getComplexTextItem(
  data: PlainObject,
  visible: PlainObject,
  complex: any,
  map = complexTextItemMap
) {
  const text = Object.keys(visible)
    .filter((key) => visible[key])
    .map((key) => {
      const result = adjustWhitespace(data[key]);
      const label = complex.labels[key];
      return map(key, result, label, data, visible[key]);
    })
    .filter(Boolean)
    .join(',');
  return text;
}
function getComplexText(
  value: string | number,
  data: PlainObject | PlainObject[],
  col: PlainObject,
  emptyText = '--',
  map?: ComplexTextItemMap
) {
  if (!data || (Array.isArray(data) && !data.length)) {
    return emptyText;
  }
  let { complex } = col.headerComponentParams || {};
  // 兼容货品汇总页面货品明细=》不可配置列字段时headerComponentParams内无complex的情况
  if (
    !complex &&
    col?.cellRendererParams?.curComplexDef &&
    col?.cellRendererParams?.labels
  ) {
    complex = {
      visibles: col?.cellRendererParams?.curComplexDef,
      labels: col?.cellRendererParams?.labels || {}
    };
  }
  const visible = complex.visibles?.();
  if (Array.isArray(data)) {
    return data
      .map((item) => getComplexTextItem(item, visible, complex, map))
      .join(';');
  }
  return getComplexTextItem(data, visible, complex, map);
}

function getColumnComplexText(
  colId?: string,
  emptyText?: string,
  map?: ComplexTextItemMap
) {
  return function _(
    value: string | number,
    data: PlainObject,
    col: PlainObject
  ) {
    const columnData = colId ? data[colId] : data;
    return getComplexText(value, columnData, col, emptyText, map);
  };
}

function getTransformText(transform: string, value: string | number) {
  const transformData = getTransformData(transform);
  const result = transformData.value.find((item) => item.id == value);
  return result?.label;
}

function getCopyText(data: PlainObject, col: ColDef) {
  const { toCopyableText, transform } = col.cellRenderer || {};

  const key = getColumnKey(col.colId!);
  const text = adjustWhitespace(data[key]);

  // 组件定义得copy函数
  if (toCopyableText) {
    const result = toCopyableText(text, data, col);
    // 返回undefined表示无效, 需要进一步处理
    if (result !== undefined) {
      return result;
    }
  }

  // 组合列
  const { complex } = col.headerComponentParams || {};
  if (complex && complex.visibles) {
    return getComplexText(text, data, col);
  }

  // transform隐射
  if (transform) {
    return getTransformText(transform, text);
  }

  try {
    if (
      _.isFunction(col.valueGetter) &&
      col.valueGetter !== defaultValueGetter
    ) {
      return col.valueGetter({ data, value: text } as any);
    }
  } catch (e) {
    return text;
  }

  if (_.isFunction(col.cellRenderer) && (col.cellRenderer as any).isConvert) {
    return col.cellRenderer({ data, value: text });
  }

  return text;
}

export { getCopyText, getColumnComplexText as copyComplexSerialization };
