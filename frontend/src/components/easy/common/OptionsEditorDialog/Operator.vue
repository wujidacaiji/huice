<template>
  <div class="op-container">
    <ElButton link type="primary" @click="editHandle" v-if="!!params.editItem">
      {{ editStatusRef ? '完成' : '修改' }}
    </ElButton>
    <div class="sep"> | </div>
    <ElButton
      @click="deleteItemHandle"
      link
      type="primary"
      v-if="!!params.deleteItem"
    >
      删除
    </ElButton>
  </div>
</template>

<script lang="ts" setup>
import { computed } from 'vue';
import { ElButton } from 'element-plus';
import type { OpFunction } from './type';
import { IdLabelList } from '../../core/types';

const props = defineProps<{
  params: {
    data: IdLabelList[0];
    deleteItem: OpFunction;
    editItem: OpFunction;
    getEditStatus: () => Record<string, any>;
  };
}>();

const editStatusReactive = props.params.getEditStatus();

const editStatusRef = computed(() => {
  const key = String(props.params.data.id);
  return !!editStatusReactive[key];
});

const deleteItemHandle = () => {
  return props.params.deleteItem?.(props.params.data);
};

const editHandle = () => {
  const key = String(props.params.data.id);
  if (!editStatusReactive[key]) {
    editStatusReactive[key] = true;
    return;
  }
  editStatusReactive[key] = false;
  // props.params.editItem?.(props.params.data);
};
</script>

<style lang="scss" scoped>
.op-container {
  display: flex;
  align-items: center;
  .sep {
    pointer-events: none;
    padding-inline: 0;
    color: #e9e9ea;
  }
}
</style>
