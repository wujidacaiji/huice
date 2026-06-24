<template>
  <draggable
    :list="shortcutList"
    item-key="name"
    class="shortcuts-container"
    :disabled="!canEdit"
    @change="shortcutOrderChangeHandle(isShareType)"
    @start="shortcutOrderStartHandle(isShareType)"
  >
    <template #item="{ element: item }">
      <li
        :key="item.name"
        :class="{
          active: activeName == item.name && isShareType == activeShareType,
          'search-list': true,
          share: isShareType
        }"
        @click.self="queryShortcut(item.name, isShareType)"
      >
        {{ item.name }}
        <el-tooltip
          :disabled="!match(item.name)?.leftMillSeconds"
          effect="light"
          :content="`下次更新剩余时间：${Math.ceil(
            Number(match(item.name)?.leftMillSeconds) / 1000 / 60
          )}分钟`"
          :show-after="100"
          placement="top"
          :persistent="false"
        >
          <span v-if="match(item.name)" class="record-num">
            {{ match(item.name)?.recordNum ?? '' }}
          </span>
        </el-tooltip>

        <el-popconfirm
          v-if="canEdit"
          confirm-button-text="是"
          cancel-button-text="否"
          :title="isShareType ? '其他子账号会同步删除，是否删除？' : '是否删除?'"
          popper-class="easy-search del-popper"
          @confirm="delShortcut(item.name, isShareType)"
        >
          <template #reference>
            <el-icon class="deleteIcon" color="#898B8F">
              <CircleCloseFilled />
            </el-icon>
          </template>
        </el-popconfirm>
      </li>
    </template>
  </draggable>
</template>

<script lang="ts" setup>
import Draggable from 'vuedraggable';
import { CircleCloseFilled } from '@element-plus/icons-vue';
import { ShortcutItem } from './type';

const props = defineProps<{
  shortcutList: ShortcutItem[];
  activeName: string;
  shortcutOrderChangeHandle: (isShareType?: boolean) => void;
  shortcutOrderStartHandle: (isShareType?: boolean) => void;
  queryShortcut: (name: string, isShareType?: boolean) => void;
  delShortcut: (name: string, isShareType?: boolean) => void;
  isShareType?: boolean;
  activeShareType?: boolean;
  canEdit?: boolean;
  shortcutNums?: {
    name?: string;
    leftMillSeconds?: string;
    recordNum?: number;
  }[];
}>();
/**
 * 生成每个快捷筛选的统计数据map
 * @param name 快捷筛选的名称
 */
function match(name: string) {
  const _map = props.shortcutNums?.reduce((result, item) => {
    result[item.name!] = {
      leftMillSeconds: item.leftMillSeconds,
      recordNum: item.recordNum
    };
    return result;
  }, {});

  return _map[name];
}
</script>
<style lang="scss" scoped>
.record-num {
  display: inline-block;
  padding-inline: 4px;
  margin-left: 4px;
  border-radius: 8px;
  background-color: var(--easy-fail-tip-font-color);
  color: #fff;
  font-size: 12px;

  &:hover {
    background-color: var(--easy-fail-tip-font-color) !important;
  }
}
</style>
