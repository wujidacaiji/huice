import { isString } from 'lodash-es';
import { axiosRequest } from '../core/Common';

type RequestMeta = {
  method?: 'get' | 'post';
  path: string;
};

function saveRequestMeta(
  target: any,
  propertyName: string | undefined,
  method: 'get' | 'post' | 'put' | undefined,
  path: string
) {
  if (!propertyName) {
    target.prototype.$base = { method, path };
    return;
  }

  target.$apis || (target.$apis = {});
  target.$apis[propertyName] = {
    method,
    path
  };
}

/**
 * 模仿java的swagger注解
 */
export function RequestMapping(
  options:
    | {
        value: string; // url
        method?: 'get' | 'post' | 'put'; // http 方法
        name?: string; // 注释
      }
    | string
) {
  return function (target: any, propertyName?: string) {
    if (isString(options)) {
      saveRequestMeta(target, propertyName, undefined, options);
      return;
    }

    saveRequestMeta(target, propertyName, options.method, options.value);
  };
}

/**
 * 模仿java的swagger注解
 *   POST方法
 */
export function PostMapping(
  options: { value: string; name?: string } | string
) {
  return function (target: any, propertyName: string) {
    if (isString(options)) {
      saveRequestMeta(target, propertyName, 'post', options);
      return;
    }

    saveRequestMeta(target, propertyName, 'post', options.value);
  };
}

/**
 * 模仿java的swagger注解
 *   GET方法
 */
export function GetMapping(options: { value: string; name?: string } | string) {
  return function (target: any, propertyName?: string) {
    if (isString(options)) {
      saveRequestMeta(target, propertyName, 'get', options);
      return;
    }

    saveRequestMeta(target, propertyName, 'get', options.value);
  };
}

/**
 * 无用, 只是为了从java复制过来不报错
 */
// eslint-disable-next-line @typescript-eslint/no-unused-vars
export function ApiOperation(options: {
  value: string;
  httpMethod?: 'POST' | 'GET';
  notes?: string;
  tags?: string[];
}) {
  // eslint-disable-next-line @typescript-eslint/no-unused-vars, @typescript-eslint/no-empty-function
  return (target: any, propertyName: string) => {};
}

/**
 * 生成api实例的代理
 *  示例如下:
interface KvConfigBatchQueryVO {
  codeList: string[];
}

interface KvConfigVO {
  code: string;
  value: any;
  userId: number;
}

@RequestMapping('/main/base/kvconfig')
class TenantApi {
  @PostMapping({ value: '/getBatchConfig', name: '批量读取配置' })
  @ApiOperation({ value: '批量读取配置', httpMethod: 'POST' })
  getBatchConfigApi(query: KvConfigBatchQueryVO): Promise<KvConfigVO[]> {
    throw '';
  }
}

const api = apiInstance(TenantApi);
api
  .getBatchConfigApi({
    codeList: ['itemMatchingMethodSw', 'autoCreateOrderSw']
  })
  .then((e) => {
    console.info('result:', e);
  });
 */
export function apiInstance<M>(clazz: { prototype: M }) {
  const model = clazz.prototype as any;
  const methodMap = model.$apis as Record<string, RequestMeta>;

  const baseSetting = model.$base as RequestMeta | undefined;
  // 默认方法
  const defaultMethod = baseSetting?.method || 'post';
  // base路径
  let baseUri = baseSetting?.path.trim() || '';
  if (baseUri.endsWith('/')) {
    baseUri = baseUri.substring(0, baseUri.length - 1);
  }

  return new Proxy(
    {},
    {
      get(_, method: string) {
        const request = methodMap[method];
        return (data: any) => {
          const path = request.path;
          let uri: string;
          // 计算请求的uri
          if (path.startsWith('/')) {
            uri = baseUri + path;
          } else {
            uri = baseUri + '/' + path;
          }

          return axiosRequest(uri, request.method || defaultMethod, data);
        };
      }
    }
  ) as M;
}
