import { useSlots, watch, ref, computed } from 'vue';
import * as _ from 'lodash-es';
import {
  getConditionFields,
  toVnodeComponents,
  propName,
  getFieldNodesFromSlot
} from './util';
import { useShareData } from '../../core/SharedData';
import { uuid } from '../../core/Common';
import { arrayMove } from '../../core/Common';
import { LayoutItem } from './type';

type Options = {
  layoutData: LayoutItem[];
};

function useInitCondition(options: Options) {
  const { layoutData } = options;
  // 获取查询条件
  const slots = useSlots();
  const defaultSlots = getFieldNodesFromSlot(slots);
  const { fields, fieldInitIndexMap } = getConditionFields(
    defaultSlots,
    layoutData
  );

  // 构建完整查询组件
  const defaultSlot = ref(toVnodeComponents(fields));

  // 内容发生变化时触发组件更新
  watch(
    () => getFieldNodesFromSlot(slots),
    (newfields) => {
      const currentComponents = defaultSlot.value;
      for (const f of newfields) {
        const name = propName(f.props?.name);
        const index = currentComponents.findIndex((e) => e.name == name);
        if (
          index >= 0 &&
          !_.isEqual(currentComponents[index].component.props, f.props)
        ) {
          currentComponents[index].component.props = f.props;
          currentComponents[index].key = uuid();
        }
      }
    }
  );

  // 注册移动元素接口
  const layout = useShareData('search', 'layout');
  layout.control.$('move')((name: string, newIndex: number) => {
    const children = defaultSlot.value;
    const moveIndex = _.findIndex(children, (e) => e.name == name);

    arrayMove(defaultSlot.value, moveIndex, newIndex);
  });

  // 重新加载条件
  const condsKey = ref(0);

  layout.control.$('reload')((defaultTempMap?: Map<string, number>) => {
    // 恢复排序
    if (!defaultTempMap) {
      defaultSlot.value = _.sortBy(defaultSlot.value, (e) => {
        const name = e.name;
        const vnode = fields.find((v) => propName(v.props?.name) == name)!;
        return fieldInitIndexMap.get(vnode);
      });
    } else {
      // 当恢复默认时有默认模板信息时 使用默认模板信息顺寻
      defaultSlot.value = _.sortBy(defaultSlot.value, (e) => {
        const name = e.name;
        return defaultTempMap.get(name);
      });
    }

    // 触发重新更新
    ++condsKey.value;
  });

  layout.control.$('sorted')(() => {
    return defaultSlot.value
      .filter((e) => !e.noUi)
      .map((e) => ({
        name: e.name,
        label: e.component.props?.label
      }));
  });

  // 解决子元素宽度自适应问题
  const compact = computed(() => {
    const length = defaultSlot.value.filter(
      (e) => !e.noUi && !layout.isHidden(e.name)
    ).length;

    return length <= 3;
  });

  // 滚动吸顶吸顶, 把marginBottom留给外部的container
  const scrollContainer = useShareData('search', 'scrollContainer');
  const marginBottom = computed(() =>
    scrollContainer.enable ? '0px' : '12px'
  );

  return {
    defaultSlot,
    condsKey,
    compact,
    marginBottom,
    layout
  };
}

export default useInitCondition;
