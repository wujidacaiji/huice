<template>
  <el-tabs v-if="visible" v-model="activeItem" @tab-change="tabChangeHandle">
    <el-tab-pane
      v-for="[id, lbl] in newOptions"
      :key="id"
      :label="lbl"
      :name="id"
    ></el-tab-pane>
  </el-tabs>
</template>

<script setup lang="ts">
import { ref, watch, nextTick } from 'vue';
import { ElTabs, ElTabPane } from 'element-plus';
import { useShareData } from '../../core/SharedData';
import { noop } from 'lodash-es';

const props = defineProps<{
  name: string;
  label: string;
  options: [number | undefined, string][];

  modelValue?: number;

  noUi?: boolean; // 这个属性没用, 用来SearchCondition中通过该属性判断是否有UI
}>();

const emit = defineEmits(['update:modelValue']);

const namePrefix = 'id-';
// number转成字符串
function idToStr(id?: number) {
  if (id === undefined) return namePrefix;
  return namePrefix + id;
}

// 将字符串转回id
function strToId(s: string) {
  if (s == namePrefix) return undefined;
  return Number(s.substring(3));
}

// el-tabs 不支持undefined, 将其转成Number.NEGATIVE_INFINITY
let newOptions = props.options.map((e) => [idToStr(e[0]), e[1]]);

const firstValue = newOptions[0][0];
const activeItem = ref<string>(
  props.modelValue ? idToStr(props.modelValue) : firstValue
);

const layout = useShareData('search', 'layout');
// 是否隐藏
const visible = ref<boolean>();
// 注册字段名
layout.fieldInterfaceMap.$(props.name)({
  label: props.label,
  hideNotify: (hidden: boolean) => {
    if (hidden) {
      activeItem.value = namePrefix;
      visible.value = false;
    } else {
      activeItem.value = firstValue;
      visible.value = true;
    }
  },
  name: props.name,
  set: () => noop,
  reset: () => noop
});

const submitFunction = useShareData('search', 'submit');

const param = useShareData('search', 'params').$(props.name);
watch(
  activeItem,
  (newValue) => {
    const val = strToId(newValue);
    param(val);
    emit('update:modelValue', val);
  },
  { immediate: true }
);

// 自动查询处理
const tabChangeHandle = () => {
  nextTick(() => {
    submitFunction(false);
  });
};
</script>

<style lang="scss" scoped></style>
