import { PlainObject } from '../core/types';
import { GridApi } from 'ag-grid-community';

export interface FormObjectId {
  data: PlainObject; // objectId 数据
  isValid?: () => boolean; // 判断参数是否为有效, 默认为true
}

export interface FormSubmitParams {
  before?: (data: PlainObject) => boolean | undefined; // 提交前执行, 返回false则终止提交
  after?: (result: any) => void; // 提交完成后执行
  //catch?: (data: PlainObject) => void,					// 异常处理
  //invalid?: (fields: ValidateFieldsError) => void,		// 无效输入字段
}

// FormSubmitButton handle回调参数
export type FormSubmit = (
  hookFunc?: (data: PlainObject) => boolean | undefined
) => Promise<any>;

// form中表格变更处理
// export type FormCellChangeHandle<T> = { [Key in keyof T]?: (event: CellValueChangedEvent<T>) => void };

// SearchPanel对外暴露的方法
export type IEasyForm = {
  // 执行字段验证
  validate(...props: string[]): Promise<boolean> | undefined;

  // 执行form提交
  submit(hook?: FormSubmitParams): Promise<any>;

  // 重置表单
  reset(): void;
};

// SearchTable对外暴露的方法
export type IFormTable<D = any> = {
  // 将下线
  agApi: () => GridApi<D>;
  api: () => GridApi<D>;

  refreshSummaryRow: () => void; // 刷新汇总行
};
