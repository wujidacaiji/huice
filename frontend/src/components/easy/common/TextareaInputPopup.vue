<!--textarea input组件, 用于输入“客户备注”等-->
<template>
  <PopupContainer>
    <el-input
      v-model="value"
      type="textarea"
      :rows="rows"
      :maxlength="maxlength"
      :show-word-limit="showWordLimit"
      :placeholder="placeholder"
    />

    <template #footer>
      <el-button v-if="!noClearButton" type="primary" link @click="value = ''">
        清空
      </el-button>
      <span class="footer-space" />
      <el-button v-if="!noCancelButton" @click="popup.done()">取消</el-button>
      <el-button type="primary" @click="confirm">确定</el-button>
    </template>
  </PopupContainer>
</template>
<script lang="ts" setup>
import { ref } from 'vue';
import { ElMessage, ElInput, ElButton } from 'element-plus';
import { PopupCtx, usePopup } from '../core/EasyPopup';
import PopupContainer from './popup/PopupContainer.vue';
import { trim } from 'lodash-es';

const formatStrSymbol = (val: string) => {
  if (!val) {
    return '';
  }
  const splitText = val
    .split(/[,\r\n，\s]/)
    .map((e) => trim(e))
    .filter((e) => e);
  return splitText.join(',');
};

const props = defineProps<{
  initValue?: string; // 初始值
  placeholder?: string;
  rows?: number;
  maxlength?: number;
  showWordLimit?: boolean;
  validator?: (v: string | undefined) => string; // 验证是否有效

  noClearButton?: boolean;
  noCancelButton?: boolean;

  popupCtx?: PopupCtx<string>;
}>();

const value = ref(props.initValue);

const popup = usePopup(props);
function confirm() {
  if (props.validator) {
    // 输入值有效性校验
    const message = props.validator(value.value);
    if (message) {
      ElMessage({
        message,
        type: 'warning'
      });
      return;
    }
  }
  const formtVal = formatStrSymbol(value.value)
  popup.done(formtVal);
}
</script>
