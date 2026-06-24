// 协议抽象, 对错误的处理不同, 及分页

import { AxiosInstance, AxiosResponse, AxiosRequestConfig } from 'axios';
import { PlainObject } from './types';
import { TipError } from './Errors';
import { notifySuccess } from './EasyPopup';
import { toInteger, isString, isArray } from 'lodash-es';

type Response = {
  // 是否成功
  success: boolean;
  code: number;
  msg: string; // 错误消息

  // 返回的数据
  data: any;
};

// 分页参数
type PaginationParams = {
  // 分页大小
  pageSize: number;

  // 当前页
  currentPage: number;
};

// 分页查询结果
export type PaginationResult = {
  data: PlainObject[];
  totalCount: number;
};

// 接口差异抽象
export type ApiProtocol = {
  // 无错误返回 undefined
  parseResponse: (data: PlainObject) => Response;

  // 分页查询
  paginationRequest: (
    axios: AxiosInstance,
    url: string,
    searchParams: PlainObject | undefined,
    paginationParams: PaginationParams | undefined,
    config?: AxiosRequestConfig
  ) => Promise<PaginationResult>;

  // 总条数查询
  totalCountRequest?: (
    axios: AxiosInstance,
    url: string,
    searchParams: PlainObject | undefined,
    config?: AxiosRequestConfig
  ) => Promise<number>;
};

// y产品的协议
const erpy: ApiProtocol = {
  parseResponse: (data: PlainObject) => {
    return {
      success: data.code === 0 || !!data.success,
      code: data.errorCode || data.code,
      msg: data.msg,
      data: data.data
    };
  },

  totalCountRequest: async (
    axios: AxiosInstance,
    url: string,
    searchParams: PlainObject | undefined,
    config?: AxiosRequestConfig
  ) => {
    const resp = await axios.post(
      url,
      {
        ...(searchParams || {})
      },
      config
    );
    const result = assertRestResponse(resp);
    return result as number;
  },

  paginationRequest: async (
    axios: AxiosInstance,
    url: string,
    searchParams: PlainObject | undefined,
    paginationParams: PaginationParams | undefined,
    config?: AxiosRequestConfig
  ) => {
    const resp = await axios.post(
      url,
      {
        ...(searchParams || {}),
        ...(paginationParams
          ? {
              currentPage: paginationParams.currentPage,
              pageSize: paginationParams.pageSize
            }
          : {})
      },
      config
    );

    const result = (assertRestResponse(resp) ||
      (paginationParams ? {} : [])) as any;

    // 分页模式下
    if (paginationParams) {
      const data = result.data || [];
      const totalCount = toInteger(result.totalCount);

      return {
        totalCount,
        data
      };
    }

    const data = result || [];

    // 非分页
    return {
      totalCount: data.length,
      data: data
    };
  }
};

// 企业版协议
const erp2: ApiProtocol = {
  parseResponse: (data: PlainObject) => {
    return {
      success: !data.status,
      code: data.status,
      msg: data.message,
      data: data.data
    };
  },

  paginationRequest: async (
    axios: AxiosInstance,
    url: string,
    searchParams: PlainObject | undefined,
    paginationParams: PaginationParams | undefined,
    config?: AxiosRequestConfig
  ) => {
    /**
     * 企业版当请求第二页的数据时 total 字段会返回0
     * 故判断总条数逻辑为 当当前页为第一页时 使用后端返回的条数 否则使用-1
     * 当为-1时 表格组件会使用上次total结果
     */
    const getTotalNum = (resp: Record<string, any>) => {
      const respData = resp?.data?.data || {};
      const total = respData.total;
      if (paginationParams?.currentPage) {
        return paginationParams.currentPage > 1 ? -1 : total;
      }
      return 0;
    };

    const resp = await axios.post(url, searchParams || {}, {
      ...(config || {}),

      headers: paginationParams
        ? {
            'X-HC-Page': `${paginationParams.pageSize}-${
              paginationParams.currentPage - 1
            }-${paginationParams.currentPage == 1 ? 1 : 0}`,
            ...config?.headers
          }
        : { ...config?.headers }
    });

    if (resp.status < 200 || resp.status >= 300) {
      throw new TipError(resp.statusText);
    }

    if (resp.data.status) {
      throw new TipError(resp.data.message || '未知服务器错误', {
        code: resp.data.status
      });
    }

    const total = getTotalNum(resp);

    if (resp.headers['content-type'] == 'application/x-resultset') {
      const rows = parseResultSet(resp.data.data);

      const totalCount = paginationParams ? toInteger(total) : rows.length;

      return {
        totalCount,
        data: rows
      };
    }

    const result = resp.data;
    const data = result.data || [];
    if (paginationParams) {
      const totalCount = toInteger(total);

      return {
        totalCount,
        data
      };
    }

    return {
      totalCount: data.length,
      data: data
    };
  }
};

const apiProtocolMap = {
  erpy: erpy,
  erp2: erp2
};

// 默认协议为erpy
let apiProtocol: ApiProtocol = erpy;
export function getApiProtocol() {
  return apiProtocol;
}

export function setApiProtocol(protocol: ApiProtocol | 'erp2' | 'erpy') {
  if (isString(protocol)) {
    apiProtocol = apiProtocolMap[protocol];
  } else {
    apiProtocol = protocol;
  }
}

/////////////////////////////////////////////////
// application/x-resultset 转换
/*
const data = {
    data: {
        columns: ["tradeId", "tradeNo", ["tradeItemList", "specNo", "num", ["newsub", "name", "age" ]]],
        data: [
            [
                1,
                "JY00001",
                [
                    [
                        "GS00088",
                        1,
                        [
                            ["name1", 20]
                        ]
                    ]
                ]
            ],
            [
                2,
                "JY00002",
                [
                    [
                        "GS00099",
                        1,
                        [
                            ["name2", 30],
                            ["name4", 40]
                        ]
                    ],
                    [
                        "GS00088",
                        2,
                        [
                            ["name3", 30]
                        ]
                    ]
                ]
            ],
        ]
    }
}

转成

[
    {
        "tradeId": 1,
        "tradeNo": "JY00001",
        "tradeItemList": [
            {
                "specNo": "GS00088",
                "num": 1,
                "newsub": [
                    {
                        "name": "name1",
                        "age": 20
                    }
                ]
            }
        ]
    },
    {
        "tradeId": 2,
        "tradeNo": "JY00002",
        "tradeItemList": [
            {
                "specNo": "GS00099",
                "num": 1,
                "newsub": [
                    {
                        "name": "name2",
                        "age": 30
                    },
                    {
                        "name": "name4",
                        "age": 40
                    }
                ]
            },
            {
                "specNo": "GS00088",
                "num": 2,
                "newsub": [
                    {
                        "name": "name3",
                        "age": 30
                    }
                ]
            }
        ]
    }
]
*/
function resultSetDeserializer(
  columns: (string | string[])[]
): (row: any[]) => PlainObject | null {
  // 复杂列序列化函数
  const complexColumnSerializers: (
    | ((row: any[]) => PlainObject | null)
    | null
  )[] = [];

  const columnCount = columns.length;

  for (let i = 0; i < columnCount; i++) {
    const column = columns[i];
    if (isArray(column)) {
      // 数组第一列是主字段名
      const first = column.shift()!;
      // 余下的是子列名
      columns[i] = first;

      complexColumnSerializers.push(resultSetDeserializer(column));
    } else {
      complexColumnSerializers.push(null);
    }
  }

  return (row: any[]) => {
    if (!row) return null;
    const o = {} as PlainObject;

    for (let i = 0; i < columnCount; i++) {
      const field = columns[i] as string;
      const value = row[i];

      const s = complexColumnSerializers[i];
      if (s && value) {
        o[field] = value.map((item: any[]) => s(item));
      } else {
        o[field] = value;
      }
    }

    return o;
  };
}

function parseResultSet(resultset: any) {
  // 判断列里是否包含停用字段
  const columns = resultset.columns;
  const rows = resultset.data as any[][];
  const rowCount = rows.length;

  // resultset为空
  if (rowCount == 0) {
    return [];
  }

  const list = [] as (PlainObject | null)[];
  list.length = rowCount;

  const rowDeserializer = resultSetDeserializer(columns);

  for (let j = 0; j < rowCount; j++) {
    list[j] = rowDeserializer(rows[j]);
  }

  return list;
}

export function assertRestResponse<T, D>(
  resp: AxiosResponse<{ data?: T }, D>,
  successMsg?: string
): T {
  if (resp.status < 200 || resp.status >= 300) {
    throw new TipError(resp.statusText);
  }

  const result = apiProtocol.parseResponse(resp.data);

  if (!result.success) {
    throw new TipError(result.msg || '未知服务器错误', { code: result.code });
  }

  if (successMsg !== undefined) {
    notifySuccess(successMsg || result.msg || '操作成功');
  }

  if (resp.headers['content-type'] == 'application/x-resultset') {
    return parseResultSet(result.data) as T;
  }

  return result.data;
}
