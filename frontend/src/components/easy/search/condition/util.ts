import {
  VNode,
  RendererNode,
  RendererElement,
  Fragment,
  SetupContext
} from 'vue';
import { uuid } from '../../core/Common';
import * as _ from 'lodash-es';
import { LayoutItem, SeachFieldItem } from './type';

type SlotNode = VNode<
  RendererNode,
  RendererElement,
  {
    [key: string]: any;
  }
>;

function getSlotNodes(vnodes: SlotNode[]): SlotNode[] {
  if (vnodes.length !== 1) {
    return vnodes;
  }

  const type = vnodes[0].type;
  if (type == Fragment) {
    const children = vnodes[0].children as any;
    if (!children) {
      return [];
    }

    // 存在default插槽
    if (_.isFunction(children.default)) {
      return getSlotNodes(children.default?.() || []);
    }
    return getSlotNodes(children);
  }

  return vnodes;
}

function getFieldNodesFromSlot(slots: SetupContext['slots']): SlotNode[] {
  return getSlotNodes(slots.default?.() || []);
}

function getConditionFields(fields: SlotNode[], layoutDatas: LayoutItem[]) {
  // 列是否显示
  const visibleMap: Record<string, boolean> = {};

  // 分成三组
  const grouped = _.groupBy(fields, (e) => {
    if (_.isSymbol(e.type)) {
      // 注释
      return 'comment';
    }

    const name = propName(e.props?.name);
    if (
      e.props &&
      (e.props.defaultHide || _.isString(e.props['default-hide']))
    ) {
      visibleMap[name] = false;
      // 默认不显示的
      return 'hidden';
    }

    if (_.isObject(e.type) && (e.type as any).props?.noUi) {
      visibleMap[name] = false;
      // 无界面的
      return 'none';
    }

    visibleMap[name] = true;
    return 'visible'; // 需要显示的
  });

  // vue代码中编排组件位置
  const fieldInitIndexMap = new Map<VNode, number>();
  [
    ...(grouped.visible || []),
    ...(grouped.hidden || []),
    ...(grouped.none || [])
  ].forEach((f, i) => fieldInitIndexMap.set(f, i));

  // 用本地的配置覆盖默认配置
  layoutDatas.forEach((e) => (visibleMap[e.id] = e.show));

  // 排序
  const sortedFields = _.sortBy(
    (grouped.visible || []).concat(grouped.hidden || []),
    (e, index) => {
      const name = propName(e.props?.name);

      // 查询本地配置
      let layoutIndex = layoutDatas.findIndex((i) => i.id == name);
      // 未在本地缓存中的元素按原位置放置
      if (layoutIndex < 0) {
        layoutIndex = index;
        // 显示中的元素排在前边
      } else if(visibleMap[name]) {
        layoutIndex -= 100000;
        // 隐藏中元素放在最后边
      } else {
        layoutIndex += 100000;
      }

      return layoutIndex;
    }
  );

  // 无界面的放在后面
  return {
    fields: [...sortedFields, ...(grouped.none || [])],
    fieldInitIndexMap
  };
}

// 属性名可能是个数组, 第一个作为名字
function propName(name: any) {
  if (_.isArray(name)) return name[0];
  return name;
}

function toVnodeComponents(vnodes: VNode[]): SeachFieldItem[] {
  return vnodes.map((v) => ({
    name: propName(v.props?.name),
    component: v,
    noUi: !!(v.type as any).props?.noUi, // 无ui的不需要drag
    key: uuid()
  }));
}

export {
  getConditionFields,
  propName,
  toVnodeComponents,
  getFieldNodesFromSlot
};
