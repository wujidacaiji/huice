import EasyUpload from './EasyUpload.vue';
import { showDialog } from '../core/EasyPopup';
import { $t } from '../core/i18n';

/**
 * 显示上传文件dialog
 */
export async function uploadFile(options: {
  action: () => Promise<{
    endpoint: string;
    credentials: Record<string, string>;
  }>;
  title?: string;

  selectText?: string;
  belowTip?: string;

  // 文件格式限制
  accept?: string;

  // 文件大小限制
  fileSize?: number;
}) {
  await showDialog(
    EasyUpload,
    {
      action: options.action,
      selectText: options.selectText,
      belowTip: options.belowTip,
      accept: options.accept,
      fileSize: options.fileSize
    },
    {
      title: $t(options.title || '文件上传'),
      customStyle: { width: '500px', height: '290px' },
      defaultFooter: false
    }
  );
}
