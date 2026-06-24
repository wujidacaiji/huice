import { GridApi, ColumnPinnedType } from 'ag-grid-community';
import { ColumnGroupItem } from './table-config/type';

// 表格更的接口
export type TableCtx = {
  api: () => GridApi<any>;

  url?: string; // SearchTable绑定的url

  visibles: Record<string, boolean | 'deleted'>;
  columns: { name: string; title: string }[];
  showColumn: (name: string, visible: boolean, save: boolean) => void;
  moveColumn: (name: string, index: number) => void;
  restore: () => void;
  pinneColumn: (name: string, pinned: ColumnPinnedType, save: boolean) => void;
  pinneds: Record<string, ColumnPinnedType>;
  forbidHideColumns: string[]; // 不能隐藏的列
  columnGroupConfig?: ColumnGroupItem[];
};

// 表格操作菜单的接口
export type CmdbarApi = {
  cmdLabelMap: () => {
    id: string;
    label: string;
    info: string;
    show: boolean;
  }[];
  setVisible: (menuId: string, visible: boolean, save?: boolean) => void;
  moveCmd: (menuId: string, toIndex: number) => void;
  restore: () => void;
};
