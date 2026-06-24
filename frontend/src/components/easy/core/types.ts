import { AxiosResponse } from 'axios';

export type PlainObject = Record<string, any>;

// 列表的Id类型
export type ListId = number | string | undefined;

export interface IdLabel {
  id: number | boolean | string;
  label: string;
  disabled?: boolean;
  hidden?: boolean; // 可编辑下拉项中编辑按钮是否隐藏
  class?: string; // 下拉项自定义类名
}

export type IdLabelList = IdLabel[];

// 优化el-tabs使用
export type ActiveTabs = Record<string, boolean | 'hidden'> & {
  $name?: string;
};

// 租户上下文(信息来自统一登录login.huice.com)
export type TenantContext = {
  /**
   * ### 租户ID
   */
  tenantId: string;
  /**
   * ### 用户名
   */
  userName: string;
  /**
   * 用户ID
   */
  userId: number;

  /**
   * ### sessionId, 登录时生成,更新jwt不会变
   */
  sessionId: string;

  /**
   * 掩码
   */
  mask: number;
};

// 租户上下文提供者
export interface TenantContextProvider {
  get(): Readonly<TenantContext>;
  clear(): void;
}

// Y项目的api接口返回值类型
export type OpenapiResponse<F extends (...args: any) => any> =
  ReturnType<F> extends Promise<AxiosResponse<{ data?: infer T }>> ? T : never;
