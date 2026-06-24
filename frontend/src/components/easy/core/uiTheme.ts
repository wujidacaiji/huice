type _UiTheme = {
  /**
   * ### 多选下拉筛选文本位置
   * default:element-plus默认光标交互
   * popper:筛选文本框在下拉选项中 且支持全选/反选/重置等
   */
  multipleSelectFilter: 'popper' | 'default';
  /**
   * ### 表格是否可以自由选择文本
   */
  freeSelectTableText: boolean;
  /**
   * ### 查询条件展示方式
   * config 隐藏的查询条件不向后端发送字段信息
   * popup 隐藏的查询条件会以弹出框的形式展现 且隐藏项会将字段发送给后端
   */
  searchConditionMode: 'config' | 'popup';
  /**
   * ### 下拉项编辑模式
   * popper 弹出新窗口编辑
   * default 在下拉项中编辑
   */
  selectOptionEditorMode: 'popper' | 'default';
};
type UiTheme = Partial<_UiTheme>;

const defaultTheme: UiTheme = {
  multipleSelectFilter: 'default',
  freeSelectTableText: false,
  searchConditionMode: 'config',
  selectOptionEditorMode: 'default'
};

function setUiTheme(newTheme: UiTheme) {
  Object.assign(defaultTheme, newTheme);
}

function getUiTheme<K extends keyof UiTheme>(key: K) {
  return defaultTheme[key];
}

export type { UiTheme };

export { setUiTheme, getUiTheme };
