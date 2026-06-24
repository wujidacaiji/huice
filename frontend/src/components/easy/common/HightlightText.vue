<!-- 文本高亮(关键词)显示 -->
<!-- eslint-disable-next-line vue/no-v-html -->
<template><span class="hightlight" v-html="htmlText" /></template>

<script lang="ts" setup>
import { computed } from 'vue';
import { escapeHtml } from '@vue/shared';

const props = defineProps<{
  text?: string;
  keyword?: string | undefined;
}>();

function splitHightlightWordToken(strList: string[], keyWord: string) {
  const result: string[] = [];
  for (const item of strList) {
    let fromIndex = 0;
    const lItem = item.toLowerCase();
    const lKeyword = keyWord.toLowerCase();
    while (true) {
      if (lItem.startsWith('<b>')) {
        result.push(item);
        break;
      }
      const startIndex = lItem.indexOf(lKeyword, fromIndex);
      if (startIndex == -1) {
        result.push(item.substring(fromIndex));
        break;
      }
      const length = lKeyword.length;
      const endIndex = startIndex + length;
      const pre = item.substring(fromIndex, startIndex);
      if (pre) {
        result.push(pre);
      }
      const matched = item.substring(startIndex, endIndex);
      result.push(`<b>${escapeHtml(matched)}</b>`);
      fromIndex = endIndex;
    }
  }
  return result.filter((item) => !!item);
}

function splitHightlightWordListToken(strList: string[], keywords: string[]) {
  keywords.sort((a, b) => b.length - a.length);
  let result = strList;
  for (const keyword of keywords) {
    result = splitHightlightWordToken(result, keyword);
  }
  return result;
}

function escapeHilightWords(strList: string[]) {
  const result = strList.map((item) => {
    if (item.startsWith('<b>')) {
      return item;
    }
    return escapeHtml(item);
  });
  return result;
}

// 将原始text 拆分，在keyword前后插入<b></b>
const htmlText = computed(() => {
  const rawText = props.text;

  if (!rawText) return '';

  const keyword = props.keyword;
  if (!keyword) return escapeHtml(rawText);

  const keyWordList = keyword?.split(/\s+/) || [];
  const hilightList = splitHightlightWordListToken(
    [rawText || ''],
    keyWordList
  );
  const escapeList = escapeHilightWords(hilightList);
  return escapeList.join('');

  // const lowerText = rawText.toLowerCase();
  // const lowerKeyword = keyword.toLowerCase();
  // if (!lowerText.includes(lowerKeyword)) return rawText;

  // const keywordLength = keyword.length;
  // let fromIndex = 0;
  // const result = [];
  // do {
  //   const toIndex = lowerText.indexOf(lowerKeyword, fromIndex);
  //   if (toIndex < 0) {
  //     const last = rawText.substring(fromIndex);
  //     if (last) {
  //       result.push(escapeHtml(last));
  //     }
  //     break;
  //   } else {
  //     const part = rawText.substring(fromIndex, toIndex);
  //     if (part) {
  //       result.push(escapeHtml(part));
  //     }

  //     result.push('<b>');
  //     result.push(
  //       escapeHtml(rawText.substring(toIndex, toIndex + keywordLength))
  //     );
  //     result.push('</b>');

  //     fromIndex = toIndex + keywordLength;
  //   }
  // } while (true);

  // return result.join('');
});
</script>

<style lang="scss" scoped>
.hightlight :deep(b) {
  color: var(--easy-fail-tip-font-color, red);
}
</style>
