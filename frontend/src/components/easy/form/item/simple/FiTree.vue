<template>
  <div
    class="fi-cascader-tree-container js-not-hide-tree"
    tabindex="-1"
    @focus.capture="visibleChangeHandle(true)"
  >
    <el-popover
      :visible="visible"
      placement="bottom"
      :offset="20"
      :width="currentLabelMaxWidth"
      ref="popoverRef"
    >
      <template #reference>
        <fi-cascader
          :name="name"
          :label="label"
          :placeholder="placeholder"
          :callback="() => listPromise"
          :props="cascaderProps"
          popperClass="sf-cascader-tree-popper-hidden"
          :filter-method="undefined"
          v-bind="$attrs"
          ref="cascaderRef"
          :rawId="rawId"
          :showAllLevels="showAllLevels"
          @clear="clearHandle"
          @remove-tag="removeTagHandle"
        />
      </template>
      <div class="sf-cascader-tree-tree-container js-not-hide-tree">
        <div>
          <el-input
            v-model="filterWord"
            ref="filterInputRef"
            clearable
            placeholder="搜索目标"
            :prefix-icon="Icons.easySearchSearch"
          />
        </div>
        <div>
          <el-tree-v2
            :data="data"
            :props="cascaderProps"
            :height="208"
            :show-checkbox="cascaderProps.multiple"
            :check-strictly="cascaderProps.checkStrictly"
            @check-change="checkChangeHandle"
            ref="treeRef"
            :filter-method="filterTreeHandle"
            @node-expand="expandHandle"
          >
            <template #default="{ node }">
              <span
                @mouseover="mouseOverHandle(node.label, $event)"
                @mouseout="clearShowTip"
              >
                {{ node.label }}
              </span>
            </template>
          </el-tree-v2>
        </div>
      </div>
    </el-popover>
    <el-tooltip
      v-model:visible="tooltipVisible"
      content="Bottom center"
      placement="bottom"
      effect="light"
      trigger="click"
      virtual-triggering
      :virtual-ref="triggerRef"
    >
      <template #content>
        <span> {{ tipMsgRef }} </span>
      </template>
    </el-tooltip>
  </div>
</template>

<script lang="ts" setup>
import { ref, onMounted, onBeforeUnmount, nextTick } from 'vue';
import { ElInput, ElTreeV2 } from 'element-plus';
import { useShareData } from '../../../core/SharedData';
import { Icons } from '../../../common/Icons';
import { debounce } from 'lodash-es';
import { pinyinMatch } from '../../../core/CommonInternal';
import { PlainObject } from '../../../core/types';

const props = defineProps<{
  name: string[];
  label: string;
  noLabel?: boolean;
  doubleWidth?: boolean;
  placeholder: string;
  callback: () => Promise<any[]>;
  cascaderProps: {
    multiple?: boolean;
    emitPath?: boolean;
    value?: string;
    label?: string;
    children?: string;
    checkStrictly?: boolean;
  };
  useMaxWidth?: boolean;
  rawId?: boolean;
  showAllLevels?: boolean;
  /**
   * 1.当选中父节点时 子节点全部选中
   * 2.当取消父节点时 子节点全部取消
   * 3.当有子节点取消选中时 父节点取消选中
   * 4.当将子节点全部勾选时 父节点选中状态不变
   * 5.当父节点被选中 如若有新增得子节点项 子节点则默认选中
   * 需 checkStrictly 置为 true
   */
  toBottomSelect?: boolean;
}>();

defineOptions({
  inheritAttrs: false
});

const emit = defineEmits(['clear', 'remove-tag', 'visible-change']);

const clearHandle = () => {
  emit('clear');
};

const removeTagHandle = (v: any) => {
  emit('remove-tag', v);
};

const labelKey = props.cascaderProps?.label || 'label';
const valueKey = props.cascaderProps?.value || 'value';
const childrenKey = props.cascaderProps?.children || 'children';
const indentSizeRatio = 1.2;

const padding = '24px';
const indent = `${indentSizeRatio}em`;
const checkBox = '30px';
const tooltipVisible = ref(false);
const triggerRef = ref<HTMLElement>();
const tipMsgRef = ref('');
const visible = ref(false);
const popoverRef = ref();
const filterWord = ref('');
const filterInputRef = ref();

let minWordLength = 22;
const currentLabelMaxWidth = ref('0');
const minStr = `${minWordLength}em + ${5 * indentSizeRatio}em`;
const maxStr = `40em + ${5 * indentSizeRatio}em`;
const setWidth = (labelLength: number, level = 1) => {
  if (labelLength + level * indentSizeRatio <= minWordLength) {
    return;
  }
  const whiteSpaceStr = `${padding} + ${indent} * ${level} + ${checkBox}`;
  const result = `calc(${whiteSpaceStr} + clamp(${minStr}, ${labelLength}em, ${maxStr}))`;
  currentLabelMaxWidth.value = result;
  minWordLength = labelLength;
  nextTick(() => {
    const forceUpdate =
      popoverRef.value?.popperRef?.popperInstanceRef?.forceUpdate;
    forceUpdate?.();
  });
};
setWidth(minWordLength);

const params = useShareData('form', 'model');

let timeHandle: ReturnType<typeof setTimeout> | null = null;
const clearTipHandle = () => {
  if (timeHandle) {
    clearTimeout(timeHandle);
    timeHandle = null;
  }
};
const mouseOverHandle = (tip: string, e: any) => {
  clearTipHandle();
  timeHandle = setTimeout(() => {
    tipMsgRef.value = tip;
    const target = e.target as HTMLElement;
    triggerRef.value = target;
    tooltipVisible.value = true;
  }, 1000);
};
const clearShowTip = () => {
  clearTipHandle();
  tooltipVisible.value = false;
};

const filterTreeHandle = (query: string, data: any) => {
  if (!query.trim().length) {
    return true;
  }
  const result = pinyinMatch(data[labelKey], query.trim());
  if (result) {
    const node = treeRef.value.getNode(data[valueKey]);
    setWidth(node.label.length, node.level);
  }
  return result;
};

const setTreeValueByParams = (newValue: any[]) => {
  if (!newValue) {
    treeRef.value.setCheckedKeys([]);
    return;
  }
  if (props.cascaderProps.emitPath !== false) {
    const result = newValue.map((item: any[]) => {
      const realValue = [...item].pop();
      return realValue;
    });
    treeRef.value.setCheckedKeys(result || []);
  } else {
    treeRef.value.setCheckedKeys(newValue || []);
  }
};

let triggerClear = true;
onMounted(() => {
  const newValue = params[props.name[0]];
  if (Array.isArray(newValue) && !newValue.length) {
    triggerClear = false;
  }
  setTreeValueByParams(newValue);
});

watch(
  () => params[props.name[0]],
  (newValue) => {
    if (Array.isArray(newValue) && !newValue.length) {
      if (!triggerClear) {
        triggerClear = true;
      } else {
        clearHandle();
      }
    }
    setTreeValueByParams(newValue);
  }
);

const data = ref<any[]>([]);

const treeRef = ref();
const cascaderRef = ref();
let preVisibleStatus = false;

const visibleChangeHandle = (isShow: boolean) => {
  if (preVisibleStatus != isShow) {
    emit('visible-change', isShow);
  }
  preVisibleStatus = isShow;
  visible.value = isShow;
  if (!isShow) {
    filterWord.value = '';
  } else {
    nextTick(() => {
      filterInputRef.value?.focus();
    });
  }
};

let _maxWidth = 0;
const findMaxWidth = (data: any[], level = 1) => {
  for (const item of data) {
    const width = item[labelKey].length + level * indentSizeRatio;
    if (width > _maxWidth) {
      _maxWidth = width;
    }
    if (item[childrenKey]?.length) {
      findMaxWidth(item[childrenKey], level + 1);
    }
  }
};

const initBottomParams = (currentValue: string[] = []) => {
  if (!props.toBottomSelect) {
    setTreeValueByParams(currentValue);
    return;
  }
  const bottomKeys: string[] = [];
  for (const key of currentValue) {
    if (bottomKeys.includes(key)) {
      continue;
    }
    const _bottomKeys = getBottomKeys(key);
    bottomKeys.push(key, ..._bottomKeys);
  }
  setTreeValueByParams(bottomKeys);
  setParams(bottomKeys);
};
watch(data, (newData) => {
  if (newData.length) {
    treeRef.value.setData(newData);
    const newValue = params[props.name[0]];
    nextTick(() => {
      initBottomParams(newValue);
    });
  }
});

const listPromise = props.callback().then((_) => {
  data.value = _;
  if (!props.useMaxWidth) {
    for (const item of _) {
      const wordLength = item[labelKey].length;
      setWidth(wordLength);
    }
  } else {
    findMaxWidth(_);
    setWidth(_maxWidth, 0);
  }
  return data.value;
});

const expandHandle = (data: any, node: any) => {
  if (props.useMaxWidth) {
    return;
  }
  setWidth(node.label.length, node.level);
  if (node.children?.length) {
    for (const child of node.children) {
      setWidth(child.label.length, child.level);
    }
  }
};

const getParentPath = (key: string) => {
  const node = treeRef.value.getNode(key);
  const result = [key];
  let parent = node.parent;
  while (parent) {
    result.unshift(parent.key);
    parent = parent.parent;
  }
  return result;
};

const setParams = (value: any) => {
  const name = props.name[0];
  params[name] = value;
};

const isToBottomSelect = () => {
  return props.toBottomSelect && props.cascaderProps.checkStrictly;
};
const getBottomKeysFromNode = (node: any) => {
  const children: any[] = node.children;
  const result: string[] = [];
  if (children?.length) {
    for (const child of children) {
      result.push(child.key);
      const _result = getBottomKeysFromNode(child);
      result.push(..._result);
    }
  }
  return result;
};
const getBottomKeys = (key: string) => {
  const node = treeRef.value.getNode(key);
  const childrenKey = getBottomKeysFromNode(node);
  return childrenKey;
};
const getNotSelectedBottomKeys = (currentKey: string, selectedKeys: string) => {
  const selectedKeysMap: PlainObject = {};
  for (const key of selectedKeys) {
    selectedKeysMap[key] = true;
  }
  const childrenKeys = getBottomKeys(currentKey);
  const notSelectedKeys: string[] = [];
  for (const key of childrenKeys) {
    if (!selectedKeysMap[key]) {
      notSelectedKeys.push(key);
    }
  }
  return notSelectedKeys;
};

const getNeedSelectedKeys = (currentKey: string, selectedKeys: string) => {
  const selectedKeysMap: PlainObject = {};
  for (const key of selectedKeys) {
    selectedKeysMap[key] = true;
  }
  const childrenKeys = getBottomKeys(currentKey);
  const parentKeys = getParentPath(currentKey);
  const list = [...childrenKeys, ...parentKeys];
  for (const key of list) {
    Reflect.deleteProperty(selectedKeysMap, key);
  }
  const result = Object.keys(selectedKeysMap);
  return result;
};

const checkChangeHandle = debounce((data: PlainObject, checked: boolean) => {
  const onlyLeaf = !props.cascaderProps.checkStrictly;
  const keys = treeRef.value.getCheckedKeys(onlyLeaf);
  if (checked && isToBottomSelect()) {
    const notSelectedKeys = getNotSelectedBottomKeys(data.id, keys);
    if (notSelectedKeys.length) {
      keys.push(...notSelectedKeys);
      treeRef.value.setCheckedKeys(keys);
    }
  } else if (!checked && isToBottomSelect()) {
    const needSelectKeys = getNeedSelectedKeys(data.id, keys);
    keys.length = 0;
    keys.push(...needSelectKeys);
    treeRef.value.setCheckedKeys(keys);
  }
  if (props.cascaderProps.emitPath !== false) {
    const pathList = keys.map((key: string) => {
      return getParentPath(key);
    });
    setParams(pathList);
  } else {
    setParams(keys);
  }
}, 30);

function bodyClickHandle(e: any) {
  const isInPopper = e.target?.closest('.js-not-hide-tree');
  if (isInPopper) {
    return;
  }
  visibleChangeHandle(false);
}

const searchHandle = debounce((value: string) => {
  treeRef.value!.filter(value);
}, 30);

watch(filterWord, (newValue) => {
  searchHandle(newValue);
});

onMounted(() => {
  document.body.addEventListener('click', bodyClickHandle, true);
});

onBeforeUnmount(() => {
  document.body.removeEventListener('click', bodyClickHandle, true);
  clearTipHandle();
});
</script>

<style lang="scss" scoped>
.fi-cascader-tree-container:not(:has(.sf-cascader-cont)) {
  // display: none;
}
</style>

<style lang="scss" data-role="global-style">
.fi-cascader-tree-popper-hidden {
  display: none;
}
</style>
