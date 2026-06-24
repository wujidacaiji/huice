<!--搜索条件容器-->
<template>
  <div class="sc-cont" :style="`margin-bottom: ${marginBottom}`">
    <slot name="top" />
    <Shortcuts
      :no-shortcut="noShortcut"
      :show-shortcut-num="showShortcutNum"
      :shortcut-list="shortcutDatas"
      :shortcut-order-change-handle="shortcutOrderChangeHandle"
      :active-name="activeName"
      :query-shortcut="queryShortcut"
      :del-shortcut="delShortcut"
      :active-share-type="activeShareType"
      :shared-shortcut-datas="sharedShortcutDatas"
      :edit-shared-shortcuts-right="editSharedShortcutsRight"
      :shortcut-order-start-handle="shortcutOrderStartHandle"
    >
      <template #shortcuts-top="{ searchIndex }">
        <slot name="shortcuts-top" :searchIndex="searchIndex" />
      </template>
      <template #shortcuts>
        <slot name="shortcuts" />
      </template>
    </Shortcuts>

    <SfRegionContainer region="mid">
      <draggable
        :key="condsKey"
        :class="{ cond: true, compact: compact }"
        :list="defaultSlot"
        item-key="key"
        draggable=".drag"
        @change="onOrderChange"
      >
        <template #item="{ element }">
          <component
            :is="element.component"
            :key="element.key"
            @mouseover="mouseOverHandle(element.component, $event)"
            @mouseout="clearShowTip"
          />
        </template>

        <template #footer>
          <div class="sf-query-btns">
            <SearchSubmitButton :buttonText="searchButtonText" />
            <el-tooltip
              content="清除"
              placement="bottom"
              :fallback-placements="['top', 'bottom']"
            >
              <SearchResetButton class="sf-query-reset" />
            </el-tooltip>

            <el-tooltip
              v-if="!noShortcut"
              content="保存筛选"
              placement="bottom"
              :fallback-placements="['top', 'bottom']"
            >
              <el-button
                class="sf-query-save"
                :icon="Icons.easySearchSave"
                @click="createShortcut"
              />
            </el-tooltip>

            <SearchConditionConfig v-if="!noSetting" />
          </div>
        </template>
      </draggable>
    </SfRegionContainer>

    <slot name="bottom" />
    <el-tooltip
      ref="tooltipRef"
      :visible="tipVisible"
      :virtual-ref="tipVirtualRef"
      virtual-triggering
      popper-class="singleton-tooltip"
      effect="light"
      placement="bottom-end"
      :show-arrow="false"
      :offset="5"
    >
      <template #content>
        <span> {{ tipMsgRef }} </span>
      </template>
    </el-tooltip>
    <div
      class="collapse-button-container"
      v-if="visibilityHandle.showCollapseButton"
    >
      <Icons.easyCollapseSearchCondition @click="collapseHandle" />
    </div>
  </div>
</template>

<script setup lang="ts">
import {
  ref,
  onBeforeUnmount,
  onDeactivated,
  onMounted,
  onActivated
} from 'vue';
import { getLayout } from '../../core/LayoutPersistent';
import { useShareData } from '../../core/SharedData';
import { Icons } from '../../common/Icons';
import Draggable from 'vuedraggable';
import { ElTooltip, ElButton } from 'element-plus';
import Shortcuts from './Shortcuts.vue';

import SearchSubmitButton from '../button/SearchSubmitButton.vue';
import SearchResetButton from '../button/SearchResetButton.vue';
import SearchConditionConfig from '../internal/SearchConditionConfig.vue';
import SfRegionContainer from '../SfRegionContainer.vue';
import { LayoutItem } from './type';
import useInitCondition from './useInitCondition';
import useInitShortcut from './useInitShortcut';

// 属性
defineProps<{
  noSetting?: boolean; // 是否显示设置按钮
  noShortcut?: boolean; // 是否支持快捷筛选
  searchButtonText?: string;
  showShortcutNum?: boolean; // 是否展示 快捷筛选的更新统计及统计后的数量
}>();

const tipVisible = ref(false);
// tooltip 显示的搜索条件组件
const tipVirtualRef = ref<HTMLElement>();
// tooltip 显示的信息
const tipMsgRef = ref('');

const visibilityHandle = useShareData(
  'search',
  'searchConditionVisibilityHandle'
);
const collapseHandle = () => {
  visibilityHandle.dispatch(false);
};

/**
 * 存在一个问题
 * 当从a页面切换到b页面得时候 会存在卸载当前页面延迟得问题（会先触发 onDeactivated 生命周期 但是页面未完全消失）
 * 从而导致在延迟中间将鼠标移动到查询字段上时 出现提示信息 之后切换到b页面 改信息未消失得问题
 * 这里加个变量 当为false时鼠标移动上去不触发提示
 */
let isCurrentPage = false;

let timeHandle: ReturnType<typeof setTimeout> | null = null;
const clearShowTip = () => {
  if (timeHandle) {
    clearTimeout(timeHandle);
    timeHandle = null;
  }
  tipVisible.value = false;
};

const mouseOverHandle = (component: any, e: any) => {
  clearShowTip();
  if (!isCurrentPage) {
    return;
  }
  timeHandle = setTimeout(() => {
    const target = e.target;
    const fieldTarget = target?.closest('.cond > *');
    tipVirtualRef.value = fieldTarget;
    tipMsgRef.value = component.props.label;
    tipVisible.value = true;
  }, 1000);
};

onBeforeUnmount(() => {
  isCurrentPage = false;
  clearShowTip();
});
onDeactivated(() => {
  isCurrentPage = false;
  clearShowTip();
});
onMounted(() => {
  isCurrentPage = true;
});
onActivated(() => {
  isCurrentPage = true;
});

// 搜索表单名
const searchName = useShareData('search', 'name');

// 加载布局
const layoutDatas = getLayout<LayoutItem[]>(
  'search',
  ['fields', searchName],
  [],
  (v) => !!v.push
);

const { defaultSlot, condsKey, compact, layout, marginBottom } =
  useInitCondition({
    layoutData: layoutDatas
  });

// 拖动移位置
function onOrderChange(evt: any) {
  const name = evt.moved.element.name;
  // const fromIndex = evt.moved.oldIndex;
  const toIndex = evt.moved.newIndex;

  // arrayMove(sortedFields, fromIndex, toIndex);

  layout.moveItem(name, toIndex);
}

const searchParams = useShareData('search', 'params');
const regionGetter = searchParams.$region;

// 判断查询条件是否要配置项(SfHiddenParam和SearchCondition之外的查询项不可配置)
// 不可配置项, 不参与保存和重置
// hidden组件以及非searchCondition default slot中的组件均不保存
const isConfigurableKey = (key: string) => {
  return regionGetter(key) == 'mid';
};

// 过滤掉不需要保存到快捷搜索中的参数
const filterOutOuterParams = (params: Record<string, any>) => {
  const keys = Object.keys(params);
  for (const key of keys) {
    const result = isConfigurableKey(key);
    if (!result) {
      Reflect.deleteProperty(params, key);
    }
  }
};

const {
  createShortcut,
  delShortcut,
  activeName,
  queryShortcut,
  shortcutDatas,
  shortcutOrderChangeHandle,
  shortcutOrderStartHandle,
  activeShareType,
  sharedShortcutDatas,
  editSharedShortcutsRight
} = useInitShortcut({
  filterOutOuterParams
});
</script>

<style lang="scss" scoped>
@import './search_condition.scss';
@include search-condition;
:deep(.sf-query-reset),
.sf-query-save,
:deep(.setting-btn) {
  border-color: #dcdcdc;
  color: var(--easy-search-button-initial-color, #999999);
  &:hover {
    color: var(--easy-primary-color, currentColor);
    background-color: transparent;
    border-color: currentColor;
  }
}

.collapse-button-container {
  background: #fff;
  text-align: center;
  line-height: 1;
  font-size: 0;
  :deep(.easy-icon) {
    width: 44px;
    height: 12px;
    cursor: pointer;
  }
}
</style>
