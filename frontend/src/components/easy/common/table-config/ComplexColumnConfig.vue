<!--复杂列配置界面-->
<template>
  <draggable :list="columnVisiblesRef" item-key="name">
    <template #item="{ element }">
      <div class="col-item">
        <el-checkbox v-model="element.show">
          {{ columnLabelMap[element.id] }}
        </el-checkbox>
      </div>
    </template>
  </draggable>
</template>

<script lang="ts" setup>
import { ElCheckbox } from 'element-plus';
import Draggable from 'vuedraggable';

import { usePopup, PopupCtx } from '../../core/EasyPopup';
import { TipError } from '../../core/Errors';

const props = defineProps<{
  // id => visible
  columnVisibles: { id: string; show: boolean }[];

  // id => title
  columnLabelMap: Record<string, string>;

  popupCtx?: PopupCtx<{ id: string; show: boolean }[]>;
}>();

const columnVisiblesRef = ref(props.columnVisibles);

// 保存
const popup = usePopup(props);
popup.resultDef(() => {
  if (!columnVisiblesRef.value.some(({ show }) => show)) {
    throw new TipError('至少要选择一项');
  }

  // 关闭弹窗
  popup.done(columnVisiblesRef.value);
});
</script>
