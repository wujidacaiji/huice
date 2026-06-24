import { RouteMeta, RouteRecordRaw } from 'vue-router';

export interface IMenu {
  key: string;
  title: string;
  disabled?: boolean;
  route?: string;
  icon?: string;
  hidden?: boolean;
  separate?: boolean;
  hideTabMenu?: boolean;
  windowOpenUrl?: boolean;
  children?: IMenu[];
}

export interface IRouterMate extends RouteMeta {
  key: string;
  title: string;
  forceRefresh?: boolean;
  separate?: boolean;
  backstageKey: string;
  hidden?: boolean;
  disabled?: boolean;
  icon?: string;
  disVisible?: boolean;
  disCloseable?: boolean;
  windowOpenUrl?: boolean;
}

export type IRouter = {
  meta?: IRouterMate;
  children?: IRouter;
} & RouteRecordRaw;