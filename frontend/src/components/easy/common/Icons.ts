import { easyIcon } from './EasyIcon';
import {
  Setting as IconSetting,
  Delete as IconDelete,
  Refresh as IconRefresh
} from '@element-plus/icons-vue';

// SVG icon name constants (matching symbolId pattern: icon-[dir]-[name])
const IconNames = {
  easyAdd: 'easy-add',
  easyCollapseSearchCondition: 'easy-collapse-search-condition',
  easyColumnSetting: 'easy-column-setting',
  easyCopyDocument: 'easy-copy-document',
  easyDot: 'easy-dot',
  easyDraggable: 'easy-draggable',
  easyExpandSearchCondition: 'easy-expand-search-condition',
  easyExport: 'easy-export',
  easyMessageTip: 'easy-message-tip',
  easyNodata: 'easy-nodata',
  easyPrintLoading: 'easy-print-loading',
  easyRefresh: 'easy-refresh',
  easySetting: 'easy-setting',
  easyCmdPushpinactive: 'easy-cmd-pushpinactive',
  easyCmdThumbtack: 'easy-cmd-thumbtack',
  easySearchDelete: 'easy-search-delete',
  easySearchReset: 'easy-search-reset',
  easySearchSave: 'easy-search-save',
  easySearchSearch: 'easy-search-search',
  easySearchSetting: 'easy-search-setting',
  easySearchTop: 'easy-search-top',
};

const IconExport = easyIcon(IconNames.easyExport);

// svg 组件缓存
const iconCacheMap = new Map();

const Icons: Record<string, any> = new Proxy(
  {},
  {
    get(_, prop: string) {
      const name = (IconNames as any)[prop];
      if (!name) return null;

      if (iconCacheMap.has(name)) {
        return iconCacheMap.get(name);
      }

      const component = easyIcon(name);
      iconCacheMap.set(name, component);
      return component;
    }
  }
);

export {
  IconSetting,
  IconDelete,
  IconRefresh,
  IconExport,
  Icons,
  IconNames,
};
