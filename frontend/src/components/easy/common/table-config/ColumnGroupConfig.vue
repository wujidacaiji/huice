<template>
  <div class="column-group-config-container">
    <p class="title">隐藏列</p>
    <el-collapse v-model="activeNames" class="item-container">
      <div
        class="item"
        v-for="item of columnGroupConfig"
        :key="item.groupKey"
        v-show="!deleteAllGroup[item.groupKey]"
      >
        <el-checkbox
          v-model="groupSelectAll[item.groupKey]"
          @change="(v: boolean | string | number) => groupChangeHandle(item.groupKey, !!v)"
          class="group-select-all"
          :indeterminate="groupIndeterminate[item.groupKey]"
        >
        </el-checkbox>
        <div class="sep"></div>
        <el-collapse-item :title="item.groupName" :name="item.groupKey">
          <template v-for="field of item.fieldKeys" :key="field">
            <el-checkbox
              v-show="isHidden(field) && isFiteredOut(field)"
              v-model="visibles[field]"
              @change="setColumnVisible(field)"
            >
              {{ getColumnTitle(field) }}
            </el-checkbox>
          </template>
        </el-collapse-item>
      </div>
    </el-collapse>
  </div>
</template>

<script lang="ts" setup>
import { ref, watch, reactive } from 'vue';
import { ElCollapse, ElCheckbox } from 'element-plus';
import { ColumnGroupItem } from './type';
import { pinyinMatch } from '../../core/CommonInternal';

const props = defineProps<{
  columnGroupConfig: ColumnGroupItem[];
  columns: {
    name: string;
    title: string;
  }[];
  visibles: Record<string, boolean | 'deleted'>;
  setColumnVisible: (name: string) => void;
  filterWord: string;
  showHiddenColumn?: boolean;
}>();

const groupSelectAll = reactive<Record<string, boolean>>({});
const groupIndeterminate = reactive<Record<string, boolean>>({});

const columnMap: Record<string, string> = {};
const setColumnMap = () => {
  Object.keys(columnMap).forEach((key) => {
    Reflect.deleteProperty(columnMap, key);
  });
  for (const item of props.columns) {
    columnMap[item.name] = item.title;
  }
};
setColumnMap();
const getColumnTitle = (field: string) => {
  return columnMap[field] || '';
};
watch(
  () => props.columns,
  () => {
    setColumnMap();
  }
);

const groupChangeHandle = (key: string, value: boolean) => {
  const result = props.columnGroupConfig.find((_) => _.groupKey == key);
  if (!result) {
    return;
  }
  result.fieldKeys.forEach((field) => {
    if (props.visibles[field] == 'deleted') {
      return;
    }
    props.visibles[field] = value;
    props.setColumnVisible(field);
  });
};

const isHidden = (field: string) => {
  if (props.showHiddenColumn) {
    return true;
  }
  return props.visibles[field] === false;
};

const isFiteredOut = (field: string) => {
  if (!props.filterWord) {
    return true;
  }
  const name = columnMap[field];
  if (!name) {
    return false;
  }
  return pinyinMatch(name, props.filterWord);
};

const deleteAllGroup = reactive<Record<string, boolean>>({});

const setGroupSelect = () => {
  props.columnGroupConfig.forEach((item) => {
    const keys = item.fieldKeys;
    let selectedLength = 0;
    let deletedLength = 0;
    const visibles = props.visibles;
    keys.forEach((key) => {
      if (visibles[key] === 'deleted') {
        deletedLength += 1;
      } else if (visibles[key] === true) {
        selectedLength += 1;
      }
    });

    deleteAllGroup[item.groupKey] = deletedLength == keys.length;
    if (selectedLength + deletedLength == keys.length) {
      groupSelectAll[item.groupKey] = true;
      groupIndeterminate[item.groupKey] = false;
      return;
    }
    groupSelectAll[item.groupKey] = false;
    if (selectedLength == 0) {
      groupIndeterminate[item.groupKey] = false;
    } else {
      groupIndeterminate[item.groupKey] = true;
    }
  });
};

setGroupSelect();

watch(
  () => props.visibles,
  () => {
    setGroupSelect();
  },
  {
    deep: true
  }
);

const activeNames = ref<string[]>([]);
</script>

<style lang="scss" scoped>
.column-group-config-container {
  height: 100%;
  overflow: auto;
  .item-container {
    .item {
      margin-inline: 20px;
      display: flex;
      .sep {
        width: 4px;
        height: 16px;
        background: var(--easy-primary-color);
        border-radius: 1px;
        margin: 7px 8px 0px 8px;
      }
      :deep(.el-collapse-item) {
        flex: 1;
      }
      :deep(.el-collapse-item__header) {
        height: 30px;
      }
      :deep(.el-collapse-item__content) {
        padding-bottom: 0;
        > label {
          display: block;
        }
      }
      :deep(.el-checkbox__label) {
        max-width: 80cqi;
        overflow: hidden;
        text-overflow: ellipsis;
      }
    }
  }
  .title {
    padding: 16px;
    font-size: 12px;
    font-weight: 500;
    color: #8f959e;
    position: sticky;
    left: 0;
    top: 0;
    background-color: #fff;
    z-index: 2;
    margin: 0;
  }
  :is(.el-checkbox, #increase-weight) {
    display: flex;
    align-items: center;
    :deep(.el-checkbox__label) {
      height: 20px;
      line-height: 20px;
    }
  }
}
</style>
