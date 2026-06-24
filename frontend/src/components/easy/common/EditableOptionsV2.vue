<!--用于下拉列表, 支持editor-->
<template>
  <div v-if="editor && isCreateOption" class="fi-dd-editor-add">
    <slot name="create">
      <ElButton
        v-if="!isPopperMode"
        :icon="editorIcon"
        type="primary"
        link
        @click="createItem"
      >
        {{ editor.createText || '添加' }}
      </ElButton>
      <ElButton
        v-else
        :icon="editorIcon"
        type="primary"
        link
        @click="showEditDialog"
      >
        {{ editor.editText || '设置选项' }}
      </ElButton>
    </slot>
  </div>
  <slot />

  <div
    :class="{ 'fi-dd-option': !!editor, 'option-item': true }"
    @mouseover="mouseoverHandle($event, label)"
    @mouseout="mouseoutHandle($event, label)"
  >
    <span>{{ label }}</span>
    <div
      v-if="
        editor &&
        (editor.edit || editor.delete) &&
        !isEmptyOption &&
        !isPopperMode
      "
      class="icons"
    >
      <el-icon
        v-if="editor.edit"
        title="修改"
        @click.stop="editItem({ label, id: value })"
      >
        <Edit />
      </el-icon>
      <el-icon
        v-if="editor.delete"
        title="删除"
        @click.stop="deleteItem({ label, id: value })"
      >
        <Delete />
      </el-icon>
    </div>
  </div>
</template>

<script lang="ts" setup>
import { ElIcon, ElButton } from 'element-plus';
import { IdLabel, IdLabelList } from '../core/types';
import { DropdownEditor } from './DropdownEditor';
import { Edit, Delete } from '@element-plus/icons-vue';
import { UiTheme } from '../core/uiTheme';
import useOptionsEditorDialog from './OptionsEditorDialog/useOptionsEditorDialog';

const props = defineProps<{
  editor?: DropdownEditor; // 下拉列表编辑器
  beforeEdit?: () => void; // 关闭dropdown回调
  reload?: () => void; // 重新加载列表\
  editorIcon?: any; // 添加按钮icon设置
  label: string;
  value: string | number;
  isCreateOption?: boolean;
  isEmptyOption?: boolean;
  editorMode?: UiTheme['selectOptionEditorMode'];
  optionsData: IdLabelList;
}>();

const emit = defineEmits(['mouseover', 'mouseout']);

async function createItem() {
  props.beforeEdit?.();
  await props.editor?.create?.();
  props.reload?.();
}

async function editItem(item: IdLabel) {
  props.beforeEdit?.();
  await props.editor?.edit?.(item);
  props.reload?.();
}

async function deleteItem(item: IdLabel) {
  props.beforeEdit?.();
  await props.editor?.delete?.(item);
  props.reload?.();
}

const mouseoverHandle = (e: MouseEvent, value: string) => {
  if (props.isCreateOption || props.isEmptyOption) {
    return;
  }
  const target = e.target as HTMLElement;
  emit('mouseover', target, value);
};
const mouseoutHandle = (e: MouseEvent, value: string) => {
  if (props.isCreateOption || props.isEmptyOption) {
    return;
  }
  const target = e.target as HTMLElement;
  emit('mouseout', target, value);
};

const { isPopperMode, showEditDialog } = useOptionsEditorDialog(props, {
  createItem,
  editItem,
  deleteItem,
  notShowEditor: !props.isCreateOption
});
</script>

<style lang="scss" scoped>
// editor
.fi-dd-editor-add {
  margin: 0 16px;
  padding: 0 16px 0 4px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  height: 40px;
  line-height: 40px;
  position: relative;
  top: -4px;
  :deep(.el-button) {
    width: 100%;
  }
}

.fi-dd-option {
  &.is-disabled:last-child {
    cursor: default;
  }
}

.option-item {
  display: flex;
  > span {
    flex: 1;
    overflow: hidden;
    text-overflow: ellipsis;
  }
}

.icons {
  visibility: hidden;
  display: inline-flex;
  align-items: center;
  margin-right: 8px;
  // column-gap: 4px;
  // position: absolute;
  // right: 8px;
  // top: 50%;
  // transform: translateY(-50%);

  :deep(.el-icon:hover) {
    background-color: rgb(226, 245, 226);
  }
}

.fi-dd-option:hover > .icons {
  visibility: visible;
}

.el-select-dropdown.is-multiple .fi-dd-option.selected:hover > .icons {
  visibility: hidden;
}
</style>
