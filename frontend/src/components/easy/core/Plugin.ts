import {
  App,
  AppContext,
  createVNode,
  defineComponent,
  getCurrentInstance,
  reactive,
  render,
  pushScopeId,
  popScopeId,
  Ref
} from 'vue';
import { PlainObject, TenantContextProvider } from './types';
import { setTenantContext } from './TenantContext';
import { showError } from './Common';
import {
  RemotePersistApi,
  setRemotePersistApi,
  setLoadDefaultConfigApi,
  LoadDefaultConfigApi
} from './LayoutPersistent';
import { setCmdRightProvider, CmdRightProvider } from './CmdRightsControl';
import { vImageView } from '../common/widget/ImageViewer';
import { VueComponentFactory } from 'ag-grid-vue3/lib/VueComponentFactory';
import { VueFrameworkComponentWrapper } from 'ag-grid-vue3/lib/VueFrameworkComponentWrapper';
import { clone, assign, isObject } from 'lodash-es';

import EyMessageBox from '../common/popup/messageBox';

import { ElDrawer } from 'element-plus';

import { ApiProtocol, setApiProtocol } from './ApiProtocol';
import { SendBeaconHandle, setBeaconHandle, beaconHandle } from './beacon';
import { UiTheme, setUiTheme } from './uiTheme';
import { TranslationHandle, setTranslationHandle } from './i18n';
import { vSearchScrollArea } from '../search/extend/SearchScrollArea';
import {
  CanEditSharedShortcuts,
  setcanEditSharedShortcuts,
  setRefreshShortcutsNum,
  RefreshShortcutsNum,
  CanCheckShortcutsNum,
  setCanCheckShortcutsNum
} from './shortcuts';

import {
  AgHeaderContextMenuExt,
  setExtensionMenus
} from '../common/tab/AgContextMenu.tsx';

import { setImageRewrite } from '../common/EasyImage.vue';

////////////////////////////////////////////////////////////////////
////////////////////////////////////////////////////////////////////
// 修改ag-table bug
VueComponentFactory.mount = (
  component: any,
  props: any,
  _parent: any,
  appContext: any
) => {
  // 设置scopeId
  const scopeId =
    component.__scopeId || (component.extends && component.extends.__scopeId);
  scopeId && pushScopeId(scopeId);

  let vNode: any = createVNode(component, props);
  scopeId && popScopeId();

  // 直接使用前端准备好的appContext
  vNode.appContext = appContext;

  let el: any = document.createElement('div');
  render(vNode, el);

  const destroy = () => {
    if (el) {
      render(null, el);
    }

    el = null;
    vNode = null;
  };

  return { vNode, destroy, el };
};

VueComponentFactory.createAndMountComponent = function (
  component: any,
  params: any,
  parent: any,
  appContext: any
) {
  let componentDefinition = (VueComponentFactory as any).getComponentDefinition(
    component,
    parent
  );
  if (!componentDefinition) {
    return;
  }

  // 包含组件自定义参数
  // cellRenderParams传入的参数不支持响应式
  // 此处修改让其支持响应式
  if (isObject(params) && (params as any)['_$_ps']) {
    const componentParams = ((params as any)['_$_ps'] as () => PlainObject)();

    Reflect.deleteProperty(params, '_$_ps');

    // 以下是为了组件支持响应式
    params = reactive({ ...componentParams, params: Object.freeze(params) });

    // 必须给组件包一层component, 否则响应式不生效, 原因未知
    const realComponent = componentDefinition;
    const realParams = params;
    componentDefinition = defineComponent({
      render() {
        return createVNode(realComponent, realParams);
      }
    });
    params = {};
  } else {
    params = { params: Object.freeze(params) };
  }

  const { vNode, destroy, el } = VueComponentFactory.mount(
    componentDefinition,
    params,
    parent,
    appContext || {}
  );

  // note that the component creation is synchronous so that componentInstance is set by this point
  return {
    componentInstance: vNode.component.proxy,
    element: el,
    destroy
  };
};

const wrapperFix: ThisType<{ parent: any; appContext: any; provides: any }> = {
  superConstructor: function () {
    let instance = getCurrentInstance() as any;

    let provides = {};
    while (instance) {
      if (instance && instance.provides) {
        provides = { ...provides, ...instance.provides };
      }

      instance = instance.parent;
    }

    this.provides = provides;
  },

  createComponent(component: any, params: any) {
    if (!this.appContext) {
      const ctx = this.parent.$.appContext;
      this.appContext = clone(ctx);

      this.appContext.config.errorHandler = (err: unknown) => showError(err);

      const provides = {
        ...this.provides,
        ...ctx.provides,
        ...this.parent.$parent?.$options?.provide
      };

      this.appContext.provides = provides;

      // 清除static provides, 避免内存泄露
      (VueFrameworkComponentWrapper as any).provides = null;
      this.provides = null;
    }

    return VueComponentFactory.createAndMountComponent(
      component,
      params,
      this.parent,
      this.appContext
    );
  }
};

Object.setPrototypeOf(
  VueFrameworkComponentWrapper.prototype.constructor,
  (wrapperFix as any).superConstructor.prototype.constructor
);

assign(VueFrameworkComponentWrapper.prototype, wrapperFix);

/////////////////////////////////////////////////////////////////////
// BigInt
(BigInt.prototype as any).toJSON = function () {
  return this.toString();
};

///////////////////////////////////////////////////////////////////
// hook document.createElement
// 阻止Microsoft edge的wallet插件针对input弹出autocomplete
document.createElement = (function (create) {
  return function (
    this: Document,
    ...args: [tagName: string, options?: ElementCreationOptions | undefined]
  ) {
    const el = create.apply(this, args);
    if (el && el.tagName.toLowerCase() === 'input') {
      el.setAttribute('aria-autocomplete', 'none');
    }
    return el;
  };
})(document.createElement);

/**
 * 单元格划取选中范围时阻止点击选中行能力
 *
 * 当鼠标按下后弹起 如果有两者之间有公共的元素 则会在改元素上触发点击事件
 * 如在元素A按下鼠标 在元素B弹起鼠标 则在AB的公共祖先元素C上会触发click事件 且此时click事件的target元素为C
 *
 * agtable选中行点击事件在 .ag-center-cols-container 绑定 则如果点击事件的元素在此元素上触发则认为是点击了表格元素
 * 这里判断鼠标按下位置与弹起位置不一致时认为是划中文本，非点击事件， 且阻止点击事件向下传播来规避行被选中
 */
const containerClassName = [
  '.ag-center-cols-container',
  '.ag-pinned-left-cols-container'
];
const cellClassName = '.ag-cell';
const getClickContainer = (target: HTMLElement) => {
  for (const container of containerClassName) {
    if (target?.classList?.contains(container)) {
      return target;
    }
    if (target?.closest?.(container)) {
      return target.closest(container);
    }
  }
};
const handle = (e: any) => {
  const target = e.target as HTMLElement;
  const containerNode = getClickContainer(target);
  if (containerNode) {
    const cellNode = target?.closest(cellClassName);
    const signTarget = cellNode as HTMLElement;
    const { clientX, clientY } = e;
    if (e.type == 'mousedown') {
      if (signTarget) {
        signTarget.dataset.position = `${clientX}-${clientY}`;
      }
    } else if (e.type == 'click') {
      const position = signTarget?.dataset.position;
      if (`${clientX}-${clientY}` != position || !position) {
        e.stopPropagation();
      }
      if (signTarget) {
        Reflect.deleteProperty(signTarget.dataset, 'position');
      }
    }
  }
};
const stopPropagationAgCellSelection = () => {
  document.addEventListener('mousedown', handle, true);
  document.addEventListener('click', handle, true);
};
stopPropagationAgCellSelection();

/**
 * 自动埋点
 * 对于button元素/role=menuitem及设置data-beacon-name元素的点击事件进行统计埋点
 */
type TargetElement = HTMLElement | null;
function getBeaconName(target: HTMLElement) {
  const customEle: TargetElement = target?.closest('[data-beacon-name]');
  if (customEle) {
    return customEle.dataset.beaconName;
  }
  const button: TargetElement = target?.closest('button');
  if (button) {
    return button.innerText;
  }
  const menuEle: TargetElement = target?.closest('.easy-cmdbar-menuitem');
  if (menuEle) {
    return menuEle.innerText;
  }
  return '';
}
function getDialogTitle(target: HTMLElement) {
  const dialog = target?.closest('[aria-modal=true]');
  if (dialog) {
    const label = dialog.getAttribute('aria-label');
    if (label) {
      return label;
    }
    const titleDom = dialog.querySelector(
      '.el-message-box__title'
    ) as TargetElement;
    return titleDom?.innerText;
  }
  return '';
}
function recordButtonClick() {
  window.addEventListener(
    'click',
    function (e) {
      const target = e.target as HTMLElement;
      const text = getBeaconName(target);
      if (!text) {
        return;
      }
      const dialogLabel = getDialogTitle(target);
      const sign = dialogLabel ? `${dialogLabel}弹窗_${text}` : text;
      beaconHandle(sign, target);
    },
    true
  );
}
recordButtonClick();

////////////////////////////////////////////////////////////////////
////////////////////////////////////////////////////////////////////
// 全局appContext
let appContext: AppContext | null = null;
export function getMainAppContext() {
  return appContext;
}

export declare interface EasyHookOptions {
  // 租户上下文读取方法
  tenantProvider?: TenantContextProvider;

  // api协议层
  apiProtocol?: ApiProtocol | 'erp2' | 'erpy';

  // layout存储远程服务器的接口: 调整布局时调用
  remotePersistApi?: RemotePersistApi;

  // 表格默认模板 表格列恢复默认时调用
  loadDefaultConfigApi?: LoadDefaultConfigApi;

  // 统计埋点接口
  beaconApi?: SendBeaconHandle;

  // 提供命令权限接口
  canAccess?: CmdRightProvider;

  // 是否可新增/删除共享快捷筛选
  canEditSharedShortcuts?: CanEditSharedShortcuts;

  // 是否可以查看快捷筛选的结果数量
  canCheckShortcutsNum?: CanCheckShortcutsNum;

  // 获取快捷筛选查询到的订单数
  refreshShortcutsNum?: RefreshShortcutsNum;

  // ag-grid表头菜单扩展
  agHeaderContextMenu?: AgHeaderContextMenuExt<any>;

  // 对EasyImage组件, 请求前改url
  imageRewrite?: (
    imgSrc: string | undefined | null
  ) => Ref<string | undefined> | undefined;

  // 页面展示元素主题控制
  uiTheme?: UiTheme;

  // 其他语言翻译函数
  translationHandle?: TranslationHandle;
}

export default function EasyHook(app: App, options?: EasyHookOptions) {
  appContext = app._context;

  // 应用自定义租户上下文
  if (options?.tenantProvider) {
    setTenantContext(options.tenantProvider);
  }

  // 接口协议转换层
  if (options?.apiProtocol) {
    setApiProtocol(options.apiProtocol);
  }

  // layout远程存储接口
  if (options?.remotePersistApi) {
    setRemotePersistApi(options.remotePersistApi);
  }

  if (options?.loadDefaultConfigApi) {
    setLoadDefaultConfigApi(options.loadDefaultConfigApi);
  }

  // 统计埋点接口
  if (options?.beaconApi) {
    setBeaconHandle(options.beaconApi);
  }

  if (options?.canEditSharedShortcuts) {
    setcanEditSharedShortcuts(options.canEditSharedShortcuts);
  }
  if (options?.canCheckShortcutsNum) {
    setCanCheckShortcutsNum(options.canCheckShortcutsNum);
  }

  if (options?.refreshShortcutsNum) {
    setRefreshShortcutsNum(options.refreshShortcutsNum);
  }
  // 提供权限
  if (options?.canAccess) {
    setCmdRightProvider(options.canAccess);
  }

  if (options?.agHeaderContextMenu) {
    setExtensionMenus(options.agHeaderContextMenu);
  }

  if (options?.imageRewrite) {
    setImageRewrite(options?.imageRewrite);
  }

  if (options?.uiTheme) {
    setUiTheme(options.uiTheme);
  }

  if (options?.translationHandle) {
    setTranslationHandle(options.translationHandle);
  }

  // 注册全局image-view
  app.directive('image-view', vImageView);
  app.directive('search-scroll-area', vSearchScrollArea);

  EyMessageBox._context = app._context;

  app.component('XelFocusTrap', (ElDrawer.components as any).ElFocusTrap);

  app.mixin({
    errorCaptured(err) {
      return showError(err);
    }
  });
}
