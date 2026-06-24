import type {
  AppContext,
  ComponentPublicInstance,
  CSSProperties,
  VNode,
  Slot
} from 'vue';
import type { ComponentSize } from 'element-plus';

export type Action = 'confirm' | 'close' | 'cancel';
export type MessageBoxData = MessageBoxInputData & Action;
export interface MessageBoxInputData {
  value: string;
  action: Action;
}

export interface MessageBoxInputValidator {
  (value: string): boolean | string;
}

export declare interface MessageBoxState {
  autofocus: boolean;
  title: string;
  header?: () => VNode | VNode[];
  footer?: () => VNode | VNode[];

  customClass: string;
  customStyle: CSSProperties;

  showConfirmButton: boolean;
  showCancelButton: boolean;
  action: Action;
  confirmButtonText: string;
  cancelButtonText: string;
  confirmButtonLoading: boolean;
  cancelButtonLoading: boolean;
  confirmButtonClass: string;
  confirmButtonDisabled: boolean;
  cancelButtonClass: string;

  beforeClose:
    | null
    | ((
        action: Action,
        instance: MessageBoxState,
        done: () => void
      ) => Promise<void>);
  callback: null | Callback;
  distinguishCancelAndClose: boolean;
  modalFade: boolean;
  modalClass: string;
  // refer to: https://github.com/ElemeFE/element/commit/2999279ae34ef10c373ca795c87b020ed6753eed
  // seemed ok for now without this state.
  // isOnComposition: false, // temporary remove
  zIndex: number;

  noFooter?: boolean;
}

export type Callback =
  | ((value: string, action: Action) => any)
  | ((action: Action) => any);

/** Options used in MessageBox */
export interface EyMessageBoxOptions {
  /**
   * auto focus when open message-box
   */
  autofocus?: boolean;

  /** Callback before MessageBox closes, and it will prevent MessageBox from closing */
  beforeClose?: (
    action: Action,
    instance: MessageBoxState,
    done: () => void
  ) => void;

  /** Custom class name for MessageBox */
  customClass?: string;

  /** Custom inline style for MessageBox */
  customStyle?: CSSProperties;

  /** MessageBox closing callback if you don't prefer Promise */
  //callback?: Callback;

  /** Text content of cancel button */
  cancelButtonText?: string;

  /** Text content of confirm button */
  confirmButtonText?: string;

  /** Custom class name of cancel button */
  cancelButtonClass?: string;

  /** Custom class name of confirm button */
  confirmButtonClass?: string;

  /** Whether MessageBox can be drag */
  draggable?: boolean;

  /** Content of the MessageBox */
  //message?: string | VNode | (() => VNode);

  /** Title of the MessageBox */
  title?: string;

  /** Whether to distinguish canceling and closing */
  distinguishCancelAndClose?: boolean;

  /** Whether to lock body scroll when MessageBox prompts */
  lockScroll?: boolean;

  /** Whether to show a cancel button */
  showCancelButton?: boolean;

  /** Whether to show a confirm button */
  showConfirmButton?: boolean;

  /** Whether to show a close button */
  showClose?: boolean;

  /** Whether to use round button */
  roundButton?: boolean;

  /** Whether MessageBox can be closed by clicking the mask */
  closeOnClickModal?: boolean;

  /** Whether MessageBox can be closed by pressing the ESC */
  closeOnPressEscape?: boolean;

  /** Whether to close MessageBox when hash changes */
  closeOnHashChange?: boolean;

  /** Custom size of confirm and cancel buttons */
  buttonSize?: ComponentSize;

  /** Custom element to append the message box to */
  appendTo?: HTMLElement | string;

  noFooter?: boolean;
}

export interface IEyMessageBox {
  _context: AppContext | null;

  /** Show a message box */
  // (message: string, title?: string, type?: string): Promise<MessageBoxData>

  /** Show a message box */
  (
    options: EyMessageBoxOptions,
    ready: (
      vm: ComponentPublicInstance<{
        doClose: () => void;
        title: string;
        header?: Slot;
        footer?: Slot;
      }>
    ) => void,
    appContext?: AppContext | null
  ): Promise<MessageBoxData>;

  /** Close current message box */
  close(): void;
}
