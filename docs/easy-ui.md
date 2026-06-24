# Easy 组件库使用文档

Easy 组件库是针对 erpx-web 项目封装的通用 UI 组件库，基于 **Vue 3 + Element Plus + AG-Grid** 构建，专为 ERP 业务场景设计。

## 目录

- [1. 架构概览](#1-架构概览)
- [2. 弹窗系统](#2-弹窗系统)
  - [2.1 showDialog](#21-showdialog)
  - [2.2 showDrawer](#22-showdrawer)
  - [2.3 showPopover](#23-showpopover)
  - [2.4 usePopup](#24-usepopup)
  - [2.5 PopupContainer](#25-popupcontainer)
- [3. 搜索场景](#3-搜索场景)
  - [3.1 SearchPanel](#31-searchpanel)
  - [3.2 SearchCondition](#32-searchcondition)
  - [3.3 SearchTable](#33-searchtable)
  - [3.4 搜索字段组件](#34-搜索字段组件)
  - [3.5 类型定义](#35-类型定义)
- [4. 表格列定义](#4-表格列定义)
  - [4.1 ColInfo 装饰器](#41-colinfo-装饰器)
  - [4.2 mode 组件参数用法](#42-mode-组件参数用法)
  - [4.3 自定义表头](#43-自定义表头)
  - [4.4 自定义单元格渲染](#44-自定义单元格渲染)
  - [4.5 columnRenderer](#45-columnrenderer)
  - [4.6 格式化函数](#46-格式化函数)
- [5. 表单场景](#5-表单场景)
  - [5.1 EasyForm](#51-easyform)
  - [5.2 FormItems](#52-formitems)
  - [5.3 FormTable](#53-formtable)
  - [5.4 FormButtons](#54-formbuttons)
  - [5.5 表单项组件](#55-表单项组件)
  - [5.6 类型定义](#56-类型定义)
  - [5.7 表单验证工具](#57-表单验证工具)
- [6. 操作按钮](#6-操作按钮)
  - [6.1 CmdBar / TableCmdBar](#61-cmdbar--tablecmdbar)
  - [6.2 CmdMenu](#62-cmdmenu)
  - [6.3 CmdMenuItem](#63-cmdmenuitem)
  - [6.4 TableCmdHandles](#64-tablecmdhandles)
- [7. 杂项](#7-杂项)
  - [7.1 布局组件](#71-布局组件)
  - [7.2 EasyIcon 图标组件](#72-easyicon-图标组件)
  - [7.3 Transform 转换器](#73-transform-转换器)
  - [7.4 API 装饰器](#74-api-装饰器)
  - [7.5 租户存储](#75-租户存储)
  - [7.6 错误类型](#76-错误类型)
  - [7.7 EasyHook 扩展](#77-easyhook-扩展)

---

## 1. 架构概览

### 组件命名约定

| 前缀       | 用途                           | 示例                             |
| ---------- | ------------------------------ | -------------------------------- |
| **Sf\***   | Search Field，搜索条件字段组件 | SfInput、SfDate、SfSelect        |
| **Fi\***   | Form Item，表单项组件          | FiInput、FiInputNumber、FiSelect |
| **Easy\*** | 容器级组件                     | EasyPage、EasyForm、EasyTabs     |
| **Cmd\***  | Command，命令栏组件            | CmdBar、CmdMenu、TableCmdBar     |

---

## 2. 弹窗系统

弹窗系统提供三种弹窗类型：**Dialog（模态框）**、**Drawer（抽屉）**、**Popover（气泡）**。

### 2.1 showDialog

模态对话框，用于需要用户确认或输入的场景。

**使用方式：**

```typescript
import * as easy from '@/components/easy';

const result = await easy.showDialog(
  Component,
  {
    /* props */
  },
  {
    title: '登记拦截',
    customStyle: { width: '480px', height: 'auto' },
    defaultFooter: false
  }
);
```

**参数：**

| 参数名    | 类型      | 说明                       |
| --------- | --------- | -------------------------- |
| component | Component | 弹窗组件（必需）           |
| props     | Object    | 传递给组件的 props（必需） |
| options   | Object    | 弹窗配置选项               |

**options 配置：**

| 属性                      | 类型       | 默认值                          | 说明                  |
| ------------------------- | ---------- | ------------------------------- | --------------------- |
| title                     | string     | '请选择'                        | 弹窗标题              |
| defaultFooter             | boolean    | true                            | 是否显示底部按钮      |
| confirmButtonText         | string     | '确定'                          | 确定按钮文本          |
| cancelButtonText          | string     | '取消'                          | 取消按钮文本          |
| showCancelButton          | boolean    | true                            | 是否显示取消按钮      |
| showClose                 | boolean    | true                            | 是否显示关闭按钮      |
| modal                     | boolean    | true                            | 显示遮罩层            |
| closeOnClickModal         | boolean    | false                           | 点击遮罩层是否关闭    |
| closeOnPressEscape        | boolean    | false                           | 按 ESC 是否关闭       |
| autofocus                 | boolean    | false                           | 是否自动聚焦          |
| size                      | string     | ''                              | 尺寸（如 '500px'）    |
| customStyle               | StyleValue | { width: '60%', height: '60%' } | 自定义样式            |
| customClass               | string     | ''                              | 自定义 CSS 类         |
| distinguishCancelAndClose | boolean    | false                           | 区分 X 关闭和取消按钮 |
| callback                  | Function   | noop                            | 随时回调函数          |

**返回值：** `Promise<T>`，T 为组件通过 `popupCtx.done(result)` 返回的类型。

### 2.2 showDrawer

抽屉面板，用于侧边滑出的详细内容展示。

**使用方式：**

```typescript
await easy.showDrawer(
  Component,
  { orderId: 123 },
  {
    title: '分拣信息',
    size: '30%',
    direction: 'rtl'
  }
);
```

**参数：**

| 参数名    | 类型      | 说明                       |
| --------- | --------- | -------------------------- |
| component | Component | 抽屉组件（必需）           |
| props     | Object    | 传递给组件的 props（必需） |
| options   | Object    | 抽屉配置选项               |

**options 配置：**

| 属性               | 类型     | 默认值   | 说明                          |
| ------------------ | -------- | -------- | ----------------------------- |
| title              | string   | '请选择' | 抽屉标题                      |
| direction          | string   | 'rtl'    | 方向：'ltr'/'rtl'/'ttb'/'btt' |
| modal              | boolean  | false    | 显示遮罩层                    |
| closeOnClickModal  | boolean  | false    | 点击遮罩层是否关闭            |
| closeOnPressEscape | boolean  | true     | 按 ESC 是否关闭               |
| showClose          | boolean  | true     | 是否显示关闭按钮              |
| defaultFooter      | boolean  | false    | 是否显示底部按钮              |
| confirmButtonText  | string   | '确定'   | 确定按钮文本                  |
| cancelButtonText   | string   | '取消'   | 取消按钮文本                  |
| size               | string   | '30%'    | 抽屉宽度/高度                 |
| callback           | Function | noop     | 随时回调函数                  |
| modalClass         | string   | ''       | 遮罩层自定义类名              |

**返回值：** `Promise<T>`，T 为组件通过 `popupCtx.done(result)` 返回的类型。

### 2.3 showPopover

气泡卡片，用于轻量级的浮层内容。

**使用方式：**

```typescript
await easy.showPopover(Component, { data: selectedData }, virtualRef, {
  placement: 'bottom',
  width: '300px'
});
```

**参数：**

| 参数名     | 类型       | 说明                       |
| ---------- | ---------- | -------------------------- |
| component  | Component  | 气泡组件（必需）           |
| props      | Object     | 传递给组件的 props（必需） |
| virtualRef | Ref \| any | 定位参考元素（必需）       |
| options    | Object     | 气泡配置选项               |

**options 配置：**

| 属性           | 类型             | 默认值    | 说明                                   |
| -------------- | ---------------- | --------- | -------------------------------------- |
| placement      | string           | 'bottom'  | 位置：'top'/'bottom'/'left'/'right' 等 |
| width          | string \| number | '150px'   | 气泡宽度                               |
| defaultFooter  | boolean          | true      | 是否显示底部按钮                       |
| callback       | Function         | noop      | 回调函数                               |
| focus          | boolean          | true      | 是否自动聚焦                           |
| showCloseModal | boolean          | false     | 是否显示遮罩层                         |
| closeOnBlur    | boolean          | true      | 失焦是否关闭                           |
| popperStyle    | StyleValue       | undefined | 弹出层样式                             |
| popperClass    | string           | ''        | 弹出层 CSS 类                          |
| effect         | string           | 'light'   | 主题：'light'/'dark'                   |
| offset         | number           | undefined | 偏移距离                               |

**返回值：** `Promise<T>`，T 为组件通过 `popupCtx.done(result)` 返回的类型。

### 2.4 usePopup

在弹窗组件内部使用的 Hook。

**使用方式：**

```typescript
const props = defineProps<{
  data: easy.PlainObject;
  popupCtx?: PopupCtx<ResultType>;
}>();

const popup = easy.usePopup(props);

popup.resultDef(async () => {
  await formRef.value?.validate();
  popup.done(true);
});

popup.beforeClose(async () => {
  return true;
});
```

**popup 对象方法：**

| 方法                  | 说明                            |
| --------------------- | ------------------------------- |
| done(result)          | 关闭弹窗并返回结果              |
| resultDef(callback)   | 定义确认按钮处理逻辑            |
| beforeClose(callback) | 关闭前校验，返回 false 阻止关闭 |
| isDialog              | 是否以 Dialog 显示              |
| isDrawer              | 是否以 Drawer 显示              |
| isPopover             | 是否以 Popover 显示             |

### 2.5 PopupContainer

用于在弹窗组件内定义自定义 header/footer。**仅在弹窗内没有使用 EasyPage 或 EasyForm 时才需要使用 PopupContainer**，如果弹窗内已有 EasyPage 或 EasyForm 作为容器，则不需要额外包裹 PopupContainer。

**使用方式：**

```vue
<template>
  <PopupContainer>
    <template #header>自定义标题</template>
    <!-- 组件主体内容（没有 EasyPage 或 EasyForm 时使用） -->
    <template #footer>
      <el-button @click="popup.done()">取消</el-button>
      <el-button type="primary" @click="handleSave">保存</el-button>
    </template>
  </PopupContainer>
</template>
```

---

## 3. 搜索场景

### 3.1 SearchPanel

搜索面板容器。

**使用方式：**

```vue
<SearchPanel
  ref="searchPanelRef"
  name="validity-period-mgr"
  :after="onAfterSearch"
>
  <SearchCondition no-setting no-shortcut>
    <SfInput name="keyword" label="关键词" />
  </SearchCondition>

  <TableCmdBar :handles="handles">
    <cmd-menu index="add" label="新增" />
  </TableCmdBar>

  <SearchTable
    url="/erp/api/main/wms/stock/sku/page"
    :column-defs="StockDetailClass"
    row-selection="multiple"
  />
</SearchPanel>
```

**Props：**

| 参数       | 类型     | 说明                           |
| ---------- | -------- | ------------------------------ |
| name       | string   | 查询面板名称（必需，全局唯一） |
| url        | string   | 查询 URL                       |
| autoSearch | boolean  | 首次打开是否自动查询           |
| before     | Function | 查询前钩子                     |
| after      | Function | 查询后钩子                     |

**Expose 方法：**

| 方法                           | 说明                   |
| ------------------------------ | ---------------------- |
| search()                       | 执行搜索               |
| setParams(params, autoSearch?) | 设置参数并可选自动搜索 |
| reset()                        | 重置参数并查询         |
| param(name?)                   | 获取参数值             |

### 3.2 SearchCondition

搜索条件区组件。

**Props：**

| 参数             | 类型    | 说明             |
| ---------------- | ------- | ---------------- |
| noSetting        | boolean | 是否隐藏设置按钮 |
| noShortcut       | boolean | 是否禁用快捷筛选 |
| searchButtonText | string  | 搜索按钮文本     |

### 3.3 SearchTable

搜索结果表格组件。

**Props：**

| 参数                        | 类型    | 说明                              |
| --------------------------- | ------- | --------------------------------- |
| url                         | string  | 查询 URL（必需）                  |
| columnDefs                  | Class   | 列定义类（必需）                  |
| row-selection               | string  | 行选择模式：'single' / 'multiple' |
| row-multi-select-with-click | boolean | 多选时单击选择                    |
| free-select-text            | boolean | 自由选择文本                      |
| cell-align-top              | boolean | 单元格居顶                        |
| no-rows-message             | string  | 无数据消息                        |
| row-height                  | number  | 行高度                            |
| seq                         | boolean | 显示行号                          |

**Expose 方法：** api(), data(), redraw(), totalRows()

---

### 3.4 搜索字段组件

#### 3.4.1 SfInput - 文本输入

```vue
<SfInput name="keyword" label="关键词" clearable />
```

| 参数          | 类型    | 默认值 | 说明                   |
| ------------- | ------- | ------ | ---------------------- |
| name          | string  | -      | 字段名（必需）         |
| label         | string  | -      | 标签文本（必需）       |
| defaultValue  | string  | -      | 默认值                 |
| sendDefault   | boolean | -      | 发送请求时默认值也发送 |
| persist       | boolean | -      | 是否保存上次搜索值     |
| map           | Object  | -      | 值映射转换             |
| rawId         | boolean | -      | 保持 ID 类型不变       |
| unreset       | boolean | -      | 点击清除不重置值       |
| defaultHide   | boolean | -      | 默认隐藏               |
| clearable     | boolean | true   | 输入值是否可清除       |
| double        | boolean | -      | 组件是否占两格         |
| help          | string  | -      | 帮助信息               |
| maxlength     | number  | -      | 最大输入长度           |
| minlength     | number  | -      | 最小输入长度           |
| showWordLimit | boolean | -      | 是否显示统计字数       |

#### 3.4.2 SfSelect - 下拉选择

```vue
<SfSelect name="status" label="状态" url="/api/statuses" />
<SfSelect name="type" label="类型" :callback="getTypeList" />
```

| 参数           | 类型     | 默认值 | 说明                               |
| -------------- | -------- | ------ | ---------------------------------- |
| name           | string   | -      | 字段名（必需）                     |
| label          | string   | -      | 标签文本（必需）                   |
| defaultValue   | number   | -      | 默认值                             |
| url            | string   | -      | 获取下拉数据 URL（最低优先级）     |
| transform      | string   | -      | 获取下拉数据的数据源（最高优先级） |
| callback       | Function | -      | 获取下拉数据函数                   |
| callbackParams | string[] | -      | callback 参数名列表                |
| excludes       | number[] | -      | 排除特定 ID                        |
| autoSearch     | boolean  | -      | 选择变更时是否发起列表查询         |
| clearable      | boolean  | true   | 选中内容是否可清除                 |
| editor         | Object   | -      | 下拉列表编辑器                     |
| editorIcon     | Object   | -      | 下拉编辑中新加按钮 icon            |
| popperClass    | string   | -      | 下拉容器类名                       |
| disabled       | boolean  | -      | 是否禁用                           |
| allowCreate    | boolean  | false  | 是否可以创建                       |
| editorMode     | string   | -      | 编辑模式                           |
| help           | string   | -      | 帮助信息                           |
| rawId          | boolean  | -      | 保持 ID 类型不变                   |

#### 3.4.3 SfInputList - 多值输入

```vue
<SfInputList name="orderNoList" label="订单号" :max-count="500" />
```

| 参数             | 类型     | 默认值 | 说明                                |
| ---------------- | -------- | ------ | ----------------------------------- |
| name             | string   | -      | 字段名（必需）                      |
| label            | string   | -      | 标签文本（必需）                    |
| popupPlaceholder | string   | -      | 点击...弹出 textarea 的 Placeholder |
| popupRows        | number   | 5      | 点击...弹出 textarea 的行数         |
| maxCount         | number   | 500    | 文本切割为数组后的长度校验          |
| clearable        | boolean  | true   | 文本是否可清除                      |
| double           | boolean  | -      | 组件是否占两格                      |
| help             | string   | -      | 帮助信息                            |
| textToArray      | Function | -      | 自定义输入文本转换为数组方法        |

#### 3.4.4 SfDateRange - 日期范围

```vue
<SfDateRange name="createTimeRange" label="创建时间" />
```

| 参数         | 类型     | 默认值 | 说明                     |
| ------------ | -------- | ------ | ------------------------ |
| name         | string   | -      | 字段名（必需）           |
| label        | string   | -      | 标签文本（必需）         |
| time         | boolean  | true   | 是否包含时间选择器       |
| shortcuts    | Array    | -      | 快捷选项设置             |
| clearable    | boolean  | true   | 是否可清除               |
| persist      | boolean  | false  | 是否保存输入框查询过的值 |
| popperClass  | string   | ''     | 弹出层类名               |
| type         | string   | ''     | 选择器类型               |
| disabled     | boolean  | false  | 是否禁用                 |
| disabledDate | Function | -      | 禁用日期判断函数         |

#### 3.4.5 SfDate - 日期选择

```vue
<SfDate name="createTime" label="创建时间" />
```

| 参数         | 类型     | 默认值 | 说明               |
| ------------ | -------- | ------ | ------------------ |
| name         | string   | -      | 字段名（必需）     |
| label        | string   | -      | 标签文本（必需）   |
| type         | string   | ''     | 选择器类型         |
| time         | boolean  | false  | 是否包含时间选择器 |
| clearable    | boolean  | true   | 是否可清除         |
| disabledDate | Function | -      | 禁用日期判断函数   |

#### 3.4.6 SfTime - 时间选择

```vue
<SfTime name="startTime" label="开始时间" />
```

提交格式为 HH:mm:ss。

| 参数        | 类型    | 默认值 | 说明             |
| ----------- | ------- | ------ | ---------------- |
| name        | string  | -      | 字段名（必需）   |
| label       | string  | -      | 标签文本（必需） |
| defaultHide | boolean | -      | 是否默认不展示   |

#### 3.4.7 SfTimeRange - 时间范围

```vue
<SfTimeRange name="timeRange" label="时间范围" />
```

| 参数        | 类型             | 默认值 | 说明               |
| ----------- | ---------------- | ------ | ------------------ |
| name        | [string, string] | -      | 字段名数组（必需） |
| label       | string           | -      | 标签文本（必需）   |
| double      | boolean          | -      | 组件是否占两格     |
| defaultHide | boolean          | -      | 是否默认不展示     |

#### 3.4.8 SfNumberRange - 数字范围

```vue
<SfNumberRange name="amountRange" label="金额范围" :decimal="2" />
```

| 参数        | 类型             | 默认值     | 说明                 |
| ----------- | ---------------- | ---------- | -------------------- |
| name        | [string, string] | -          | 字段名数组（必需）   |
| label       | string           | -          | 标签文本（必需）     |
| decimal     | number           | 0          | 小数位数             |
| double      | boolean          | -          | 组件是否占两格       |
| unreset     | boolean          | -          | 点击清除是否重置值   |
| defaultHide | boolean          | -          | 是否默认不展示       |
| help        | string           | -          | 帮助信息             |
| min         | number           | -100000000 | 最小值               |
| max         | number           | 100000000  | 最大值               |
| formater    | Function         | -          | 自定义格式化数字函数 |

#### 3.4.9 SfAutocomplete - 自动补全

```vue
<SfAutocomplete name="keyword" label="关键词" :callback="fetchSuggestions" />
```

| 参数        | 类型     | 默认值 | 说明                           |
| ----------- | -------- | ------ | ------------------------------ |
| name        | string   | -      | 字段名（必需）                 |
| label       | string   | -      | 标签文本（必需）               |
| history     | number   | -      | 输入框查询历史信息保存最多条数 |
| callback    | Function | -      | 取下拉列表的回调函数（必需）   |
| cached      | boolean  | true   | 是否缓存 callback 结果         |
| clearable   | boolean  | true   | 文本框是否可清除               |
| double      | boolean  | -      | 组件是否占两列宽度             |
| help        | string   | -      | 帮助信息                       |
| defaultHide | boolean  | -      | 是否默认不展示                 |

#### 3.4.10 SfCascader - 级联选择

```vue
<SfCascader
  :name="['province', 'city']"
  label="地区"
  :callback="fetchRegions"
/>
```

| 参数             | 类型          | 默认值 | 说明                             |
| ---------------- | ------------- | ------ | -------------------------------- |
| name             | string[]      | -      | 字段名数组（必需）               |
| label            | string        | -      | 标签文本（必需）                 |
| cascaderProps    | CascaderProps | -      | 级联属性，同 element-plus        |
| callback         | Function      | -      | 通过回调函数提供数据源           |
| placeholder      | string        | -      | 文本框描述文字                   |
| showAllLevels    | boolean       | true   | 输入框中是否显示选中值的完整路径 |
| double           | boolean       | -      | 组件是否双倍宽度                 |
| rawId            | boolean       | -      | 保持原始 id 类型                 |
| useDeepPath      | boolean       | -      | 是否只返回最具代表性的值         |
| notNeedcompress  | boolean       | -      | 使用原始值，不对数据做压缩       |
| popperClass      | string        | ''     | 弹出内容的自定义类名             |
| useVirtualList   | boolean       | false  | 是否使用延迟渲染                 |
| showSelectButton | boolean       | false  | 是否展示全选/反选按钮            |
| showFilterInput  | boolean       | false  | 是否展示过滤输入框               |
| filterAllItems   | boolean       | false  | 是否过滤出全部结果               |

#### 3.4.11 SfCheckboxGroup - 多选选项组

```vue
<SfCheckboxGroup
  :name="['status1', 'status2']"
  label="状态"
  :children="['启用', '禁用']"
/>
```

| 参数        | 类型               | 默认值 | 说明                                  |
| ----------- | ------------------ | ------ | ------------------------------------- |
| name        | string[]           | -      | 字段名数组（必需）                    |
| label       | string             | -      | 标签文本（必需）                      |
| double      | boolean            | -      | 组件是否占两列宽度                    |
| outer       | boolean            | -      | 放 SearchCondition 外面，显示的比较大 |
| noSplit     | boolean            | -      | 不显示分割线                          |
| children    | string[]           | -      | 子选项数组                            |
| trueValue   | Object \| Function | -      | 选中时自定义传参数                    |
| falseValue  | Object \| Function | -      | 未选中时自定义传参数                  |
| defaultHide | boolean            | -      | 是否默认隐藏                          |

#### 3.4.12 SfRadioGroup - 单选选项组

```vue
<SfRadioGroup name="status" label="状态" uncheckable />
```

| 参数        | 类型    | 默认值 | 说明                                  |
| ----------- | ------- | ------ | ------------------------------------- |
| name        | string  | -      | 字段名（必需）                        |
| label       | string  | -      | 标签文本（必需）                      |
| uncheckable | boolean | -      | 是否允许取消选择                      |
| double      | boolean | -      | 组件是否占两格                        |
| outer       | boolean | -      | 放 SearchCondition 外面，显示的比较大 |
| defaultHide | boolean | -      | 是否默认隐藏                          |

#### 3.4.13 SfHiddenParam - 隐藏字段

```vue
<SfHiddenParam name="type" :value="1" />
```

| 参数       | 类型    | 默认值 | 说明                                 |
| ---------- | ------- | ------ | ------------------------------------ |
| name       | string  | -      | 字段名（必需）                       |
| value      | any     | -      | 向后端提交的值（必需）               |
| autoSearch | boolean | -      | 值变化时是否自动执行查询             |
| noUi       | boolean | -      | 用来 SearchCondition 中判断是否有 UI |

#### 3.4.14 SfMselect - 多选下拉

```vue
<SfMselect name="statusList" label="状态" url="/api/statuses" />
```

| 参数                         | 类型     | 默认值 | 说明                                              |
| ---------------------------- | -------- | ------ | ------------------------------------------------- |
| name                         | string   | -      | 字段名（必需）                                    |
| label                        | string   | -      | 标签文本（必需）                                  |
| placeholder                  | string   | -      | placeholder 文案                                  |
| url                          | string   | -      | 获取下拉数据的 url（最低优先级）                  |
| transform                    | string   | -      | 获取下拉数据的数据源（最高优先级）                |
| callback                     | Function | -      | 获取下拉数据的函数（中等优先级）                  |
| callbackParams               | string[] | -      | 从查询条件中获取同名 key 作为 callback 参数       |
| excludes                     | number[] | -      | 排除下拉数据中的特定 ID                           |
| editor                       | Object   | -      | 下拉列表编辑器                                    |
| double                       | boolean  | -      | 双倍宽度                                          |
| maxCollapseTags              | number   | 1      | 显示的 Tag 的最大数量                             |
| autoSearch                   | boolean  | -      | 选择变更时是否发起列表查询                        |
| retainFilterWhenSelectChange | boolean  | -      | 选择项发生变化时是否保留上次筛选结果              |
| disabled                     | boolean  | -      | 是否禁用                                          |
| filterList                   | boolean  | -      | filter 过滤时是否支持使用逗号分隔查询多个匹配字段 |
| editorMode                   | string   | -      | 编辑器模式                                        |
| checkExpiredTag              | boolean  | -      | 选择了不存在的下拉项时为回显的 tag 添加过时标签   |
| defaultHide                  | boolean  | -      | 是否默认不展示                                    |

#### 3.4.15 SfRemoteSelect - 远程下拉

```vue
<SfRemoteSelect name="userId" label="用户" :callback="searchUsers" />
```

| 参数        | 类型     | 默认值 | 说明                       |
| ----------- | -------- | ------ | -------------------------- |
| name        | string   | -      | 字段名（必需）             |
| label       | string   | -      | 标签文本（必需）           |
| callback    | Function | -      | 获取下拉数据的函数（必需） |
| autoSearch  | boolean  | -      | 选择变更时是否发起列表查询 |
| clearable   | boolean  | true   | 选中内容是否可清除         |
| editor      | Object   | -      | 下拉列表编辑器             |
| allowCreate | boolean  | false  | 是否支持自动创建条目       |
| defaultHide | boolean  | -      | 是否默认不展示             |

#### 3.4.16 SfSelectV2 - 高性能下拉选择

```vue
<SfSelectV2 name="status" label="状态" url="/api/statuses" />
```

| 参数                         | 类型     | 默认值 | 说明                                              |
| ---------------------------- | -------- | ------ | ------------------------------------------------- |
| name                         | string   | -      | 字段名（必需）                                    |
| label                        | string   | -      | 标签文本（必需）                                  |
| url                          | string   | -      | 提供列表的 url                                    |
| transform                    | string   | -      | 变换提供列表的                                    |
| callback                     | Function | -      | 获取下拉数据的函数                                |
| callbackParams               | string[] | -      | 从查询条件中获取同名 key 作为 callback 参数       |
| excludes                     | number[] | -      | 排除特定 ID                                       |
| autoSearch                   | boolean  | -      | 选择变更时自动查询                                |
| clearable                    | boolean  | true   | 是否可清除                                        |
| editor                       | Object   | -      | 下拉列表编辑器                                    |
| editorIcon                   | Object   | -      | 编辑器图标                                        |
| multiple                     | boolean  | -      | 是否多选                                          |
| maxCollapseTags              | number   | 1      | 显示的 Tag 的最大数量                             |
| retainFilterWhenSelectChange | boolean  | -      | 选择项发生变化时是否保留上次筛选结果              |
| disabled                     | boolean  | -      | 是否禁用                                          |
| filterList                   | boolean  | -      | filter 过滤时是否支持使用逗号分隔查询多个匹配字段 |
| editorMode                   | string   | -      | 编辑器模式                                        |
| popperClass                  | string   | -      | 弹出内容的自定义类名                              |
| popperWidth                  | string   | -      | 下拉项宽度                                        |
| defaultHide                  | boolean  | -      | 是否默认不展示                                    |

#### 3.4.17 SfSelDaterange - 日期范围前置下拉

```vue
<SfSelDaterange :name="['type', 'startDate', 'endDate']" label="日期范围" />
```

| 参数        | 类型                     | 默认值        | 说明                                           |
| ----------- | ------------------------ | ------------- | ---------------------------------------------- |
| name        | [string, string, string] | -             | 字段名：下拉选中值、开始日期、结束日期（必需） |
| label       | string                   | -             | 标签文本（必需）                               |
| time        | boolean                  | true          | 是否包含时间选项                               |
| selectStyle | string                   | 'width: 90px' | 下拉组件样式                                   |
| defaultHide | boolean                  | -             | 是否默认隐藏                                   |

#### 3.4.18 SfSelMsel - 多选下拉前置单选下拉

```vue
<SfSelMselect :name="['type', 'statusList']" label="状态" url="/api/statuses" />
```

| 参数            | 类型             | 默认值         | 说明                                           |
| --------------- | ---------------- | -------------- | ---------------------------------------------- |
| name            | [string, string] | -              | 字段名：单选下拉选中值、多选下拉选中值（必需） |
| label           | string           | -              | 标签文本（必需）                               |
| url             | string           | -              | 获取多选下拉数据的 url                         |
| transform       | string           | -              | 获取多选下拉数据的数据源                       |
| callback        | Function         | -              | 获取多选下拉数据的函数                         |
| callbackParams  | string[]         | -              | 从查询条件中获取同名 key 作为 callback 参数    |
| excludes        | number[]         | -              | 排除多选下拉数据中的特定 ID                    |
| rawId           | boolean          | -              | 保持多选下拉 id 的原始类型                     |
| autoSearch      | boolean          | -              | 多选下拉变更时是否发起列表查询                 |
| double          | boolean          | -              | 双倍宽度                                       |
| maxCollapseTags | number           | 1              | 显示的 Tag 的最大数量                          |
| selectStyle     | string           | 'width: 120px' | 单选下拉组件样式                               |
| editor          | Object           | -              | 多选下拉列表编辑器                             |
| defaultHide     | boolean          | -              | 是否默认隐藏                                   |
| hideLabel       | boolean          | -              | 是否隐藏 label                                 |

#### 3.4.19 SfSelSel - 单选下拉前置单选下拉

```vue
<SfSelSel :name="['type1', 'type2']" label="类型" url="/api/types" />
```

| 参数           | 类型             | 默认值         | 说明                                             |
| -------------- | ---------------- | -------------- | ------------------------------------------------ |
| name           | [string, string] | -              | 字段名：前置下拉选中值、第二个下拉选中值（必需） |
| label          | string           | -              | 标签文本（必需）                                 |
| placeholder    | string           | -              | 下拉组件 placeholder                             |
| url            | string           | -              | 获取下拉数据的 url                               |
| transform      | string           | -              | 获取下拉数据的数据源                             |
| callback       | Function         | -              | 获取下拉数据的函数                               |
| callbackParams | string[]         | -              | 从查询条件中获取同名 key 作为 callback 参数      |
| excludes       | number[]         | -              | 排除下拉数据中的特定 ID                          |
| rawId          | boolean          | -              | 保持 id 的原始类型                               |
| double         | boolean          | -              | 组件双倍宽度                                     |
| selectStyle    | string           | 'width: 120px' | 前置下拉组件样式                                 |
| editor         | Object           | -              | 下拉列表编辑器                                   |
| defaultHide    | boolean          | -              | 是否默认不显示                                   |
| hideLabel      | boolean          | -              | 是否不显示 label                                 |

#### 3.4.20 SfSelText - 输入文本前置单选下拉

```vue
<SfSelText :name="['type', 'keyword']" label="关键词" />
```

| 参数             | 类型             | 默认值         | 说明                                         |
| ---------------- | ---------------- | -------------- | -------------------------------------------- |
| name             | [string, string] | -              | 字段名：单选下拉选中值、输入框文本值（必需） |
| label            | string           | -              | 标签文本（必需）                             |
| clearable        | boolean          | true           | 输入框是否可清除                             |
| num              | boolean          | -              | 输入框输入的值是否需转换为整数               |
| double           | boolean          | -              | 组件是否占两列宽度                           |
| persist          | boolean          | -              | 是否保存输入框查询过的值                     |
| history          | number           | 0              | 输入框查询历史信息保存最多条数               |
| help             | string           | -              | 帮助文字                                     |
| selectStyle      | string           | 'width: 120px' | 下拉组件样式                                 |
| placeholder      | string \| Object | ''             | 输入框描述文字                               |
| defaultHide      | boolean          | -              | 是否默认隐藏                                 |
| hideLabel        | boolean          | true           | 是否不展示 label 文案                        |
| defaultTextValue | string \| number | -              | 输入框默认值                                 |

#### 3.4.21 SfSelRadioField - 单选框前置单选下拉

```vue
<SfSelRadioField
  :name="['type', 'value']"
  label="类型"
  :radio-data="radioOptions"
/>
```

| 参数         | 类型             | 默认值         | 说明                                         |
| ------------ | ---------------- | -------------- | -------------------------------------------- |
| name         | [string, string] | -              | 字段名：单选下拉选中值、单选框选中值（必需） |
| label        | string           | -              | 标签文本（必需）                             |
| radioData    | IdLabelList      | -              | 单选框数据列表（必需）                       |
| double       | boolean          | -              | 组件是否占两列宽度                           |
| persist      | boolean          | -              | 是否保存输入框查询过的值                     |
| help         | string           | -              | 帮助文字                                     |
| selectStyle  | string           | 'width: 150px' | 下拉组件样式                                 |
| placeholder  | string \| Object | ''             | 输入框描述文字                               |
| defaultHide  | boolean          | -              | 是否默认隐藏                                 |
| defaultValue | [Value, Value]   | -              | 默认选中单选项的值                           |
| persistHook  | Function         | -              | 持久化钩子函数                               |

#### 3.4.22 SfSelRadioText - 单选框前置单选下拉（带文本输入）

```vue
<SfSelRadioText
  :name="['type', 'radio', 'text']"
  label="类型"
  :radio-data="radioOptions"
/>
```

| 参数        | 类型                     | 默认值         | 说明                                                       |
| ----------- | ------------------------ | -------------- | ---------------------------------------------------------- |
| name        | [string, string, string] | -              | 字段名：单选下拉选中值、单选框选中值、输入框文本值（必需） |
| label       | string                   | -              | 标签文本（必需）                                           |
| radioData   | IdLabelList              | -              | 单选框数据列表（必需）                                     |
| clearable   | boolean                  | true           | 输入框是否可清除                                           |
| num         | boolean                  | -              | 输入框输入的值是否需转换为数字                             |
| double      | boolean                  | -              | 组件是否占两列宽度                                         |
| persist     | boolean                  | -              | 是否保存输入框查询过的值                                   |
| history     | number                   | 0              | 输入框查询历史信息保存最多条数                             |
| help        | string                   | -              | 帮助文字                                                   |
| selectStyle | string                   | 'width: 150px' | 下拉组件样式                                               |
| placeholder | string \| Object         | ''             | 输入框描述文字                                             |
| defaultHide | boolean                  | -              | 是否默认隐藏                                               |

---

### 3.5 类型定义

#### 3.5.1 ISearchPanel

```typescript
type ISearchPanel = {
  search(): void; // 执行搜索
  setParams(params: PlainObject, autoSearch?: boolean): Promise<void>; // 设置参数
  reset(): void; // 重置参数并查询
  param(name?: string): any; // 获取参数值
};
```

**使用示例：**

```vue
<script setup lang="ts">
import * as easy from '@/components/easy';

const searchPanelRef = ref<easy.ISearchPanel>();

// 执行搜索
const handleSearch = () => {
  searchPanelRef.value?.search();
};

// 设置参数并自动搜索
const setDefaultParams = async () => {
  await searchPanelRef.value?.setParams({ status: 1, type: 'active' }, true);
};

// 重置搜索条件
const handleReset = () => {
  searchPanelRef.value?.reset();
};

// 获取当前查询参数
const getParams = () => {
  const status = searchPanelRef.value?.param('status');
  const allParams = searchPanelRef.value?.param();
  console.log('当前参数:', allParams);
};
</script>

<template>
  <SearchPanel ref="searchPanelRef" name="product-list" url="/api/products">
    <!-- ... -->
  </SearchPanel>
</template>
```

#### 3.5.2 ISearchTable

```typescript
type ISearchTable = {
  api(): GridApi<any>; // 获取 AG-Grid API
  data(): any[]; // 获取表格数据
  redraw(): void; // 重新渲染
  totalRows(): number; // 总行数
};
```

**使用示例：**

```vue
<script setup lang="ts">
import * as easy from '@/components/easy';

const searchTableRef = ref<easy.ISearchTable>();

// 获取选中行数据
const getSelectedRows = () => {
  const api = searchTableRef.value?.api();
  const selectedRows = api?.getSelectedRows();
  console.log('选中行:', selectedRows);
};

// 导出表格数据
const handleExport = () => {
  const data = searchTableRef.value?.data();
  console.log('表格数据:', data);
};

// 刷新表格
const refreshTable = () => {
  searchTableRef.value?.redraw();
};

// 显示总行数
const showTotal = () => {
  const total = searchTableRef.value?.totalRows();
  console.log('总行数:', total);
};
</script>

<template>
  <SearchTable
    ref="searchTableRef"
    url="/api/products"
    :column-defs="columns"
  />
</template>
```

---

## 4. 表格列定义

### 4.1 ColInfo 装饰器

使用 TypeScript 装饰器定义表格列。

**使用方式：**

```typescript
import * as easy from '@/components/easy';

class StockDetailClass {
  @easy.RowId()
  id = '';

  @easy.ColInfo('状态', { width: 100, transform: 'orderStatus' })
  status = '';

  @easy.ColInfo('数量', { width: 100, mode: 'numberEdit' })
  qty = 0;
}
```

**列配置选项：**

| 参数                  | 类型                    | 说明                                  |
| --------------------- | ----------------------- | ------------------------------------- |
| width                 | number                  | 列宽度                                |
| minWidth              | number                  | 最小宽度                              |
| maxWidth              | number                  | 最大宽度                              |
| pinned                | string                  | 固定列：'left' / 'right'              |
| sortable              | boolean                 | 是否可排序                            |
| resizable             | boolean                 | 是否可调整宽度                        |
| cellRenderer          | Component \| Function   | 自定义单元格渲染组件                  |
| cellRendererParams    | Object                  | 单元格渲染参数                        |
| headerComponent       | Component               | 自定义表头组件                        |
| headerComponentParams | Object                  | 表头参数                              |
| autoHeight            | boolean                 | 自动高度                              |
| transform             | string                  | Transform 转换器名                    |
| mode                  | string                  | 编辑框方式快捷定义                    |
| convert               | Function                | 转换函数                              |
| textAlign             | string                  | 文本对齐：'left' / 'right' / 'center' |
| headerTextAlignRight  | boolean                 | 表头文本居右                          |
| colGroup              | string                  | 分组表头名                            |
| hide                  | boolean \| Ref<boolean> | 动态控制列显示/隐藏                   |
| help                  | string \| Ref<string>   | 表头帮助                              |
| redstar               | boolean                 | 表头显示红星 \*                       |
| complexDef            | Object                  | 组合列配置                            |
| summary               | Function                | 汇总行函数                            |
| editValueChange       | Function                | 编辑值变化回调                        |
| forbidHide            | boolean                 | 禁止隐藏                              |

**mode 可选值：**

| 值           | 说明             | 对应组件      |
| ------------ | ---------------- | ------------- |
| textEdit     | 文本编辑         | CTextEdit     |
| numberEdit   | 数字编辑         | CNumberEdit   |
| image        | 图片显示         | CImageView    |
| remoteSelect | 远程下拉选择     | CRemoteSelect |
| select       | 下拉选择         | CSelect       |
| objSel       | 对象选择         | CObjSel       |
| selectV2     | 虚拟滚动下拉选择 | CSelectV2     |
| dateEdit     | 日期编辑         | CDate         |
| quickText    | 快速文本         | -             |

### 4.2 mode 组件参数用法

mode 组件的参数通过 `cellRendererParams` 传递。

```typescript
@easy.ColInfo('备注', {
  mode: 'textEdit',
  cellRendererParams: {
    maxlength: 200,
    placeholder: '请输入备注'
  }
})
remark = '';
```

#### 4.2.1 CTextEdit - 文本编辑框

```typescript
@easy.ColInfo('备注', {
  mode: 'textEdit',
  cellRendererParams: {
    maxlength: 200,
    placeholder: '请输入备注',
    trim: true
  }
})
remark = '';
```

| 参数          | 类型                          | 说明                            |
| ------------- | ----------------------------- | ------------------------------- |
| fieldName     | string                        | 字段名（默认使用 colDef.field） |
| disabled      | boolean \| string \| Function | 是否禁用                        |
| maxlength     | number                        | 输入文本最大长度                |
| showWordLimit | boolean                       | 是否显示统计字数                |
| type          | string                        | 文本框类型                      |
| autoSelect    | boolean                       | 点击自动选中文字                |
| thin          | boolean                       | 比较窄的模式                    |
| editByIcon    | boolean                       | 点击 icon 进入编辑模式          |
| trim          | boolean                       | 是否去除前后空格                |
| placeholder   | string                        | 占位符                          |

#### 4.2.2 CNumberEdit - 数字编辑框

```typescript
@easy.ColInfo('数量', {
  mode: 'numberEdit',
  cellRendererParams: {
    decimal: 2,
    elMin: 0,
    elMax: 9999,
    withButton: true
  }
})
qty = 0;
```

| 参数        | 类型                          | 说明                     |
| ----------- | ----------------------------- | ------------------------ |
| fieldName   | string                        | 字段名                   |
| decimal     | number \| Function            | 小数位数                 |
| formater    | Function                      | 自定义格式化数字方法     |
| disabled    | boolean \| string \| Function | 是否禁用                 |
| invalidText | string                        | NaN 时显示的字符串       |
| autoSelect  | boolean                       | 点击自动选中文字         |
| thin        | boolean                       | 比较窄的模式             |
| withButton  | boolean                       | 右侧按钮（上下箭头加减） |
| editByIcon  | boolean                       | 点击 icon 进入编辑模式   |
| elMax       | number \| Function            | 最大值                   |
| elMin       | number \| Function            | 最小值                   |
| elStep      | number                        | 步长                     |
| redTip      | boolean \| Function           | 当值为 0 时显示红色      |

#### 4.2.3 CSelect - 下拉选择

```typescript
@easy.ColInfo('状态', {
  mode: 'select',
  cellRendererParams: {
    transform: 'orderStatus',
    clearable: true
  }
})
status = '';
```

| 参数      | 类型                          | 说明                        |
| --------- | ----------------------------- | --------------------------- |
| fieldName | string                        | 字段名                      |
| disabled  | boolean \| string \| Function | 是否禁用                    |
| url       | string                        | 通过 url 接口提供数据源     |
| transform | string                        | 通过变换提供数据源          |
| callback  | Function                      | 通过回调函数提供数据源      |
| excludes  | number[]                      | 从数据源接口中排除特定的 ID |
| rawId     | boolean                       | 保持 id 原始类型            |
| clearable | boolean                       | 是否可清除                  |
| editor    | Object                        | 下拉列表编辑器              |

#### 4.2.4 CDate - 日期选择

```typescript
@easy.ColInfo('日期', {
  mode: 'dateEdit',
  cellRendererParams: {
    valueFormat: 'YYYY-MM-DD',
    format: 'YYYY-MM-DD'
  }
})
date = '';
```

| 参数        | 类型                          | 说明             |
| ----------- | ----------------------------- | ---------------- |
| fieldName   | string                        | 字段名           |
| disabled    | boolean \| string \| Function | 是否禁用         |
| autoSelect  | boolean                       | 点击自动选中文字 |
| thin        | boolean                       | 比较窄的模式     |
| valueFormat | string                        | 值格式化         |
| format      | string                        | 显示格式         |

#### 4.2.5 CObjSel - 对象选择

```typescript
@easy.ColInfo('货位', {
  mode: 'objSel',
  cellRendererParams: {
    textField: 'locationName',
    callback: async (params) => {
      const result = await easy.showDialog(SelectLocation, {});
      return result; // 返回 { id, label } 格式
    }
  }
})
locationId = '';
```

| 参数      | 类型                          | 说明                             |
| --------- | ----------------------------- | -------------------------------- |
| disabled  | boolean \| string \| Function | 是否禁用                         |
| callback  | Function                      | 选择回调，返回选中的对象（必需） |
| textField | string                        | 显示的文字字段（必需）           |
| editable  | boolean                       | 输入框是否可输入                 |

#### 4.2.6 CRemoteSelect - 远程下拉选择

```typescript
@easy.ColInfo('货位', {
  mode: 'remoteSelect',
  cellRendererParams: {
    placeholder: '请输入货位名称搜索',
    callback: async (query, params) => {
      const res = await api.searchLocations(query);
      return res.data; // 返回 IdLabelList 格式
    }
  }
})
locationId = '';
```

| 参数        | 类型                          | 说明                 |
| ----------- | ----------------------------- | -------------------- |
| fieldName   | string                        | 字段名               |
| disabled    | boolean \| string \| Function | 是否禁用             |
| callback    | Function                      | 远程查询回调（必需） |
| textField   | string                        | 显示的文字字段       |
| editor      | Object                        | 下拉列表编辑器       |
| placeholder | string                        | 占位符               |

#### 4.2.7 CSelectV2 - 虚拟下拉选择（支持多选）

```typescript
@easy.ColInfo('标签', {
  mode: 'selectV2',
  cellRendererParams: {
    multiple: true,
    transform: 'tags'
  }
})
tagIds = [];
```

| 参数              | 类型                          | 说明                         |
| ----------------- | ----------------------------- | ---------------------------- |
| fieldName         | string                        | 字段名                       |
| disabled          | boolean \| string \| Function | 是否禁用                     |
| url               | string                        | 通过 url 接口提供数据源      |
| transform         | string                        | 通过变换提供数据源           |
| callback          | Function                      | 通过回调函数提供数据源       |
| excludes          | number[]                      | 从数据源接口中排除特定的 ID  |
| rawId             | boolean                       | 保持 id 原始类型             |
| clearable         | boolean                       | 是否可清除                   |
| editor            | Object                        | 下拉列表编辑器               |
| popperClass       | string                        | 下拉弹出层类名               |
| editorMode        | string                        | 编辑模式                     |
| multiple          | boolean                       | 是否多选                     |
| placeholder       | string                        | 占位符                       |
| popperWidth       | string                        | 下拉项宽度                   |
| disabledOptionIds | Function                      | 将下拉项的某些值置为不可选择 |

#### 4.2.8 CImageView - 图片显示

```typescript
@easy.ColInfo('图片', {
  mode: 'image',
  cellRendererParams: {
    preview: true
  }
})
imageUrl = '';
```

| 参数          | 类型                          | 说明                            |
| ------------- | ----------------------------- | ------------------------------- |
| fieldName     | string                        | 字段名（默认使用 colDef.field） |
| disabled      | boolean \| string \| Function | 是否禁用                        |
| maxlength     | number                        | 输入文本最大长度                |
| showWordLimit | boolean                       | 是否显示统计字数                |
| type          | string                        | 文本框类型                      |
| autoSelect    | boolean                       | 点击自动选中文字                |
| thin          | boolean                       | 比较窄的模式                    |
| editByIcon    | boolean                       | 点击 icon 进入编辑模式          |
| trim          | boolean                       | 是否去除前后空格                |
| placeholder   | string                        | 占位符                          |

使用 columnHeaderPrefix/Suffix/Label/Below 函数自定义表头。

```typescript
// columnHeaderPrefix - 表头前缀 slot
easy.columnHeaderPrefix(OrderItemClass, 'qty')
  .jsx(() => () => <span class="required">*</span>);

// columnHeaderSuffix - 表头后缀 slot
easy.columnHeaderSuffix(OrderItemClass, 'qty')
  .jsx(() => () => <span class="hint">(件)</span>);

// columnHeaderLabel - 表头文本后 slot
easy.columnHeaderLabel(OrderItemClass, 'qty')
  .jsx((params) => () => <b>{params.displayName}</b>);

// columnHeaderBelow - 表头下方 slot
easy.columnHeaderBelow(OrderItemClass, 'qty')
  .jsx(() => () => <div class="sub-header">子标题</div>);
```

### 4.3 自定义表头

使用 columnHeaderPrefix/Suffix/Label/Below 函数自定义表头。

```typescript
// columnHeaderPrefix - 表头前缀 slot
easy.columnHeaderPrefix(OrderItemClass, 'qty')
  .jsx(() => () => <span class="required"></span>);

// columnHeaderSuffix - 表头后缀 slot
easy.columnHeaderSuffix(OrderItemClass, 'qty')
  .jsx(() => () => <span class="hint">(件)</span>);

// columnHeaderLabel - 表头文本后 slot
easy.columnHeaderLabel(OrderItemClass, 'qty')
  .jsx((params) => () => <b>{params.displayName}</b>);

// columnHeaderBelow - 表头下方 slot
easy.columnHeaderBelow(OrderItemClass, 'qty')
  .jsx(() => () => <div class="sub-header">子标题</div>);
```

### 4.4 自定义单元格渲染

### 4.5 columnRenderer

使用 columnRenderer 进行 JSX 自定义渲染。

```typescript
easy.columnRenderer(OrderItemClass, 'vOrderItemList')
  .jsx((params) => {
    return () => <GoodsListCell params={params} />;
  }, {
    deps: ['id', 'name'],
    complexDef: {
      spuName: '货品名称',
      skuNo: { label: '商家编码', show: false }
    }
  });
```

---

### 4.6 格式化函数

用于在 ColInfo 中格式化单元格显示值。

```typescript
@easy.ColInfo('金额', {
  width: 120,
  formatter: 'rmbf'
})
amount = 0;
```

| 函数      | 说明           | 示例                |
| --------- | -------------- | ------------------- |
| intf      | 整数格式化     | 1234.56 → 1,235     |
| decf      | 小数格式化     | .formatter('decf')  |
| datetimef | 日期时间格式化 | 2024-01-15 10:30:00 |
| rmbf      | 人民币格式化   | 1234.56 → ¥1,234.56 |
| yesnof    | 是/否格式化    | true → 是           |

## 5. 表单场景

### 5.1 EasyForm

表单容器组件。

**使用方式：**

```vue
<EasyForm
  ref="formRef"
  name="stockUp-receiving-page"
  :model="formValues"
  :object-id="objectId"
  fetch-url="/erp/api/main/wms/tob/stockUp/queryStockUpDetail"
  @loaded="formLoaded"
>
  <FiHiddenParam name="id" :value="stockUpId" />
  <FormItems wider="true">
    <FiInput name="name" label="名称" />
  </FormItems>
  <FormTable name="orderItemList" :column-defs="stockUpOrderItemClass" />
  <FormButtons>
    <ElButton @click="handleCancel">取消</ElButton>
    <FormSubmitButton :handle="handleSave">保存</FormSubmitButton>
  </FormButtons>
</EasyForm>
```

**Props：**

| 参数       | 类型         | 说明                       |
| ---------- | ------------ | -------------------------- |
| name       | string       | 表单标识（必需，全局唯一） |
| model      | Object       | v-model 对象               |
| fetchUrl   | string       | 获取初始数据地址           |
| saveUrl    | string       | 更新 URL                   |
| objectId   | FormObjectId | 更新记录的 ID              |
| labelWidth | number       | 标签宽度                   |
| rules      | FormRules    | 验证规则                   |

**Expose 方法：** validate(), submit(hook), reset()

### 5.2 FormItems

表单项网格容器。

**Props：**

| 参数  | 类型    | 说明         |
| ----- | ------- | ------------ |
| wider | boolean | 使用较宽宽度 |

### 5.3 FormTable

表单内嵌表格组件。

**Props：**

| 参数       | 类型     | 说明             |
| ---------- | -------- | ---------------- |
| name       | string   | 表格名称（必需） |
| columnDefs | Class    | 列定义类（必需） |
| validate   | Function | 验证函数         |

**Expose 方法：** api()

### 5.4 FormButtons

表单按钮容器。

```vue
<FormButtons>
  <ElButton @click="handleCancel">取消</ElButton>
  <FormSubmitButton :handle="handleSave">保存</FormSubmitButton>
</FormButtons>
```

---

### 5.5 表单项组件

#### 5.5.1 FiInput - 文本输入

```vue
<FiInput name="name" label="名称" />
```

| 参数            | 类型    | 默认值 | 说明                           |
| --------------- | ------- | ------ | ------------------------------ |
| name            | string  | -      | post 参数名（必需）            |
| label           | string  | -      | 表单项名（必需）               |
| defaultValue    | string  | -      | 默认值                         |
| decimal         | number  | -      | 小数位数（0 表示整数）         |
| double          | boolean | -      | 是否使用双倍宽度               |
| help            | string  | -      | 帮助信息                       |
| clearable       | boolean | true   | 是否可清除                     |
| immediately     | boolean | -      | 是否在输入时立即触发值转换逻辑 |
| allowLineBreaks | boolean | false  | 是否允许换行                   |
| min             | number  | -      | 最小值                         |
| max             | number  | -      | 最大值                         |

#### 5.5.2 FiInputNumber - 数字输入

```vue
<FiInputNumber name="qty" label="数量" :min="0" />
```

| 参数         | 类型    | 默认值           | 说明                           |
| ------------ | ------- | ---------------- | ------------------------------ |
| name         | string  | -                | post 参数名（必需）            |
| label        | string  | -                | 表单项名（必需）               |
| defaultValue | string  | -                | 默认值                         |
| decimal      | number  | -                | 小数位数                       |
| double       | boolean | -                | 是否使用双倍宽度               |
| help         | string  | -                | 帮助信息                       |
| min          | number  | MIN_INPUT_NUMBER | 数值最小值                     |
| max          | number  | MAX_INPUT_NUMBER | 数值最大值                     |
| clearable    | boolean | true             | 是否可清除                     |
| immediately  | boolean | -                | 是否在输入时立即触发值转换逻辑 |

#### 5.5.3 FiSelect - 下拉选择

```vue
<FiSelect name="status" label="状态" url="/api/statuses" />
```

| 参数            | 类型     | 默认值 | 说明                               |
| --------------- | -------- | ------ | ---------------------------------- |
| name            | string   | -      | post 参数名（必需）                |
| label           | string   | -      | 表单项名（必需）                   |
| defaultValue    | number   | -      | 默认值                             |
| url             | string   | -      | 获取下拉数据 URL（最低优先级）     |
| transform       | string   | -      | 获取下拉数据的数据源（最高优先级） |
| callback        | Function | -      | 获取下拉数据函数                   |
| callbackParams  | string[] | -      | callback 参数名列表                |
| excludes        | number[] | -      | 排除特定 ID                        |
| rawId           | boolean  | -      | 保持 ID 类型不变                   |
| zeroToUndefined | boolean  | -      | 选中值为 0 时不发送该字段值        |
| editor          | Object   | -      | 下拉列表编辑器                     |
| changeCheck     | Function | -      | 值变化前校验                       |
| persist         | boolean  | -      | 是否保存上一次的记录               |
| double          | boolean  | -      | 双倍宽度                           |
| help            | string   | -      | 帮助说明                           |
| clearable       | boolean  | true   | 是否可清除                         |
| filterMethod    | Function | -      | 过滤函数                           |
| hasFilter       | boolean  | -      | 是否自定义过滤                     |
| editorMode      | string   | -      | 编辑模式                           |

#### 5.5.4 FiDateTime - 日期时间选择

```vue
<FiDateTime name="createTime" label="创建时间" default-value="now" />
```

| 参数         | 类型    | 默认值 | 说明                 |
| ------------ | ------- | ------ | -------------------- |
| name         | string  | -      | post 参数名（必需）  |
| label        | string  | -      | 表单项名（必需）     |
| defaultValue | string  | -      | 默认值（支持 'now'） |
| time         | boolean | true   | 是否显示时间选择器   |
| double       | boolean | -      | 是否双倍宽度         |
| help         | string  | -      | 帮助信息             |
| clearable    | boolean | true   | 是否可清除           |

#### 5.5.5 FiDateTimeRange - 日期时间范围

```vue
<FiDateTimeRange name="timeRange" label="时间范围" />
```

| 参数         | 类型             | 默认值 | 说明                     |
| ------------ | ---------------- | ------ | ------------------------ |
| name         | string           | -      | post 参数名（必需）      |
| label        | string           | -      | 表单项名（必需）         |
| defaultValue | [string, string] | -      | 默认值数组（支持 'now'） |
| time         | boolean          | true   | 是否显示时间选择器       |
| double       | boolean          | -      | 是否双倍宽度             |
| help         | string           | -      | 帮助信息                 |
| clearable    | boolean          | true   | 是否可清除               |

#### 5.5.6 FiObjSel - 对象选择器

```vue
<FiObjSel
  :name="['goodsSkuId', 'goodsSkuName']"
  label="货品选择"
  :callback="selectGoodsSku"
/>
```

| 参数        | 类型                       | 默认值 | 说明                                      |
| ----------- | -------------------------- | ------ | ----------------------------------------- |
| name        | string \| [string, string] | -      | post 参数名或 [valueKey, textKey]（必需） |
| label       | string                     | -      | 表单项名（必需）                          |
| buttonText  | string                     | -      | 按钮文字                                  |
| btnDisabled | boolean                    | -      | 是否禁用按钮                              |
| callback    | Function                   | -      | 按钮句柄函数，返回 Promise（必需）        |
| double      | boolean                    | -      | 双倍宽度                                  |
| help        | string                     | -      | 帮助说明                                  |

#### 5.5.7 FiHiddenParam - 隐藏参数

```vue
<FiHiddenParam name="id" :value="stockUpId" />
```

| 参数  | 类型    | 说明                |
| ----- | ------- | ------------------- |
| name  | string  | post 参数名（必需） |
| value | unknown | post 参数值（必需） |

#### 5.5.8 FiTime - 时间选择

```vue
<FiTime name="startTime" label="开始时间" />
```

| 参数         | 类型    | 默认值 | 说明                |
| ------------ | ------- | ------ | ------------------- |
| name         | string  | -      | post 参数名（必需） |
| label        | string  | -      | 表单项名（必需）    |
| defaultValue | string  | -      | 默认值              |
| help         | string  | -      | 帮助说明            |
| clearable    | boolean | true   | 是否可清除          |
| double       | boolean | -      | 双倍宽度            |

#### 5.5.9 FiTimeSelect - 时间下拉选择器

```vue
<FiTimeSelect name="time" label="时间" />
```

| 参数         | 类型    | 默认值 | 说明                |
| ------------ | ------- | ------ | ------------------- |
| name         | string  | -      | post 参数名（必需） |
| label        | string  | -      | 表单项名（必需）    |
| defaultValue | string  | -      | 默认值              |
| help         | string  | -      | 帮助说明            |
| clearable    | boolean | true   | 是否可清除          |

#### 5.5.10 FiSwitch - 开关

```vue
<FiSwitch name="enabled" label="是否启用" />
```

| 参数         | 类型              | 默认值 | 说明                                                 |
| ------------ | ----------------- | ------ | ---------------------------------------------------- |
| name         | string            | -      | post 参数名（必需）                                  |
| label        | string            | -      | 表单项名（必需）                                     |
| defaultValue | boolean \| number | false  | 默认值                                               |
| numberFormat | boolean           | -      | 是否设置选中时的值为数字类型（选中为 1，非选中为 0） |
| persist      | boolean           | -      | 是否保存上一次的记录                                 |
| help         | string            | -      | 帮助信息                                             |

#### 5.5.11 FiCheckbox - 多选框

```vue
<FiCheckbox name="agree" label="同意协议" />
```

| 参数         | 类型              | 默认值 | 说明                                                 |
| ------------ | ----------------- | ------ | ---------------------------------------------------- |
| name         | string            | -      | post 参数名（必需）                                  |
| label        | string            | -      | 表单项中文名称（必需）                               |
| defaultValue | boolean \| number | false  | 默认值                                               |
| numberFormat | boolean           | -      | 是否设置选中时的值为数字类型（选中为 1，非选中为 0） |
| persist      | boolean           | -      | 是否保存上一次的记录                                 |
| help         | string            | -      | 帮助信息                                             |

#### 5.5.12 FiRadioGroup - 单选框组

```vue
<FiRadioGroup name="type" label="类型" />
```

| 参数         | 类型    | 默认值 | 说明                |
| ------------ | ------- | ------ | ------------------- |
| name         | string  | -      | post 参数名（必需） |
| label        | string  | -      | 表单项名（必需）    |
| defaultValue | string  | -      | 默认值              |
| double       | boolean | -      | 双倍宽度            |
| vertical     | boolean | -      | 是否垂直摆放        |
| help         | string  | -      | 帮助说明            |

#### 5.5.13 FiCascader - 级联选择

```vue
<FiCascader
  :name="['province', 'city']"
  label="地区"
  :callback="fetchRegions"
/>
```

| 参数                     | 类型          | 默认值 | 说明                                   |
| ------------------------ | ------------- | ------ | -------------------------------------- |
| name                     | string[]      | -      | post 参数名（必需）                    |
| label                    | string        | -      | 表单项中文名称（必需）                 |
| props                    | CascaderProps | -      | 级联属性，同 element-plus              |
| callback                 | Function      | -      | 通过回调函数提供数据源                 |
| callbackParams           | string[]      | -      | 回调函数的参数名                       |
| placeholder              | string        | -      | 文本框描述文字                         |
| showAllLevels            | boolean       | true   | 输入框中是否显示选中值的完整路径       |
| rawId                    | boolean       | -      | 是否保持原始 id 类型                   |
| zeroToUndefined          | boolean       | -      | 当选中值为 0 时是否转换为 undefined    |
| double                   | boolean       | -      | 组件是否双倍宽度                       |
| help                     | string        | -      | 帮助信息                               |
| useDeepPath              | boolean       | -      | 是否只返回最具代表性的值               |
| clearable                | boolean       | true   | 是否可清除                             |
| disabled                 | boolean       | false  | 是否禁用                               |
| popperClass              | string        | ''     | 弹出内容的自定义类名                   |
| useVirtualList           | boolean       | -      | 是否使用延迟渲染                       |
| clearWhenValueOutOptions | boolean       | -      | 当选中的值不在下拉项中时是否清空当前值 |
| notcompressMultipleValue | boolean       | false  | 多选情况下在修改级联项时不压缩值       |
| showSelectButton         | boolean       | -      | 是否展示全选/反选按钮                  |

#### 5.5.14 FiMselect - 多选下拉

```vue
<FiMselect name="statusList" label="状态" url="/api/statuses" />
```

| 参数                         | 类型                 | 默认值 | 说明                                            |
| ---------------------------- | -------------------- | ------ | ----------------------------------------------- |
| name                         | string               | -      | post 参数名（必需）                             |
| label                        | string               | -      | 表单项名（必需）                                |
| defaultValue                 | (number \| string)[] | []     | 默认值                                          |
| url                          | string               | -      | 获取下拉数据的 url                              |
| transform                    | string               | -      | 获取下拉数据的数据源                            |
| callback                     | Function             | -      | 获取下拉数据的函数                              |
| callbackParams               | string[]             | -      | 从 form model 中获取同名 key 作为 callback 参数 |
| excludes                     | (number \| string)[] | -      | 排除下拉数据中的特定 ID                         |
| rawId                        | boolean              | -      | 保持 id 类型不变                                |
| editor                       | Object               | -      | 下拉列表编辑器                                  |
| double                       | boolean              | -      | 双倍宽度                                        |
| help                         | string               | -      | 帮助信息                                        |
| clearable                    | boolean              | true   | 输入是否可清除                                  |
| collapseTags                 | boolean              | true   | 多选时是否将选中值按文字的形式展示              |
| retainFilterWhenSelectChange | boolean              | false  | 选择项发生变化时是否保留上次筛选结果            |
| filterMethod                 | Function             | -      | 过滤函数                                        |
| hasFilter                    | boolean              | -      | 是否自定义过滤                                  |
| editorMode                   | string               | -      | 编辑器模式                                      |
| multipleSelectFilter         | string               | -      | 是否需要搜索框                                  |
| checkExpiredTag              | boolean              | -      | 选择了不存在的下拉项时为回显的 tag 添加过时标签 |

#### 5.5.15 FiRemoteSelect - 远程下拉

```vue
<FiRemoteSelect
  name="userId"
  label="用户"
  text-field="userName"
  :callback="searchUsers"
/>
```

| 参数            | 类型     | 默认值 | 说明                                |
| --------------- | -------- | ------ | ----------------------------------- |
| name            | string   | -      | post 参数名（必需）                 |
| label           | string   | -      | 表单项名（必需）                    |
| textField       | string   | -      | 回显的文字字段（必需）              |
| callback        | Function | -      | 通过回调函数提供数据源（必需）      |
| rawId           | boolean  | -      | 保持 id 类型不变                    |
| editor          | Object   | -      | 下拉列表编辑器                      |
| zeroIsUndefined | boolean  | -      | 是否当选择值为 0 时不向后端发送数据 |
| persist         | boolean  | -      | 是否保存上一次的记录                |
| double          | boolean  | -      | 组件是否双倍宽度                    |
| help            | string   | -      | 帮助说明                            |
| clearable       | boolean  | true   | 是否可清除                          |

#### 5.5.16 FiSelectV2 - 高性能下拉选择

```vue
<FiSelectV2 name="status" label="状态" url="/api/statuses" />
```

| 参数                         | 类型                 | 默认值 | 说明                                            |
| ---------------------------- | -------------------- | ------ | ----------------------------------------------- |
| name                         | string               | -      | post 参数名（必需）                             |
| label                        | string               | -      | 表单项名（必需）                                |
| defaultValue                 | (number \| string)[] | -      | 默认值                                          |
| url                          | string               | -      | 获取下拉数据的 url                              |
| transform                    | string               | -      | 获取下拉数据的数据源                            |
| callback                     | Function             | -      | 获取下拉数据的函数                              |
| callbackParams               | string[]             | -      | 从 form model 中获取同名 key 作为 callback 参数 |
| excludes                     | (number \| string)[] | -      | 排除下拉数据中的特定 ID                         |
| rawId                        | boolean              | -      | 保持 id 类型不变                                |
| editor                       | Object               | -      | 下拉列表编辑器                                  |
| double                       | boolean              | -      | 双倍宽度                                        |
| help                         | string               | -      | 帮助信息                                        |
| clearable                    | boolean              | true   | 输入是否可清除                                  |
| collapseTags                 | boolean              | true   | 多选时是否将选中值按文字的形式展示              |
| retainFilterWhenSelectChange | boolean              | false  | 选择项发生变化时是否保留上次筛选结果            |
| filterMethod                 | Function             | -      | 过滤函数                                        |
| hasFilter                    | boolean              | -      | 是否自定义过滤                                  |
| popperClass                  | string               | -      | 弹出内容的自定义类名                            |
| multiple                     | boolean              | -      | 是否多选                                        |
| maxCollapseTags              | boolean              | -      | 显示的 Tag 的最大数量                           |
| disabled                     | boolean              | -      | 是否禁用                                        |
| editorMode                   | string               | -      | 编辑器模式                                      |
| placeholder                  | string               | -      | 占位符                                          |
| popperWidth                  | string               | -      | 下拉项宽度                                      |
| disabledOptionIds            | (number \| string)[] | -      | 将下拉项的某些值置为不可选择                    |
| noOptionsFun                 | Function             | -      | 下拉数据为空时触发函数                          |
| multipleSelectFilter         | string               | -      | 是否需要搜索框                                  |

#### 5.5.17 FiInputList - 文本输入（列表输入）

```vue
<FiInputList name="orderNoList" label="订单号" :max-count="500" />
```

| 参数             | 类型     | 默认值 | 说明                                |
| ---------------- | -------- | ------ | ----------------------------------- |
| name             | string   | -      | post 参数名（必需）                 |
| label            | string   | -      | 表单项名（必需）                    |
| defaultValue     | string   | -      | 默认值                              |
| double           | boolean  | -      | 组件是否使用双倍宽度                |
| help             | string   | -      | 帮助信息                            |
| clearable        | boolean  | true   | 是否可清除                          |
| disabled         | boolean  | -      | 禁止按钮点击                        |
| popupPlaceholder | string   | -      | 点击...弹出 textarea 的 Placeholder |
| popupRows        | number   | 5      | 点击...弹出 textarea 的行数         |
| maxCount         | number   | 500    | 文本切割为数组后的长度校验          |
| textToArray      | Function | -      | 自定义输入文本转换为数组方法        |

#### 5.5.18 FiInputPop - 文本输入（弹窗输入）

```vue
<FiInputPop name="content" label="内容" />
```

| 参数              | 类型    | 默认值             | 说明                                |
| ----------------- | ------- | ------------------ | ----------------------------------- |
| name              | string  | -                  | post 参数名（必需）                 |
| label             | string  | -                  | 表单项名（必需）                    |
| defaultValue      | string  | -                  | 默认值                              |
| double            | boolean | -                  | 组件是否使用双倍宽度                |
| help              | string  | -                  | 帮助信息                            |
| clearable         | boolean | true               | 是否可清除                          |
| disabled          | boolean | -                  | 禁止按钮点击                        |
| disabledInput     | boolean | false              | 用于控制输入框的禁用状态            |
| popupPlaceholder  | string  | -                  | 点击...弹出 textarea 的 Placeholder |
| popupRows         | number  | 5                  | 点击...弹出 textarea 的行数         |
| maxTextLength     | number  | 500                | 最大文本长度                        |
| immediately       | boolean | -                  | 是否立即生效                        |
| popType           | string  | 'popover'          | 弹窗类型：'dialog' / 'popover'      |
| popComponent      | any     | TextareaInputPopup | 弹窗组件                            |
| popProps          | Object  | -                  | 弹窗属性                            |
| popComponentProps | Object  | -                  | 弹窗组件属性                        |

#### 5.5.19 FiDateTimeMemory - 日期时间选择（拆分版）

```vue
<FiDateTimeMemory name="createTime" label="创建时间" />
```

| 参数         | 类型    | 默认值 | 说明                                              |
| ------------ | ------- | ------ | ------------------------------------------------- |
| name         | string  | -      | post 参数名（必需）                               |
| label        | string  | -      | 表单项名（必需）                                  |
| double       | boolean | -      | 组件是否双倍宽度                                  |
| help         | string  | -      | 帮助信息                                          |
| clearable    | boolean | true   | 是否可清除                                        |
| time         | boolean | false  | 是否包含时间选择                                  |
| defaultValue | string  | -      | 外部传入的日期时间值（格式：YYYY-MM-DD HH:mm:ss） |

#### 5.5.20 FiComment - 文本描述

```vue
<FiComment label="提示" message="这是一条提示信息" />
```

| 参数    | 类型    | 默认值 | 说明             |
| ------- | ------- | ------ | ---------------- |
| label   | string  | -      | 中文名称（必需） |
| message | string  | -      | 描述文案（必需） |
| border  | boolean | -      | 是否显示 border  |

#### 5.5.21 FiTree - 树形选择

```vue
<FiTree
  :name="['orgId']"
  label="组织"
  :callback="fetchOrgTree"
  :cascader-props="{ multiple: true }"
/>
```

| 参数           | 类型     | 默认值 | 说明                             |
| -------------- | -------- | ------ | -------------------------------- |
| name           | string[] | -      | post 参数名（必需）              |
| label          | string   | -      | 表单项名（必需）                 |
| noLabel        | boolean  | -      | 是否无标签                       |
| doubleWidth    | boolean  | -      | 是否双倍宽度                     |
| placeholder    | string   | -      | 占位符（必需）                   |
| callback       | Function | -      | 获取树形数据的回调函数（必需）   |
| cascaderProps  | Object   | -      | 级联属性配置（必需）             |
| useMaxWidth    | boolean  | -      | 是否使用最大宽度                 |
| rawId          | boolean  | -      | 保持原始 id 类型                 |
| showAllLevels  | boolean  | -      | 输入框中是否显示选中值的完整路径 |
| toBottomSelect | boolean  | -      | 当选中父节点时子节点全部选中     |

---

### 5.6 类型定义

#### 5.6.1 IEasyForm

```typescript
type IEasyForm = {
  validate(): Promise<boolean>; // 验证表单
  submit(hook?: FormSubmitParams): Promise<any>; // 提交表单
  reset(): void; // 重置表单
};
```

**使用示例：**

```vue
<script setup lang="ts">
import * as easy from '@/components/easy';

const formRef = ref<easy.IEasyForm>();

// 手动验证表单
const handleValidate = async () => {
  const isValid = await formRef.value?.validate();
  if (isValid) {
    console.log('表单验证通过');
  }
};

// 手动提交表单
const handleSubmit = async () => {
  await formRef.value?.submit({
    before: (data) => {
      console.log('提交前:', data);
      return true;
    },
    after: (result) => {
      console.log('提交成功:', result);
    }
  });
};

// 重置表单
const handleReset = () => {
  formRef.value?.reset();
};
</script>

<template>
  <EasyForm ref="formRef" name="product-form">
    <!-- 表单内容 -->
  </EasyForm>

  <el-button @click="handleValidate">验证</el-button>
  <el-button @click="handleSubmit">提交</el-button>
  <el-button @click="handleReset">重置</el-button>
</template>
```

#### 5.6.2 PopupCtx

```typescript
interface PopupCtx<T> {
  done: (result?: T) => void; // 关闭弹窗并返回结果
  popupMode: 'dialog' | 'drawer' | 'popover'; // 弹窗类型
}
```

**使用示例：**

```vue
<!-- 产品选择弹窗组件 -->
<script setup lang="ts">
import * as easy from '@/components/easy';

interface Product {
  id: number;
  name: string;
  price: number;
}

const props = defineProps<{
  popupCtx?: easy.PopupCtx<Product>;
}>();

const popup = easy.usePopup(props);

// 选择产品并返回
const handleSelect = (product: Product) => {
  popup.done(product); // 关闭弹窗并返回选中的产品
};

// 取消选择
const handleCancel = () => {
  popup.done(); // 关闭弹窗，不返回结果
};
</script>

<template>
  <div>
    <div
      v-for="product in products"
      :key="product.id"
      @click="handleSelect(product)"
    >
      {{ product.name }} - ¥{{ product.price }}
    </div>
    <el-button @click="handleCancel">取消</el-button>
  </div>
</template>

<!-- 调用方 -->
<script setup lang="ts">
import ProductSelect from './ProductSelect.vue';

const selectProduct = async () => {
  const product = await easy.showDialog(
    ProductSelect,
    {},
    {
      title: '选择产品'
    }
  );

  if (product) {
    console.log('选中的产品:', product);
  }
};
</script>
```

### 5.7 表单验证工具

#### validator

同步表单验证工具。

```typescript
const rules = {
  name: [
    {
      ...easy.validator((value) => {
        if (!value) return '请输入名称';
        if (value.length < 3) return '名称至少3个字符';
      })
    }
  ],
  code: [
    {
      ...easy.validator((value) => {
        if (!/^[A-Z]+$/.test(value)) return '编码只能包含大写字母';
      })
    }
  ]
};
```

#### asyncValidator

异步表单验证工具。

```typescript
const rules = {
  code: [
    {
      ...easy.asyncValidator(async (value) => {
        const exists = await api.checkCodeExists(value);
        if (exists) return '编码已存在';
      })
    }
  ]
};
```

---

## 6. 操作按钮

### 6.1 CmdBar / TableCmdBar

命令栏容器组件。

```vue
<TableCmdBar :handles="handles">
  <cmd-menu primary index="add" label="新增" />
  <cmd-menu index="export" label="导出" icon="Download" />
</TableCmdBar>
```

### 6.2 CmdMenu

命令按钮组件。

| 参数         | 类型    | 说明                   |
| ------------ | ------- | ---------------------- |
| index        | string  | 唯一标识（必需）       |
| label        | string  | 按钮文字（必需）       |
| icon         | string  | 图标名                 |
| require      | string  | 权限控制标识           |
| primary      | boolean | 主要按钮样式           |
| text         | boolean | 文本样式               |
| link         | boolean | 链接样式               |
| disabled     | boolean | 禁用                   |
| default-hide | boolean | 默认隐藏在"更多操作"中 |

### 6.3 CmdMenuItem

菜单项组件，作为 cmd-menu 的子组件，是菜单的最终叶子节点。

**使用方式：**

```vue
<cmd-menu index="more" label="更多">
  <CmdMenuItem index="save" label="保存" :icon="SaveIcon" require="permission:save" />
  <CmdMenuItem index="delete" label="删除" :icon="DeleteIcon" help="删除选中数据" />
</cmd-menu>
```

**Props：**

| 参数    | 类型      | 说明                             |
| ------- | --------- | -------------------------------- |
| index   | string    | 操作按钮唯一 key（必需）         |
| label   | string    | 操作按钮名称（必需）             |
| text    | string    | 当按钮置顶后在主按钮显示的文案   |
| icon    | Component | 按钮图标                         |
| require | string    | 权限 code                        |
| info    | string    | 帮助描述文字，在"列表配置"中显示 |
| help    | string    | tooltip 帮助（不填使用 info）    |
| tip     | string    | tooltip 帮助（优先级低于 help）  |
| detail  | boolean   | 在 tooltip 中显示"详见"按钮      |

### 6.4 TableCmdHandles

表格操作处理类。

```typescript
const handles = new easy.TableCmdHandles<RowClass>('multiple', '请先选择行');

handles.$('add').handle = async (api, rows) => {
  // 新增逻辑
};

handles.$('export').handle = async (api, rows) => {
  // 导出逻辑
};
```

---

## 7. 杂项

### 7.1 布局组件

#### 7.1.1 EasySplit / EasySplitArea

分割面板组件。

```vue
<EasySplit name="main-split" :init-sizes="[30, 70]">
  <EasySplitArea name="left" :min-size="20">左侧</EasySplitArea>
  <EasySplitArea name="right">右侧</EasySplitArea>
</EasySplit>
```

#### 7.1.2 EasyTabs / EasyTabPane

标签页组件。

```vue
<EasyTabs name="order-tabs">
  <EasyTabPane name="basic" label="基本信息">内容</EasyTabPane>
</EasyTabs>
```

### 7.2 EasyIcon 图标组件

SVG 图标组件。

**使用方式：**

```vue
<template>
  <!-- 方式一：直接使用组件 -->
  <EasyIcon name="edit" prefix="icon" fill="#333" @click="handleClick" />

  <!-- 方式二：函数式创建 -->
  <EditIcon />
</template>

<script setup>
import { EasyIcon, easyIcon } from '@/components/easy/common/EasyIcon';

// 创建一个编辑图标组件
const EditIcon = easyIcon('edit', { prefix: 'icon', fill: '#327DE7' });
</script>
```

**Props：**

| 参数   | 类型   | 默认值 | 说明             |
| ------ | ------ | ------ | ---------------- |
| name   | string | -      | 图标名称（必需） |
| prefix | string | 'icon' | 图标前缀         |
| fill   | string | -      | 填充颜色         |

**Events：**

| 事件  | 说明     |
| ----- | -------- |
| click | 点击事件 |

### 7.3 Transform 转换器

用于将 ID 转换为显示文本，统一管理下拉选项数据源。

**注册方式：**

```typescript
import * as easy from '@/components/easy';

// 方式一：静态数据
easy.registerTransform('@terminateStatus', {
  [0]: '启用',
  [1]: '禁用'
});

// 方式二：API URL
easy.registerTransform(
  '@warehouse',
  '/main/oms/warehouse/queryByTenantConfig',
  {
    id: 'warehouseCoding',
    label: 'warehouseName',
    rawId: true
  }
);

// 方式三：异步函数
easy.registerTransform('@shop', async () => {
  const list = await queryAuthSopList();
  return list; // 返回 IdLabelList 格式
});

// 方式四：配合 DataSource
const tradeAuxValueDs = easy.transformProviderToDataSource(
  async () => {
    const res = await get(
      '/erp/api/main/oms/tradeOrderQuery/queryTradeOrderValueList'
    );
    return easy.assertRestResponse(res)!;
  },
  { global: true, lazy: true }
);

easy.registerTransform(
  '@tradeLabel',
  easy.convertTransformDataSource(tradeAuxValueDs, (cfg) => {
    return cfg?.tradeLabelList?.map((e) => ({
      id: e.code,
      label: e.name
    }));
  }),
  { rawId: true }
);
```

**registerTransform 参数：**

| 参数    | 类型                         | 说明                    |
| ------- | ---------------------------- | ----------------------- |
| name    | string                       | 转换器名称（以 @ 开头） |
| source  | Object \| string \| Function | 数据源                  |
| options | Object                       | 配置选项                |

**source 类型：**

| 类型     | 说明                                        |
| -------- | ------------------------------------------- |
| Object   | 静态数据，如 `{ [1]: '启用', [2]: '禁用' }` |
| string   | API URL，自动请求获取数据                   |
| Function | 异步函数，返回 IdLabelList                  |

**options 配置：**

| 参数   | 类型    | 说明                         |
| ------ | ------- | ---------------------------- |
| id     | string  | ID 字段名（默认 'id'）       |
| label  | string  | Label 字段名（默认 'label'） |
| method | string  | HTTP 方法（默认 'post'）     |
| rawId  | boolean | 保持 ID 原始类型             |
| body   | Object  | POST 请求体                  |

**在组件中使用：**

```typescript
// ColInfo 中使用
@easy.ColInfo('状态', { transform: '@terminateStatus' })
status = 0;

// SfSelect 中使用
<SfSelect name="status" label="状态" transform="@terminateStatus"/>

// FiSelect 中使用
<FiSelect name="status" label="状态" transform="@terminateStatus"/>
```

### 7.4 API 装饰器

类似 Java Swagger 注解的 API 定义方式。

**装饰器：**

```typescript
import {
  RequestMapping,
  PostMapping,
  GetMapping,
  ApiOperation,
  apiInstance
} from '@/components/easy/common/openapi';

@RequestMapping('/main/base/kvconfig')
class TenantApi {
  @PostMapping({ value: '/getBatchConfig', name: '批量读取配置' })
  @ApiOperation({ value: '批量读取配置', httpMethod: 'POST' })
  getBatchConfigApi(query: { codeList: string[] }): Promise<any[]> {
    throw '';
  }

  @GetMapping('/getConfig')
  getConfigApi(code: string): Promise<any> {
    throw '';
  }
}

// 创建 API 实例
const api = apiInstance(TenantApi);

// 调用 API
const result = await api.getBatchConfigApi({
  codeList: ['itemMatchingMethodSw', 'autoCreateOrderSw']
});
```

**装饰器说明：**

| 装饰器          | 说明                        |
| --------------- | --------------------------- |
| @RequestMapping | 通用请求映射，可指定 method |
| @PostMapping    | POST 请求                   |
| @GetMapping     | GET 请求                    |
| @ApiOperation   | API 注释（仅文档作用）      |

**参数：**

| 参数   | 类型   | 说明      |
| ------ | ------ | --------- |
| value  | string | URL 路径  |
| method | string | HTTP 方法 |
| name   | string | 注释名称  |

### 7.5 租户存储

```typescript
import tenantLocalStorage from '@/components/easy/core/TenantLocalStorage';
import tenantSessionStorage from '@/components/easy/core/TenantSessionStorage';

tenantLocalStorage.setItem('key', 'value');
tenantLocalStorage.getItem('key');
tenantLocalStorage.removeItem('key');

tenantSessionStorage.setItem('key', 'value');
tenantSessionStorage.getItem('key');
```

### 7.6 错误类型

```typescript
throw new easy.IgnoreError(); // 忽略错误，不显示提示
throw new easy.TipError('提示'); // Toast 提示
throw new easy.AlertError('错误'); // 弹窗警告
```

### 7.7 EasyHook 扩展

EasyHook 是 Easy 组件库的插件，提供全局配置和扩展点。

**注册方式：**

```typescript
// main.ts
import EasyHook from '@/components/easy/core/Plugin';

app.use(EasyHook, {
  tenantProvider: () => ({ tenantId: 'xxx', userId: 'yyy' }),
  canAccess: (permission) => checkPermission(permission),
  remotePersistApi: '/api/persist',
  beaconApi: '/api/beacon'
});
```

**扩展点说明：**

| 参数                   | 类型                | 说明                                          |
| ---------------------- | ------------------- | --------------------------------------------- |
| tenantProvider         | Function            | 租户上下文提供者，返回 `{ tenantId, userId }` |
| apiProtocol            | string \| Object    | API 协议转换层：'erp2' / 'erpy'               |
| remotePersistApi       | string \| Object    | 布局远程持久化 API                            |
| loadDefaultConfigApi   | string \| Object    | 加载默认配置 API                              |
| beaconApi              | string \| Function  | 埋点统计 API                                  |
| canAccess              | Function            | 权限判断函数，参数为权限标识，返回 boolean    |
| canEditSharedShortcuts | boolean \| Function | 可编辑共享快捷筛选                            |
| canCheckShortcutsNum   | boolean \| Function | 可查看快捷筛选数量                            |
| refreshShortcutsNum    | Function            | 刷新快捷筛选数量                              |
| agHeaderContextMenu    | Object              | AG-Grid 表头菜单扩展                          |
| imageRewrite           | Function            | 图片 URL 重写函数                             |
| uiTheme                | string \| Object    | UI 主题控制                                   |
| translationHandle      | Function            | 多语言翻译函数                                |

**使用示例：**

```typescript
// 1. 租户上下文
app.use(EasyHook, {
  tenantProvider: () => {
    const user = getCurrentUser();
    return {
      tenantId: user.tenantId,
      userId: user.userId
    };
  }
});

// 2. 权限控制
app.use(EasyHook, {
  canAccess: (permission: string) => {
    const userPermissions = store.getters.permissions;
    return userPermissions.includes(permission);
  }
});

// 3. 布局持久化
app.use(EasyHook, {
  remotePersistApi: {
    save: async (key: string, value: any) => {
      await axios.post('/api/layout/save', { key, value });
    },
    load: async (key: string) => {
      const res = await axios.get('/api/layout/load', { params: { key } });
      return res.data;
    }
  }
});

// 4. 埋点统计
app.use(EasyHook, {
  beaconApi: async (event: string, data: any) => {
    await axios.post('/api/beacon', { event, data, timestamp: Date.now() });
  }
});

// 5. 图片 URL 重写
app.use(EasyHook, {
  imageRewrite: (url: string | undefined | null) => {
    if (!url) return undefined;
    if (url.startsWith('http')) return url;
    return `${CDN_URL}${url}`;
  }
});

// 6. 完整配置
app.use(EasyHook, {
  tenantProvider: () => ({ tenantId: 'xxx', userId: 'yyy' }),
  canAccess: (permission) => checkPermission(permission),
  remotePersistApi: '/api/persist',
  loadDefaultConfigApi: '/api/config',
  beaconApi: '/api/beacon',
  canEditSharedShortcuts: () => hasEditPermission(),
  canCheckShortcutsNum: () => hasViewPermission(),
  refreshShortcutsNum: async () => {
    return await fetchShortcutsCount();
  },
  imageRewrite: (url) => (url ? `${CDN_URL}${url}` : undefined),
  uiTheme: 'light',
  translationHandle: (key: string, params?: any) => {
    return i18n.t(key, params);
  }
});
```
