import { IdLabel } from '../core/types';
/**
 * 下拉列表编辑器
 */
export interface DropdownEditor {
  // 新建选项时按钮提示文案 default 模式
  createText?: string;
  // 编辑选项时按钮提示文案 popper 模式
  editText?: string;
  // 编辑弹窗title
  editDialogTitle?: string;
  editDialogProps?: Record<string, any>;
  // 列表为空时的提示文字
  emptyTip?: string;

  create?: () => Promise<void>;
  edit?: (item: IdLabel) => Promise<void>;
  delete?: (item: IdLabel) => Promise<void>;
}
