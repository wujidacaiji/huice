<!--保存快捷搜索的dialog-->
<template>
  <el-form
    ref="formRef"
    class="form"
    :inline="true"
    :model="formData"
    :rules="mapRules"
    @keydown.enter.prevent="submit"
  >
    <el-form-item prop="name" :label="$t('快捷筛选名称')">
      <el-input
        v-model="formData.name"
        maxlength="20"
        :placeholder="$t('请输入')"
        show-word-limit
      />
    </el-form-item>
    <div class="type-checkbox">
      <el-checkbox
        v-if="editSharedShortcutsRight"
        v-model="formData.type"
        label="保存为共享筛选项，并同步子账号"
        size="large"
        :true-value="'1'"
        :false-value="'0'"
      />
    </div>
  </el-form>
</template>

<script setup lang="ts">
import { ref, reactive } from 'vue';
import {
  ElForm,
  ElFormItem,
  ElInput,
  FormRules,
  FormInstance
} from 'element-plus';
import { PopupCtx, usePopup } from '../../core/EasyPopup';
import { IgnoreError } from '../../core/Errors';
import { $t } from '../../core/i18n';
import { canEditSharedShortcuts } from '../../core/shortcuts';

type FormData = {
  name: string;
  type: '0' | '1';
};

const props = defineProps<{
  existItems: string[]; // 已存在的搜索
  sharedExistItems: string[]; // 已存在的共享搜索项
  popupCtx?: PopupCtx<FormData>; // popup支持
}>();
const popup = usePopup(props);

const checkHasSameName = (name: string) => {
  if (formData.type == '0' && props.existItems.includes(name)) {
    return '名称已存在，不可重复，请重命名后再保存';
  }
  if (formData.type == '1' && props.sharedExistItems.includes(name)) {
    return '共享名称已存在，不可重复，请重命名后再保存';
  }
  return '';
};

const validatePass = (rule: any, value: any, callback: any) => {
  if (props.existItems.length >= 100) {
    callback(
      new Error(
        $t(
          '快捷筛选已达到上限，如需添加，请先删除部分不使用的快捷筛选标签后再来保存！'
        )
      )
    );
  } else {
    const checkResult = checkHasSameName(value);
    if (checkResult) {
      callback(new Error($t(checkResult)));
    } else {
      callback();
    }
  }
};

const mapRules = reactive<FormRules>({
  name: [
    {
      required: true,
      message: $t('需要输入名称后才能执行保存'),
      trigger: 'blur'
    },
    { validator: validatePass, trigger: 'blur' }
  ]
});

const formData = reactive<FormData>({
  name: '',
  type: '0'
});

const formRef = ref<FormInstance>();

const submit = async () => {
  try {
    if (await formRef.value?.validate()) {
      popup.done({ name: formData.name, type: formData.type });
    }
  } catch (e) {
    throw new IgnoreError('ValidateFail', e);
  }
  return false;
};

const editSharedShortcutsRight = ref(false);
canEditSharedShortcuts().then((result) => {
  editSharedShortcutsRight.value = result;
});

popup.resultDef(submit);
</script>

<style lang="scss" scoped>
.form {
  .el-form-item {
    box-sizing: border-box;
    position: relative;
    top: 20%;
    margin: 0;
    width: 100%;
    padding-right: 10px;
  }
  .type-checkbox {
    margin-top: 30px;
  }

  :deep(.el-input__wrapper),
  :deep(.el-input__wrapper:hover) {
    box-shadow: 0 0 0 1px var(--el-input-border-color, var(--el-border-color))
      inset !important;
  }
  :deep(label) {
    min-width: 106px;
  }
}
</style>
