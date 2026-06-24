<template>
  <span v-if="visible" class="sf-autocomplete-cont sf" :double="doubleWidth">
    <ElAutocomplete
      v-model="input"
      class="sf-autocomplete"
      :placeholder="t(label)"
      :clearable="clearable"
      :fetch-suggestions="querySearch"
      @keyup.enter="submit"
    >
      <template v-if="help || $slots.suffix" #suffix>
        <HelpIcon v-if="help" :help="help" />
        <slot name="suffix" />
      </template>
    </ElAutocomplete>
  </span>
</template>

<script lang="ts">
/**
 * ### 自动补全文本查询组件
 */
import { defineComponent, PropType } from 'vue';
import {
  ElAutocomplete,
  AutocompleteFetchSuggestionsCallback
} from 'element-plus';
import { trim } from 'lodash-es';
import { showError } from '../../../core/Common';
import { pinyinMatch } from '../../../core/CommonInternal';
import { buildSearchFieldProps, setupSearchField } from '../SearchField';
import { loadHistory, saveHistory } from '../SearchField';
import { useShareData } from '../../../core/SharedData';
import { $t } from '../../../core/i18n';

const ValueCtor = String;

const props = buildSearchFieldProps(ValueCtor, {
  /**
   * ### 输入框查询历史信息保存最多条数
   */
  history: {
    type: Number,
    required: false
  },
  /**
   * ### 取下拉列表的回调函数
   */
  callback: {
    type: Function as PropType<(query: string) => Promise<string[]>>,
    required: true
  },
  /**
   * ### 是否缓存callback结果
   * 1. 开启, callback本身返回全部结果, 组件自身会关键词过滤
   * 2. 不开启, 调用callback会传入查询参数(组件自身不过滤), 每次都会调用callback
   */
  cached: {
    type: Boolean,
    default: true
  },
  /**
   * ### 文本框是否可清除
   */
  clearable: { type: Boolean, default: true },
  /**
   * ### 组件是否占两列宽度
   */
  double: { type: Boolean },
  /**
   * ### 帮助信息
   */
  help: { type: String }
} as const);

export default defineComponent({
  extends: ElAutocomplete as any,
  props,
  setup(props, ctx) {
    const panelName = useShareData('search', 'name');
    return setupSearchField(
      ValueCtor,
      props,
      ctx,
      () => {
        const doubleWidth = props.double ? '' : undefined;
        const useLoacalHistory = props.history && props.history > 0;

        const name = props.name;
        let cachedResult: string[] | undefined;

        // 作拼音过滤
        const filter = (
          query: string,
          cb: AutocompleteFetchSuggestionsCallback
        ) => {
          if (useLoacalHistory) {
            cachedResult = loadHistory(panelName, name) || [];
          }
          if (!cachedResult) {
            cb([]);
            return;
          }

          const list = cachedResult
            .filter((s) => pinyinMatch(s, query))
            .map((s) => ({ value: s }));

          cb(list);
        };

        // 执行查询
        const querySearch = (
          query: string,
          cb: AutocompleteFetchSuggestionsCallback
        ) => {
          if (useLoacalHistory) {
            filter(query, cb);
            return;
          }
          // 如果开启缓存
          if (props.cached) {
            if (!cachedResult) {
              props
                .callback('')
                .then((list) => {
                  cachedResult = list;
                  filter(query, cb);
                })
                .catch((e) => showError(e));
            } else {
              filter(query, cb);
            }
          } else {
            props
              .callback(query)
              .then((list) => cb(list.map((s) => ({ value: s }))))
              .catch((e) => showError(e));
          }
        };

        return { doubleWidth, querySearch, t: $t };
      },
      {
        translate(v: string | undefined) {
          return v && trim(v);
        },
        persistHook(v: string | undefined) {
          if (props.history && props.history > 0) {
            const textValue = trim(v || '');
            const name = props.name;
            const historyList = loadHistory(panelName, name) || [];
            if (textValue && !historyList.includes(textValue)) {
              historyList.unshift(textValue);
              if (historyList.length > props.history) {
                historyList.pop();
              }
              saveHistory(panelName, name, historyList);
            }
          }
        }
      }
    );
  }
});
</script>

<style lang="scss" scoped>
.sf-autocomplete-cont {
  :deep(.sf-autocomplete) {
    width: 100%;
    height: var(--sf-line-height);

    --el-font-size-base: var(--sf-font-size);
    --el-input-icon-color: #8f959e;

    .el-input__wrapper {
      box-shadow: none;
      border-radius: var(--sf-border-radius);
      border: 1px solid var(--sf-border-color);
      height: calc(var(--sf-line-height) - 2px);
      padding: 0 2px;
    }

    .el-input__wrapper:hover,
    .el-input__wrapper:focus {
      border-color: var(--sf-border-hover-color);
    }

    .el-input__prefix {
      max-width: var(--sf-prefix-width);
      margin-right: var(--sf-prefix-right-space);
      overflow: hidden;
    }

    .el-input__inner {
      height: calc(var(--sf-line-height) - 2px);
      line-height: calc(var(--sf-line-height) - 2px);
      padding: 0 8px;
    }

    //fix erp2
    .el-input__suffix {
      align-items: center;
    }
  }

  &[double] {
    grid-column-start: span 2;
  }
}
</style>
