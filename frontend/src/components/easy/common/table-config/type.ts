type TableColumnItem = {
  name: string;
  title: string;
  children?: TableColumnItem[];
  belongGroupName?: string;
};

type ColumnGroupItem = {
  groupName: string;
  groupKey: string;
  fieldKeys: string[];
};

export type { TableColumnItem, ColumnGroupItem };
