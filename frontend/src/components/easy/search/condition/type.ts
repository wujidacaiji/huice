import { VNode } from 'vue';
import { PlainObject } from '../../core/types';

interface SeachFieldItem {
  name: string;
  component: VNode;
  noUi: boolean;
  key: string;
}

type LayoutItem = {
  id: string;
  show: boolean;
};

type ShortcutItem = {
  name: string;
  params: PlainObject;
  labelInfo?: PlainObject;
};

export type { SeachFieldItem, LayoutItem, ShortcutItem };
