/**
 * 请求参数/快捷筛选转换接口
 */
import { PlainObject } from '../core/types';

export type QueryValueParams = {
  from: 'startSearch' | 'beforeSearch' | 'getParam' | 'fetchNum';
  key?: string;
};

abstract class AbstractQueryParam {
  abstract getQueryValue(ops?: QueryValueParams): any;
  abstract getPersistValue(ops?: QueryValueParams): any;

  private static transformValue(
    searchParams: PlainObject,
    method: 'getQueryValue' | 'getPersistValue',
    ops?: QueryValueParams
  ) {
    const sp: PlainObject = {};
    if (ops?.key != undefined) {
      const key = ops.key;
      const value = searchParams[key];
      if (value instanceof AbstractQueryParam) {
        const queryValue = value[method](ops);
        sp[key] = queryValue;
      } else {
        sp[key] = searchParams[key];
      }
      return sp;
    }
    for (let key of Object.keys(searchParams)) {
      const value = searchParams[key];
      if (value instanceof AbstractQueryParam) {
        const queryValue = value[method](ops);
        sp[key] = queryValue;
      } else {
        sp[key] = searchParams[key];
      }
    }
    return sp;
  }

  static transformQueryValue(
    searchParams: PlainObject,
    ops?: QueryValueParams
  ) {
    return AbstractQueryParam.transformValue(
      searchParams,
      'getQueryValue',
      ops
    );
  }

  static transformPersistValue(
    searchParams: PlainObject,
    ops?: QueryValueParams
  ) {
    return AbstractQueryParam.transformValue(
      searchParams,
      'getPersistValue',
      ops
    );
  }
}

export default AbstractQueryParam;
