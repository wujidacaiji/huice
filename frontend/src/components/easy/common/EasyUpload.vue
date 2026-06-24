<template>
  <el-upload
    ref="uploadRef"
    drag
    :accept="accept"
    :before-upload="beforeUpload"
    :http-request="httpRequest"
    :on-success="onSuccess"
    :on-error="onError"
    :multiple="uploadFolder"
    :auto-upload="autoUpload"
    :on-change="_changeHandle"
  >
    <slot name="default">
      <el-icon class="el-icon--upload"><upload-filled /></el-icon>
      <div class="el-upload__text">
        {{ selectText || $t('拖拽文件到此，或点击选择文件') }}
      </div>
    </slot>
    <template v-if="errorInfo || belowTip" #tip>
      <div class="el-upload__tip"> {{ errorInfo || belowTip }} </div>
    </template>
  </el-upload>
</template>

<script setup lang="ts">
/**
 * ### 上传组件
 */
import {
  ElUpload,
  ElIcon,
  UploadProgressEvent,
  UploadRequestHandler,
  UploadRequestOptions,
  UploadInstance
} from 'element-plus';
import type {
  UploadProps,
  UploadFile,
  UploadFiles,
  UploadRawFile
} from 'element-plus';
import { UploadFilled } from '@element-plus/icons-vue';
import { isNil, debounce } from 'lodash-es';
import { PopupCtx, usePopup } from '../core/EasyPopup';
import { $t } from '../core/i18n';
import { ref, onMounted } from 'vue';

const props = withDefaults(
  defineProps<{
    // 提供上传url的函数
    action: () => Promise<{
      endpoint: string;
      credentials: Record<string, string>;
    }>;

    selectText?: string;
    belowTip?: string;

    // 可选的文件格式
    accept?: string;

    // 限制文件大小
    fileSize?: number;

    // 加传成功回调
    onSuccess?: UploadProps['onSuccess'];

    // 上传失败回调
    onError?: UploadProps['onError'];

    popupCtx?: PopupCtx<null>;
    /**
     * ### 是否上传文件夹
     */
    uploadFolder?: boolean;
    /**
     * ### 是否自动上传
     */
    autoUpload?: boolean;
    /**
     * ### change事件
     */
    onChange?: (uploadFile: UploadFile, uploadFiles: UploadFiles) => void;
    /**
     * 上传前事件 返回false时停止该文件上传
     * 多个文件每个文件都会触发一次改事件
     */
    beforeUpload?: (rawFile: UploadRawFile) => boolean;
    /**
     * 上传文件夹时 每次文件发生变更都会触发得事件
     */
    onFolderChange?: (uploadFile: UploadFile, uploadFiles: UploadFiles) => void;
  }>(),
  {
    accept: '.xlsx, .xls',
    autoUpload: true,
    fileSize: 500 * 1024 * 1024 // 默认最大500M
  }
);
let uploadRef = ref<UploadInstance>();

const changeHandle = (uploadFile: UploadFile, uploadFiles: UploadFiles) => {
  props.onChange?.(uploadFile, uploadFiles);
};
// 当上传多个文件/文件夹中存在多个文件时 会触发与文件数量一致的change事件
const debounceChangeHandle = debounce(changeHandle, 20);

const _changeHandle = (uploadFile: UploadFile, uploadFiles: UploadFiles) => {
  debounceChangeHandle(uploadFile, uploadFiles);
  props.onFolderChange?.(uploadFile, uploadFiles);
};

function formatFileSize(size: number) {
  if (size < 1024) {
    return size + 'B';
  }

  if (size < 1024 * 1024) {
    return Math.trunc(size / 1024) + 'K';
  }

  return Math.trunc(size / 1024 / 1024) + 'M';
}

const beforeUpload: UploadProps['beforeUpload'] = (rawFile) => {
  if (props.fileSize && props.fileSize > 0 && rawFile.size > props.fileSize) {
    errorInfo.value = $t('文件大小不可超过{0}', formatFileSize(props.fileSize));
    return false;
  }
  if (props.beforeUpload) {
    return props.beforeUpload(rawFile);
  }
  return true;
};

class UploadError extends Error {
  name = 'UploadError';
  status: number;
  method: string;
  url: string;

  constructor(message: string, status: number, method: string, url: string) {
    super(message);
    this.status = status;
    this.method = method;
    this.url = url;
  }
}

function getError(
  action: string,
  option: UploadRequestOptions,
  xhr: XMLHttpRequest
) {
  let msg: string;

  if (xhr.response) {
    msg = `${xhr.response.error || xhr.response}`;
  } else if (xhr.responseText) {
    msg = `${xhr.responseText}`;
  } else {
    msg = `fail to ${option.method} ${action} ${xhr.status}`;
  }

  return new UploadError(msg, xhr.status, option.method, action);
}

function getBody(xhr: XMLHttpRequest) {
  return xhr.responseText;
}

const popup = usePopup(props);

const errorInfo = ref('');
function report(result: UploadError | null) {
  if (result) {
    errorInfo.value = $t('上传失败');
    return;
  }

  setTimeout(() => popup.done(null), 100);
}

// 自定义上传函数
const httpRequest: UploadRequestHandler = (option) => {
  errorInfo.value = '';

  const xhr = new XMLHttpRequest();
  // 取上传文件的url
  props
    .action()
    .then((data) => {
      // data.endpoint = '/api/importoss';
      // post数据
      const formData = new FormData();
      for (const [key, value] of Object.entries(data.credentials)) {
        formData.append(key, value);
      }
      formData.append(option.filename, option.file, option.file.name);

      if (xhr.upload) {
        xhr.upload.addEventListener('progress', (evt) => {
          const progressEvt = evt as UploadProgressEvent;
          progressEvt.percent =
            evt.total > 0 ? (evt.loaded / evt.total) * 100 : 0;
          option.onProgress(progressEvt);
        });
      }

      xhr.addEventListener('error', () => {
        const error = getError(data.endpoint, option, xhr);
        option.onError(error);
        report(error);
      });

      xhr.addEventListener('load', () => {
        if (xhr.status < 200 || xhr.status >= 300) {
          const error = getError(data.endpoint, option, xhr);
          option.onError(error);
          report(error);
        } else {
          option.onSuccess(getBody(xhr));
          report(null);
        }
      });

      xhr.open('POST', data.endpoint, true);

      if (option.withCredentials && 'withCredentials' in xhr) {
        xhr.withCredentials = true;
      }

      const headers = option.headers || {};
      if (headers instanceof Headers) {
        headers.forEach((value, key) => xhr.setRequestHeader(key, value));
      } else {
        for (const [key, value] of Object.entries(headers)) {
          if (isNil(value)) continue;
          xhr.setRequestHeader(key, String(value));
        }
      }

      xhr.send(formData);
    })
    .catch((e) => {
      const error = new UploadError(e.message || e, 0, 'unknown', '');
      option.onError(error);
      report(error);
    });

  return xhr;
};

const setUploadFolder = () => {
  if (!props.uploadFolder) {
    return;
  }
  const elUploadDom = uploadRef?.value?.$el;
  if (elUploadDom) {
    const uploadFile = elUploadDom.querySelector('input[type="file"]');
    if (uploadFile) {
      uploadFile.setAttribute('webkitdirectory', 'uploadFolder');
    }
  }
};

onMounted(() => {
  setUploadFolder();
});

defineExpose({
  uploadRef
});
</script>

<style lang="scss" scoped>
:deep(.el-upload__tip) {
  color: var(--easy-fail-tip-font-color, red);
}
</style>
