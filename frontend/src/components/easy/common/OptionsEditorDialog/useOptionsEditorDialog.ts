import { watch } from 'vue';
import { UiTheme, getUiTheme } from '../../core/uiTheme';
import { showDialog } from '../../core/EasyPopup';
import OptionsEditorDialog from './index.vue';
import { IdLabelList } from '../../core/types';
import { DropdownEditor } from '../DropdownEditor';
import { $t } from '../../core/i18n';

type EditFun = (item: IdLabelList[0]) => Promise<void>;
type Props = {
  optionsData: IdLabelList;
  editor?: DropdownEditor; // 下拉列表编辑器
  editorMode?: UiTheme['selectOptionEditorMode'];
};
type Ops = {
  createItem: () => Promise<void>;
  editItem: EditFun;
  deleteItem: EditFun;
  notShowEditor?: boolean;
};
function useOptionsEditorDialog(props: Props, ops: Ops) {
  const editorMode = props.editorMode ?? getUiTheme('selectOptionEditorMode');
  const isPopperMode = editorMode == 'popper';

  if (ops.notShowEditor) {
    return {
      isPopperMode,
      showEditDialog: async () => {}
    };
  }

  const message = new MessageChannel();
  const { port1: sendPort, port2: receivePort } = message;
  receivePort.start();
  watch(
    () => props.optionsData,
    () => {
      sendPort.postMessage({
        type: 'refreshList'
      });
    },
    {
      deep: true
    }
  );

  async function showEditDialog() {
    await showDialog(
      OptionsEditorDialog,
      {
        createItem: ops.createItem,
        editItem: props.editor?.edit ? ops.editItem : undefined,
        deleteItem: props.editor?.delete ? ops.deleteItem : undefined,
        getOptionList: () => props.optionsData,
        receivePort: receivePort
      },
      {
        title: props.editor?.editDialogTitle || $t('设置选项'),
        customStyle: { width: '480px', height: '560px' },
        ...(props.editor?.editDialogProps || {})
      }
    );
  }

  return {
    isPopperMode,
    showEditDialog
  };
}

export default useOptionsEditorDialog;
