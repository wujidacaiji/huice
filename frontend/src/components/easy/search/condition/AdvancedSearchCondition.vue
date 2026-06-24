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
    />

    <SfRegionContainer region="mid">
      <draggable
        :key="condsKey"
        :class="{ cond: true, compact: compact }"
        :list="commonFields"
        item-key="key"
        group="advance_search_condition"
        @change="onOrderChange"
      >
        <template #item="{ element }">
          <component
            :is="element.component"
            :key="element.key"
            @mouseover="mouseOverHandle(element.component, '.cond', $event)"
            @mouseout="clearShowTip"
          />
        </template>

        <template #footer>
          <el-popover
            ref="popoverRef"
            placement="bottom"
            width="1000px"
            :show-arrow="false"
            :virtual-ref="buttonRef"
            trigger="click"
            virtual-triggering
            :visible="isShowAdvancedPopover"
            :teleported="false"
            popper-class="advanced-search-popover"
          >
            <template #default>
              <div class="advanced-search-list" @mouseup.capture="noop">
                <div class="filter-container">
                  <el-input
                    v-model="advancedSearchFilter"
                    class="filter-text"
                    placeholder="输入过滤条件"
                  />
                  <el-button
                    class="reset-advanced-field"
                    @click="resetAdvancedField"
                  >
                    重置布局
                  </el-button>
                </div>
                <Draggable
                  :list="advancedFields"
                  item-key="key"
                  class="drag_container"
                  animation="150"
                  group="advance_search_condition"
                  @change="onOrderChange"
                >
                  <template #item="{ element }">
                    <component
                      :is="element.component"
                      :key="element.key"
                      :class="element.hideByFilter ? 'hide' : ''"
                      @mouseover="
                        mouseOverHandle(
                          element.component,
                          '.drag_container',
                          $event
                        )
                      "
                      @mouseout="clearShowTip"
                    />
                  </template>
                </Draggable>
              </div>
            </template>
          </el-popover>
          <div class="sf-query-btns">
            <SearchSubmitButton />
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
            <el-tooltip
              content="高级查询"
              placement="bottom"
              :fallback-placements="['top', 'bottom']"
            >
              <el-button
                ref="buttonRef"
                v-click-outside="onClickOutside"
                class="sf-query-save"
                :icon="Icons.easyDot"
                :class="`advanced_button${isUsedAdvancedField ? ' used' : ''}`"
                @click="togglePopover"
              />
            </el-tooltip>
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
  </div>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue';
import { ElPopover, ElTooltip, ElInput, ElButton } from 'element-plus';
import { noop } from 'lodash-es';
import { getLayout, saveLayout } from '../../core/LayoutPersistent';
import { useShareData } from '../../core/SharedData';
import { Icons } from '../../common/Icons';
import Draggable from 'vuedraggable';

import SearchSubmitButton from '../button/SearchSubmitButton.vue';
import SearchResetButton from '../button/SearchResetButton.vue';
import SfRegionContainer from '../SfRegionContainer.vue';
import { ClickOutside as vClickOutside } from 'element-plus';
import PinyinMatch from 'pinyin-match';
import { SeachFieldItem } from './type';
import Shortcuts from './Shortcuts.vue';
import useInitCondition from './useInitCondition';
import useInitShortcut from './useInitShortcut';

// 属性
defineProps<{
  noSetting?: boolean; // 是否显示设置按钮
  noShortcut?: boolean; // 是否支持快捷筛选
  showShortcutNum?: boolean; // 是否展示 快捷筛选的更新统计及统计后的数量
}>();

const isShowAdvancedPopover = ref(false);
const buttonRef = ref();
const popoverRef = ref();
const advancedSearchFilter = ref('');
const showPopover = () => {
  isShowAdvancedPopover.value = true;
};

const hidePopover = () => {
  isShowAdvancedPopover.value = false;
  advancedSearchFilter.value = '';
};

const togglePopover = () => {
  isShowAdvancedPopover.value ? hidePopover() : showPopover();
};

// tooltip
const tipVisible = ref(false);
// tooltip 显示的搜索条件组件
const tipVirtualRef = ref<HTMLElement>();
// tooltip 显示的信息
const tipMsgRef = ref('');

let timeHandle: ReturnType<typeof setTimeout> | null = null;
const clearShowTip = () => {
  if (timeHandle) {
    clearTimeout(timeHandle);
    timeHandle = null;
  }
  tipVisible.value = false;
};

const mouseOverHandle = (component: any, parentSelector: string, e: any) => {
  clearShowTip();
  timeHandle = setTimeout(() => {
    const target = e.target;
    const fieldTarget = target?.closest(`${parentSelector} > *`);
    tipVirtualRef.value = fieldTarget;
    tipMsgRef.value = component.props.label;
    tipVisible.value = true;
  }, 1000);
};

const notCloseContainerClass = ['.el-popper'];
const onClickOutside = (e: Event) => {
  const target = e.target as HTMLElement;
  for (const notCloseClass of notCloseContainerClass) {
    if (target?.closest?.(notCloseClass)) {
      return;
    }
  }

  hidePopover();
};

// 搜索表单名
const searchName = useShareData('search', 'name');

// 加载布局
const layoutDatas = getLayout<{ id: string; show: boolean }[]>(
  'search',
  ['fields', searchName],
  [],
  (v) => !!v.push
);

const { defaultSlot, condsKey, compact, marginBottom } = useInitCondition({
  layoutData: layoutDatas
});

const advancedFields = ref<any[]>([]);
const commonFields = ref<any[]>([]);
const useProps = (value: any) => {
  return value !== false && value !== undefined;
};
type AdvancedRecord = { id: string; show: boolean; advanced: boolean };
const filterOutFieldAdvancedStatus = () => {
  const advancedRecordList = getLayout<AdvancedRecord[]>(
    'search',
    ['fields', searchName],
    []
  );
  const slots = defaultSlot.value as SeachFieldItem[];
  const fieldRecordList: Omit<AdvancedRecord, 'show'>[] = [];
  advancedRecordList.forEach((recordItem) => {
    const result = slots.find((component) => component.name == recordItem.id);
    if (result) {
      fieldRecordList.push({
        id: result.name,
        advanced: !recordItem.show
      });
    }
  });

  slots
    .filter((component) => {
      return !advancedRecordList.find(
        (recordItem) => recordItem.id == component.name
      );
    })
    .forEach((component) => {
      const props = component.component.props;
      const advanced =
        useProps(props?.defaultHide) || useProps(props?.['default-hide']);
      fieldRecordList.push({
        id: component.name,
        advanced
      });
    });
  return fieldRecordList;
};

const filterOutFieldByAdvancedStatus = (
  status: boolean,
  advancedRecordList: Omit<AdvancedRecord, 'show'>[]
) => {
  const list = advancedRecordList.filter(
    (recordItem) => recordItem.advanced == status
  );
  const slots = defaultSlot.value as SeachFieldItem[];
  const result = list.map((recordItem) => {
    const item = slots.find((component) => component.name == recordItem.id);
    return item;
  });
  return result;
};

const initAdvancedField = () => {
  const advancedStatus = filterOutFieldAdvancedStatus();
  advancedFields.value = filterOutFieldByAdvancedStatus(true, advancedStatus);
  commonFields.value = filterOutFieldByAdvancedStatus(false, advancedStatus);
};
initAdvancedField();
const resetAdvancedField = () => {
  saveLayout('search', ['fields', searchName], []);
  initAdvancedField();
  advancedSearchFilter.value = '';
};

watch(advancedSearchFilter, (input) => {
  advancedFields.value.forEach((item) => {
    if (!input) {
      item.hideByFilter = false;
    } else {
      const label = item.component.props.label;
      const matchResult = !!PinyinMatch.match(label, input);
      item.hideByFilter = !matchResult;
    }
  });
});

// 拖动移位置
function onOrderChange() {
  const commonList = commonFields.value.map((componentInstance) => {
    return { id: componentInstance.name, show: true };
  });
  const advancedList = advancedFields.value.map(
    (componentInstance: SeachFieldItem) => {
      return { id: componentInstance.name, show: false };
    }
  );
  saveLayout(
    'search',
    ['fields', searchName],
    [...commonList, ...advancedList]
  );
}

const isUsedAdvancedField = ref(false);
const renderActivedAdvancedButton = (ps: Record<string, any>) => {
  for (const advancedField of advancedFields.value) {
    const name = advancedField.name;
    if (ps[name] != undefined && ps[name] != '') {
      isUsedAdvancedField.value = true;
      return;
    }
  }
  isUsedAdvancedField.value = false;
};

const {
  createShortcut,
  delShortcut,
  activeName,
  queryShortcut,
  shortcutDatas,
  shortcutOrderChangeHandle,
  activeShareType,
  sharedShortcutDatas,
  editSharedShortcutsRight
} = useInitShortcut({
  paramsChangeCallback: renderActivedAdvancedButton
});
</script>

<style lang="scss" scoped>
@import './search_condition.scss';
@include search-condition;

.advanced-search-container {
  display: inline-grid;
  grid-template-columns: repeat(2, 1fr);
  .reset-advanced-field {
    margin-inline-start: 2px;
    padding-inline: 5px;
  }
}
.advanced_button.used {
  border: 1px solid red;
  transform: scale(1.1);
}
.advanced-search-list {
  position: relative;
  min-height: 100px;
  max-height: 480px;
  overflow-y: auto;
  :deep(.hide) {
    display: none;
  }

  .filter-container {
    display: flex;
    margin-bottom: 10px;
    gap: 10px;
    position: sticky;
    top: 0;
    background: #fef8f3;
    z-index: 3;
    .el-input__wrapper {
      border: var(--el-input-border);
    }
  }
  .drag_container {
    display: grid;
    grid-template-columns: repeat(auto-fill, minmax(172px, 1fr));
    grid-auto-flow: dense;
    gap: 8px;
  }
  .filter-text {
    box-shadow: 0 1px 5px var(--sf-border-color);
    :deep(.el-input__wrapper:not(.is-focus)) {
      box-shadow: 0 0 0 1px var(--sf-border-color) inset;
    }
  }
}
:deep(.advanced-search-popover) {
  background: #fef8f3;
}
</style>

<style lang="scss">
body:has(.advanced-search-list) {
  [overlay-class='easy-popover-overlay'] {
    .easy-popover {
      visibility: visible;
      pointer-events: auto;
    }
  }
  .sp-cont {
    > div:not(.goods-cont) {
      overflow: initial !important;
    }
  }
}
</style>
