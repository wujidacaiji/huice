import { ElTooltip } from 'element-plus';
import { GridApi } from 'ag-grid-community';
import { isPromise, isString } from '@vue/shared';
import { columnHeaderSuffix, getSelectedRows } from '../../core/TableUtil';
import EasyIcon from '../EasyIcon.vue';
import { IconNames } from '../Icons';
import { useClipboard } from '../../core/Common';
import { TipError } from '../../core/Errors';
import { notifySuccess } from '../../core/EasyPopup';
import { $t } from '../../core/i18n';

type CopyData = string | { text: string; successTip: string };
type CopyResult = CopyData | Promise<CopyData>;

/*
  ag 表头增加copy按钮
*/
export function columnHeaderWithCopy<M, F extends keyof M>(
  clazz: { prototype: M },
  field: F,
  toCopyableText: (selectedDatas: M[]) => CopyResult,
  unselectMessage?: string
) {
  const { copy: copyText } = useClipboard();

  // 执行copy
  const copy = async (api: GridApi) => {
    const selectRows = getSelectedRows(api);
    if (selectRows.length == 0) {
      throw new TipError($t(unselectMessage || '请选择订单'));
    }

    // 调用回调转化成文本数据
    const result = toCopyableText(selectRows as any);
    let copyData: CopyData;
    if (isPromise(result)) {
      copyData = await result;
    } else {
      copyData = result;
    }

    if (isString(copyData)) {
      await copyText(copyData);
      await notifySuccess($t('复制成功'));
    } else {
      await copyText(copyData.text);
      await notifySuccess(copyData.successTip);
    }
  };

  columnHeaderSuffix(clazz, field).jsx((params) => {
    return () => (
      <ElTooltip content={$t('复制')} placement="top">
        <EasyIcon
          name={IconNames.easyCopyDocument}
          onClick={() => copy(params.api)}
          class="easy-cell-in-icon"
        />
      </ElTooltip>
    );
  });
}


export function columnHeaderCopyCurrentPage<M, F extends keyof M>(
  clazz: { prototype: M },
  field: F,
  toCopyableText: (currentPageDatas: M[]) => CopyResult,
  successTip?: string
) {
  const { copy: copyText } = useClipboard();

  const copy = async (api: GridApi) => {
    try {
      const renderedNodes = api.getRenderedNodes();
      const currentPageDatas = renderedNodes
        .map(node => node.data)
        .filter(Boolean); 
      if (currentPageDatas.length === 0) {
        notifySuccess($t('当前页无数据'));
        return;
      }
    const result = toCopyableText(currentPageDatas as any);
    let copyData: CopyData;
    if (isPromise(result)) {
      copyData = await result;
    } else {
      copyData = result;
    }
    if (isString(copyData)) {
      await copyText(copyData);
      await notifySuccess($t('复制成功'));
    } else {
      await copyText(copyData.text);
      await notifySuccess(copyData.successTip);
    }

    } catch (error) {
      throw new TipError($t('复制失败，请重试'));
    }
  };

  columnHeaderSuffix(clazz, field).jsx((params) => {
    return () => (
      <ElTooltip content={$t('复制当前页所有数据')} placement="top">
        <EasyIcon
          name={IconNames.easyCopyDocument}
          onClick={() => copy(params.api)}
          class="easy-cell-in-icon"
        />
      </ElTooltip>
    );
  });
}
