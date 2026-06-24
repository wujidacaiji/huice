type CanEditSharedShortcuts = () => Promise<boolean>;

type CanCheckShortcutsNum = () => Promise<boolean>;

type QuickNumResult = {
  common: {
    name?: string;
    leftMillSeconds?: string;
    recordNum?: number;
  }[];
  shared: {
    name?: string;
    leftMillSeconds?: string;
    recordNum?: number;
  }[];
};

type QuickNumParam = {
  common: {
    name: string;
    params: any;
  }[];
  shared: {
    name: string;
    params: any;
  }[];
};

type RefreshShortcutsNum = (params: QuickNumParam) => MessagePort;

let _canEditSharedShortcuts: CanEditSharedShortcuts | null = null;

export function setcanEditSharedShortcuts(
  editSharedShortcuts: CanEditSharedShortcuts
) {
  _canEditSharedShortcuts = editSharedShortcuts;
}

export function canEditSharedShortcuts() {
  if (!_canEditSharedShortcuts) {
    return Promise.resolve(false);
  }
  return _canEditSharedShortcuts();
}

let _canCheckShortcutsNum: CanCheckShortcutsNum | null = null;

export function setCanCheckShortcutsNum(
  canCheckShortcutsNum: CanCheckShortcutsNum
) {
  _canCheckShortcutsNum = canCheckShortcutsNum;
}

export function canCheckShortcutsNum() {
  if (!_canCheckShortcutsNum) {
    return Promise.resolve(false);
  }
  return _canCheckShortcutsNum();
}

let _refreshShortcutsNum: RefreshShortcutsNum | null = null;

export function setRefreshShortcutsNum(
  refreshShortcutsNum: RefreshShortcutsNum
) {
  _refreshShortcutsNum = refreshShortcutsNum;
}

export function refreshShortcutsNum(params: QuickNumParam) {
  if (!_refreshShortcutsNum) {
    return undefined;
  }
  return _refreshShortcutsNum(params);
}

export type {
  CanEditSharedShortcuts,
  RefreshShortcutsNum,
  CanCheckShortcutsNum,
  QuickNumParam,
  QuickNumResult
};
