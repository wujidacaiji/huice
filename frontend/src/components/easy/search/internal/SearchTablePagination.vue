<template>
  <div class="search-table-pagination">
    <div class="total">
      {{
        $t<[[number | string]]>('共{0}条', [unknownTotalCount ? ' - ' : total])
      }}
    </div>
    <el-select
      ref="customPageSelectRef"
      v-model="selectedPageSize"
      class="custom-page-size"
      default-first-option
      allow-create
      popper-class="custom-page-size-select"
      @change="sizeChangeHandle"
    >
      <el-option
        v-for="size of pageSizes"
        :key="size"
        :value="size"
        :label="$t < [[number]] > ('{0}条/页', [size])"
      />
      <el-option
        :disabled="true"
        :value="pageSize"
        :label="$t < [[number]] > ('{0}条/页', [pageSize])"
      >
        <el-input-number
          v-model="customInputSize"
          :min="1"
          :max="Math.max(...pageSizes) || 3000"
          class="custom-page-size-input"
          :placeholder="$t('分页大小')"
          step-strictly
          :controls="false"
          @keydown.enter="customSizeChangeHandle"
        />
        <el-button
          class="custom-page-size-button"
          type="primary"
          @click="customSizeChangeHandle"
        >
          {{ $t('确定') }}
        </el-button>
      </el-option>
    </el-select>
    <div class="current-page">
      <el-button
        v-if="total > 0 && !unknownTotalCount"
        :disabled="currentPage <= 1"
        class="page-btn-left"
        @click="pageChangeHandle(-1)"
      >
        <el-icon><ArrowLeft /></el-icon>
      </el-button>
      <span v-if="unknownTotalCount">1 / -</span>
      <span class="current-page-item" v-if="total > 0 && !unknownTotalCount">
        <el-input-number
          class="page-input"
          v-model="currentPageNum"
          :min="1"
          :max="getTotalPage()"
          :step-strictly="true"
          :step="1"
          :controls="false"
          :value-on-clear="currentPage"
          @change="handleChange"
          @keyup.enter="enterHandle"
        />
        <span>/ {{ getTotalPage() }}</span>
      </span>
      <el-button
        v-if="total > 0 && !unknownTotalCount"
        :disabled="currentPage >= getTotalPage() || unknownTotalCount"
        class="page-btn-right"
        @click="pageChangeHandle(1)"
      >
        <el-icon><ArrowRight /></el-icon>
      </el-button>
      <el-tooltip
        v-if="unknownTotalCount"
        class="box-item"
        effect="dark"
        content="刷新查看条数、分页"
        placement="top-end"
      >
        <Icons.easyRefresh
          v-if="!isFetchingCount"
          class="refresh"
          @click="fetchTotalCount"
        />
        <Icons.easyPrintLoading v-else class="loading-count" />
      </el-tooltip>
    </div>
  </div>
</template>

<script lang="ts" setup>
import { ref, watch } from 'vue';
import {
  ElSelect,
  ElOption,
  ElInputNumber,
  ElButton,
  ElIcon
} from 'element-plus';
import { ArrowLeft, ArrowRight } from '@element-plus/icons-vue';
import { $t } from '../../core/i18n';
import { Icons } from '../../common/Icons';

const props = defineProps<{
  pageSizes: number[];
  total: number;
  pageSize: number;
  currentPage: number;
  unknownTotalCount?: boolean;
  fetchTotalCount: () => void;
  isFetchingCount: boolean;
  calcTotalCount?: 'auto' | 'man' | 'async';
}>();

const currentPageNum = ref(props.currentPage);
watch(
  () => props.currentPage,
  (newValue) => {
    currentPageNum.value = newValue;
  }
);

const emit = defineEmits([
  'size-change',
  'current-change',
  'update:page-size',
  'update:current-page'
]);

const customInputSize = ref<number>();
const selectedPageSize = ref<number>(props.pageSize);
const customPageSelectRef = ref();

const setCustomPageSizeValue = () => {
  const { pageSizes, pageSize } = props;
  if (!pageSizes.includes(pageSize)) {
    customInputSize.value = pageSize;
  }
};

setCustomPageSizeValue();

watch(
  () => props.pageSize,
  () => {
    selectedPageSize.value = props.pageSize;
    setCustomPageSizeValue();
  }
);

const sizeChangeHandle = (v: string | number) => {
  emit('update:page-size', v);
  emit('update:current-page', 1);
  emit('size-change');
};

const getTotalPage = () => {
  return Math.ceil(props.total / props.pageSize);
};

const customSizeChangeHandle = () => {
  const value = customInputSize.value;
  if (value) {
    customPageSelectRef.value?.blur();
    sizeChangeHandle(value);
  }
};

const handleChange = (newPage: number | undefined) => {
  if (newPage == undefined) {
    return false;
  }
  if (newPage < 1 || newPage > getTotalPage()) {
    return false;
  }
  emit('update:current-page', newPage);
  emit('current-change');
};

const enterHandle = () => {
  if (currentPageNum.value == props.currentPage) {
    return false;
  }
  handleChange(currentPageNum.value);
};

const pageChangeHandle = (step: -1 | 1) => {
  const newPage = props.currentPage + step;
  if (newPage < 1 || newPage > getTotalPage()) {
    return false;
  }
  emit('update:current-page', newPage);
  emit('current-change');
};
</script>

<style lang="scss" scoped>
@keyframes rotate {
  to {
    transform: rotate(360deg);
  }
}
.search-table-pagination,
.current-page,
.custom-page-size {
  box-sizing: border-box;
  height: 32px;
}

.search-table-pagination {
  display: flex;
  align-items: center;

  .current-page {
    display: flex;
    align-items: center;
    .page-btn-left {
      margin-right: 4px;
    }
    .page-btn-right {
      margin-left: 4px;
    }

    .current-page-item {
      display: inline-flex;
      align-items: center;
      > span {
        font-weight: 400;
        scale: 1.1;
      }
    }

    .page-btn-right,
    .page-btn-left,
    .page-input {
      border-radius: 4px;
      border: 1px solid #dcdfe6;
      height: 32px;
      box-sizing: border-box;
    }
    .page-input {
      width: 50px;
      margin-right: 4px;
      :deep(.el-input__wrapper) {
        padding: 0 !important;
        > input {
          padding-inline: 8px;
        }
      }

      @supports (field-sizing: content) {
        width: fit-content;
        min-width: 50px;
        :deep(.el-input__wrapper) {
          > input {
            field-sizing: content;
          }
        }
      }
    }
  }
  :deep(.el-input__wrapper) {
    box-shadow: none;
    background: none;
    &:hover {
      box-shadow: none;
    }
  }
  :deep(.el-select) {
    &:hover:not(.el-select--disabled) {
      .el-input__wrapper {
        box-shadow: none;
      }
    }
  }
}
.custom-page-size {
  width: 128px;
  border-radius: 4px;
  border: 1px solid #dcdfe6;
  margin-inline: 8px;
}
.custom-page-size:hover {
  border: 1px solid #297ce6;
}
.custom-page-size-input,
.custom-page-size-button {
  height: 30px;
}
.custom-page-size-button {
  font-size: 12px;
  padding: 0 5px;
}
.custom-page-size-input {
  width: 63px;
  margin-right: 5px;
  &.el-input-number {
    :deep(.el-input .el-input__wrapper) {
      padding-left: 5px;
      padding-right: 0;
    }
    :deep(input) {
      text-align: left;
      &::placeholder {
        font-size: 12px;
        font-weight: normal;
      }
    }
  }
}
.custom-page-size-select {
  .el-select-dropdown__item {
    padding: 0 20px !important;
  }
  ul {
    li:last-child {
      display: flex;
      justify-content: center;
    }
  }
}
.refresh {
  font-size: 16px;
  color: var(--easy-primary-color, #327de8);
  cursor: pointer;
}
.loading-count {
  transform: rotate(0deg);
  cursor: not-allowed;
  animation: rotate 2s linear 0s infinite;
}
</style>
