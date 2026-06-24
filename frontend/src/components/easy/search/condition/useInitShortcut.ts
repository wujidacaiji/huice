import { ref, unref, nextTick, onMounted, onBeforeUnmount, watch } from 'vue';
import * as _ from 'lodash-es';
import { useShareData } from '../../core/SharedData';
import { getLayout, saveLayout } from '../../core/LayoutPersistent';
import { PlainObject } from '../../core/types';
import { extract } from '../../core/Common';
import { canEditSharedShortcuts } from '../../core/shortcuts';
import { showDialog } from '../../core/EasyPopup';
import { useDomMoreWatcher } from '../../core/CommonInternal';
import SearchShortcutInputDialog from '../internal/SearchShortcutInputDialog.vue';
import { ShortcutItem } from './type';
import { TipError } from '../../core/Errors';
import AbstractQueryParam from '../AbstractQueryParam';
import { SHORTCUT_USE_CURRENT_VALUE_KEY } from '../types';

type Options = {
  filterOutOuterParams?: (params: PlainObject) => void;
  paramsChangeCallback?: (params: PlainObject) => void;
};

function useInitShortcut(options: Options) {
  const { filterOutOuterParams, paramsChangeCallback } = options;
  const shortcutsRef = ref<HTMLElement>();
  const commandRef = ref<HTMLElement>();

  const editSharedShortcutsRight = ref(false);
  canEditSharedShortcuts().then((result) => {
    editSharedShortcutsRight.value = result;
  });

  function findShortcutByName(name: string, isShareType?: boolean) {
    const _shortcutDatas = getShortcutDatas(isShareType);
    return _shortcutDatas.value.findIndex((item) => item.name == name);
  }

  let disconnectShortcut: (() => void) | undefined;
  function handleShortcutOverflow() {
    if (!commandRef.value) {
      return;
    }
    disconnectShortcut?.();
    const boxList = shortcutsRef.value!.getElementsByClassName(
      'search-list'
    ) as unknown as HTMLElement[];
    const more = commandRef.value.querySelector('.more') as HTMLElement;

    const changedCallback = () => {
      const count = Array.from(boxList).filter(
        (item) => item.style.visibility === 'visible'
      ).length;
      visibleCount.value = count;
      alwaysShow.value = false;
    };

    disconnectShortcut = useDomMoreWatcher(
      {
        root: commandRef.value,
        threshold: [0, 1],
        rootMargin: '0px -40px 0px 0px'
      },
      boxList,
      more,
      changedCallback
    );
  }

  const searchName = useShareData('search', 'name');
  const sharedTypePrefix = 'shared_';
  // 保存的快捷搜索
  const shortcutDatas = ref(
    getLayout<ShortcutItem[]>(
      'search',
      ['shortcut', searchName],
      [],
      (v) => !!v.push
    )
  );
  const sharedShortcutDatas = ref(
    getLayout<ShortcutItem[]>(
      'search',
      [`${sharedTypePrefix}shortcut`, searchName],
      [],
      (v) => !!v.push
    )
  );

  const shortcutTypes = {
    common: '0',
    share: '1'
  } as const;
  type ShortcutTypes = typeof shortcutTypes;
  type ShortcutValue = ShortcutTypes[keyof ShortcutTypes];
  const checkIsShareType = (type: ShortcutValue) => type == shortcutTypes.share;
  const getShortcutDatas = (isShareType?: boolean) => {
    return isShareType ? sharedShortcutDatas : shortcutDatas;
  };

  const visibleCount = ref(shortcutDatas.value.length);

  // 搜索表单名
  const searchParams = useShareData('search', 'params');

  // 快捷搜索区，是否显示more
  const alwaysShow = ref(false);

  async function createShortcut() {
    const existItems = extract(shortcutDatas.value, 'name');
    const sharedExistItems = extract(sharedShortcutDatas.value, 'name');
    const newSearch = await showDialog(
      SearchShortcutInputDialog,
      { existItems: existItems, sharedExistItems: sharedExistItems },
      {
        title: '保存为快捷筛选',
        customStyle: { width: '400px', height: '220px' }
      }
    );
    // 减少more闪烁
    alwaysShow.value = visibleCount.value !== shortcutDatas.value.length;
    // const params = _.cloneDeep(_.omitBy(searchParams, (e) => e === undefined));
    const persistValue = AbstractQueryParam.transformPersistValue(searchParams);
    const params = _.omitBy(persistValue, (e) => e === undefined);
    filterOutOuterParams?.(params);
    const isShareType = checkIsShareType(newSearch.type);
    const _shortcutDatas = getShortcutDatas(isShareType);
    const cloneShortcutDatas = [..._shortcutDatas.value];
    // 共享的快捷筛选在保存快捷项时将对应key的label信息保存下来
    // 目的在于当共享快捷筛选项中的某个key在非主账号中不存在时，提示该label不存在并不在请求
    if (isShareType) {
      const labelInfo = Object.keys(params).reduce((result, key) => {
        result[key] = findFieldItemByKey(key)?.label;
        return result;
      }, {} as PlainObject);
      cloneShortcutDatas.unshift({ name: newSearch.name, params, labelInfo });
    } else {
      cloneShortcutDatas.unshift({ name: newSearch.name, params });
    }
    await saveShortcutLayout(isShareType, cloneShortcutDatas);
    _shortcutDatas.value = cloneShortcutDatas;
    nextTick(handleShortcutOverflow);
  }

  async function delShortcut(name: string, isShareType?: boolean) {
    // 减少more闪烁
    alwaysShow.value = visibleCount.value !== shortcutDatas.value.length;
    const index = findShortcutByName(name, isShareType);
    const _shortcutDatas = getShortcutDatas(isShareType);
    const cloneShortcutDatas = [..._shortcutDatas.value];
    cloneShortcutDatas.splice(index, 1);
    await saveShortcutLayout(isShareType, cloneShortcutDatas);
    _shortcutDatas.value = cloneShortcutDatas;
    nextTick(handleShortcutOverflow);
  }

  async function moveFirst(index: number, isShareType?: boolean) {
    const _shortcutDatas = getShortcutDatas(isShareType);
    const cloneShortcutDatas = [..._shortcutDatas.value];
    const item = cloneShortcutDatas.splice(index, 1);
    cloneShortcutDatas.unshift(...item);
    await saveShortcutLayout(isShareType, cloneShortcutDatas);
    _shortcutDatas.value = cloneShortcutDatas;
  }

  function saveShortcutLayout(
    isShareType: boolean | undefined,
    shortcutDatas: ShortcutItem[]
  ) {
    const prefix = isShareType ? sharedTypePrefix : '';
    return saveLayout(
      'search',
      [`${prefix}shortcut`, searchName],
      shortcutDatas,
      true
    );
  }

  // 当前搜索项
  const activeName = ref('');
  const activeShareType = ref(false);
  const setAndQuery = useShareData('search', 'set');
  let activeParams: PlainObject | undefined;

  // 分页参数
  const pagination = useShareData('search', 'pagination');
  const reset = useShareData('search', 'reset');
  const layout = useShareData('search', 'layout');

  type FieldInterface = {
    label: string; // 字段名
    name: string | string[]; // 注册name
    hideNotify: (hidden: boolean) => void; // 隐藏通知
    reset: () => void; // 重置输入
    set: (val: any, params: PlainObject) => void; // 设置参数
    persist?: () => void; // 保持搜索条件
    defaultHide?: boolean; // 默认隐藏
  };
  type FieldInterfaceMap = Record<string, FieldInterface>;

  // 根据key查找注册的字段信息，该key可能是注释字段信息name数组中的非第一项
  const findFieldItemByKey = (key: string) => {
    const fieldMap: FieldInterfaceMap = layout.fieldInterfaceMap;
    if (fieldMap[key]) {
      return fieldMap[key];
    }
    const result = Object.values(fieldMap).find((item) => {
      const name = item.name;
      if (Array.isArray(name)) {
        return name.flat().includes(key);
      }
      return name == key;
    });
    return result;
  };

  const findNotShowField = (parmas: PlainObject, conditions: PlainObject) => {
    const isHidden = layout.isHidden;
    const usedKeys = Object.keys(parmas).filter(
      (key) =>
        parmas[key] != undefined &&
        parmas[key] != SHORTCUT_USE_CURRENT_VALUE_KEY
    );
    const notShowField = usedKeys.reduce((result, key) => {
      const field = findFieldItemByKey(key);
      if (field) {
        const name = Array.isArray(field.name) ? field.name[0] : field.name;
        if (isHidden(name)) {
          result.push(field.label);
        }
      } else {
        const label = conditions.labelInfo?.[key];
        result.push(label);
      }
      return result;
    }, [] as string[]);
    return notShowField;
  };

  async function queryShortcut(name: string, isShareType?: boolean) {
    if (activeName.value === name && activeShareType.value == !!isShareType) {
      // 取消选中 重制筛选项
      activeName.value = '';
      pagination.page = 1;
      await reset({
        excludesMidResetOnly: true // 取消选中时，已选的系统筛选不清空
      });
      return;
    }
    const index = findShortcutByName(name, isShareType);
    const _shortcutDatas = getShortcutDatas(isShareType);
    const conditions = _shortcutDatas.value[index];
    activeParams = conditions.params;
    // 点击共享快捷筛选项时，当快捷项有字段被隐藏项或不存在时，提示并放弃请求
    if (isShareType) {
      const notShowField = findNotShowField(activeParams, conditions);
      if (notShowField.length) {
        throw new TipError(`无${notShowField.join(',')}筛选项，请先进行配置`);
      }
    }
    await setAndQuery(activeParams, false, true);
    activeName.value = name;
    activeShareType.value = !!isShareType;
    activeParams = conditions.params;
  }

  // 重新搜索时, 调整快捷搜索状态
  watch(
    searchParams,
    (ps) => {
      /**
       * 删除组件时会触发该事件
       * SharedData下registerUnmount 聚合组件隐藏时会触发，因为用到的sf-xxx确实会卸载，sf-xxx隐藏时不会，此时仅卸载了el-xxx
       * 这里会导致将快捷保存的数据做修改 导致下次搜素搜素条件丢失
       * eg
       *  快捷筛选保存一项聚合组件数据 查询后隐藏该聚合组件 再显示出该聚合组件 点击快捷稍逊 则快捷筛选对应的聚合组件数据丢失
       */

      // filterOutOuterParams?.(activeParams || {});
      const persistValue = AbstractQueryParam.transformPersistValue(unref(ps));
      if (activeName.value && !_.isMatch(persistValue, activeParams!)) {
        activeParams = undefined;
        activeName.value = '';
      }
      paramsChangeCallback?.(ps);
    },
    { deep: true }
  );

  let shortcutOrderStartData: ShortcutItem[] = [];
  function shortcutOrderStartHandle(isShareType?: boolean) {
    const _shortcutDatas = getShortcutDatas(isShareType);
    shortcutOrderStartData = [..._shortcutDatas.value];
  }

  async function shortcutOrderChangeHandle(isShareType?: boolean) {
    const _shortcutDatas = getShortcutDatas(isShareType);
    try {
      await saveShortcutLayout(isShareType, _shortcutDatas.value);
    } catch (e) {
      _shortcutDatas.value = shortcutOrderStartData;
      return Promise.reject(e);
    } finally {
      nextTick(handleShortcutOverflow);
    }
  }

  onMounted(() => {
    handleShortcutOverflow();
  });

  onBeforeUnmount(() => {
    disconnectShortcut?.();
  });

  return {
    visibleCount,
    shortcutsRef,
    commandRef,
    createShortcut,
    delShortcut,
    moveFirst,
    activeName,
    queryShortcut,
    alwaysShow,
    shortcutDatas,
    sharedShortcutDatas,
    shortcutOrderChangeHandle,
    shortcutOrderStartHandle,
    activeShareType,
    editSharedShortcutsRight
  };
}

export default useInitShortcut;
