<!--
  setting/warehouse/index.vue —— 仓库管理页面
  
  这个页面演示了：
  1. 搜索面板（SearchPanel）+ 搜索条件组件
  2. 表格组件（SearchTable）展示数据
  3. 操作按钮：新建 / 编辑 / 删除 / 查看日志
-->
<template>
  <!--
    EasyPage：内部封装的页面容器组件，提供统一的页面布局
    SearchPanel：搜索面板容器，包含搜索条件、表格、操作按钮
  -->
  <EasyPage>
    <SearchPanel ref="searchPanel" name="warehouse-basic">
      <!--
        SearchCondition：搜索条件区域
        sf-input / sf-select：内部封装的搜索表单组件
        name 属性对应后端的查询参数字段名
      -->
      <SearchCondition no-setting no-shortcut>
        <sf-input name="warehouseName" label="仓库名称" />
        <sf-select name="warehouseType" label="仓库类型" clearable>
          <el-option label="普通仓库" :value="0"></el-option>
          <el-option label="档口仓库" :value="1"></el-option>
          <el-option label="分销仓库" :value="2"></el-option>
        </sf-select>
        <sf-select name="status" label="状态" clearable>
          <el-option label="使用中" :value="0"></el-option>
          <el-option label="停用" :value="1"></el-option>
        </sf-select>
        <sf-input name="contactName" label="联系人" />
        <sf-input name="contactMobile" label="手机号" />
      </SearchCondition>

      <!--
        TableCmdBar：表格操作工具栏
        cmd-menu：操作按钮，index 是按钮标识，primary 表示主要按钮（蓝色）
      -->
      <TableCmdBar :handles="handles">
        <cmd-menu index="create" label="新建仓库" primary></cmd-menu>
      </TableCmdBar>

      <!--
        SearchTable：数据表格组件
        url：后端分页查询接口
        column-defs：列定义（由 WarehouseClass 的装饰器定义）
        pagination：启用分页
        free-select-text：允许自由选中文字
      -->
      <SearchTable
        url="/api/setting/warehouse/page"
        :column-defs="WarehouseClass"
        :row-height="50"
        row-selection="multiple"
        free-select-text
        no-rows-message="暂无数据"
        pagination
        row-multi-select-with-click
      />
    </SearchPanel>
  </EasyPage>
</template>

<!--
  【知识点：lang="tsx"】
  tsx 表示在 <script> 中可以使用 JSX/TSX 语法
  TSX 是 TypeScript + JSX，可以在 JS 中直接写类似 HTML 的标签
  这在需要动态渲染复杂模板时很有用
-->
<script lang="tsx" setup>
import * as easy from '@/components/easy';
import { ColInfo } from '@/components/easy';
import { ref } from 'vue';
import WarehouseForm from './WarehouseForm.vue';
import WarehouseLogDrawer from './WarehouseLogDrawer.vue';
import { serverApi } from '@/api/server';
import type { WarehouseVO } from '@openapi/server/models';

// ref：Vue 3 的响应式引用，用于获取子组件实例
// 文档：https://cn.vuejs.org/api/reactivity-core.html#ref
const searchPanel = ref<easy.ISearchPanel>();

// =============================================
// 【知识点：装饰器 + 类定义表格列】
// WarehouseClass 是一个定义了表格每一列的类
// @ColInfo 是自定义装饰器，用来描述列的标题、宽度、格式化逻辑
// 文档 - 装饰器：https://www.typescriptlang.org/docs/handbook/decorators.html
// =============================================
class WarehouseClass {
  // @easy.RowId() 标记 id 字段为行标识
  @easy.RowId()
  id = '';

  @ColInfo('仓库编码', { width: 120 })
  warehouseCode = '';

  @ColInfo('仓库名称', { width: 150 })
  warehouseName = '';

  // convert：自定义格式化函数，将数字转换为对应的文字显示
  @ColInfo('仓库类型', {
    width: 100,
    convert: (params: any) => {
      const map: Record<number, string> = { 0: '普通仓库', 1: '档口仓库', 2: '分销仓库' };
      return map[params.value] ?? '-';
    }
  })
  warehouseType = 0;

  @ColInfo('联系人', {
    width: 100,
    convert: (params: any) => params.value || '-'
  })
  contactName = '';

  @ColInfo('手机号', {
    width: 130,
    convert: (params: any) => params.value || '-'
  })
  contactMobile = '';

  // 地址由多个字段拼接而成
  @ColInfo('地址', {
    width: 200,
    convert: (params: any) => {
      const data = params.data;
      const parts = [data.province, data.city, data.district, data.address].filter(Boolean);
      return parts.length > 0 ? parts.join('') : '-';
    }
  })
  vAddress = '';
  province = '';
  city = '';
  district = '';
  address = '';

  @ColInfo('状态', {
    width: 80,
    convert: (params: any) => {
      return params.data.status === 0 ? '使用中' : '停用';
    }
  })
  status = 0;

  // 【知识点：对象数组 + 可选链 ?.】
  // workers 是数组，每项是一个 WorkerClass 对象
  // ?. 是可选链操作符，避免访问 undefined 的属性时报错
  // ?? 是空值合并操作符，左侧为 null/undefined 时取右侧默认值
  // 模板字符串 `...${}...` 可以在字符串中嵌入表达式
  // 文档：https://developer.mozilla.org/zh-CN/docs/Web/JavaScript/Reference/Operators/Optional_chaining
  @ColInfo('作业人员', {
    width: 120,
    convert: (params: any) => {
      const count = params.data.workers?.length ?? 0;
      return `作业人员: ${count}人`;
    }
  })
  vWorkers = '';
  // 注意：workers 不是表格列，是数据字段，用于存储子对象数组
  // 这里只定义属性名以匹配后端接口返回的数据结构
  workers: any[] = [];

  @ColInfo('备注', {
    width: 150,
    flex: 1,
    convert: (params: any) => params.value || '-'
  })
  remark = '';

  @ColInfo('操作', { pinned: 'right', width: 200 })
  vOperate = '';

  sort = 0;
}

// =============================================
// 操作按钮定义（handle 在下面单独定义）
// =============================================
const handles = new easy.TableCmdHandles<WarehouseClass>();

// 新建仓库：打开弹窗，成功后刷新表格
handles.$('create').handle = async () => {
  const result = await easy.showDrawer(
    WarehouseForm,
    { mode: 'create' },
    { title: '新建仓库', size: '60%', defaultFooter: true }
  );
  if (result) {
    searchPanel.value?.search(); // 重新搜索刷新数据
  }
};

// 编辑：打开编辑弹窗，传入已有数据
const handleEdit = async (row: WarehouseVO) => {
  const { data } = await serverApi.getWarehouse({ id: row.id! });
  const result = await easy.showDrawer(
    WarehouseForm,
    { mode: 'edit', data: data.data },
    { title: '编辑仓库', size: '60%', defaultFooter: true }
  );
  if (result) {
    searchPanel.value?.search();
  }
};

/*
 * 删除：先弹确认框，再调接口删除，最后刷新表格
 * try/catch：JavaScript 错误处理语法
 * 文档：https://developer.mozilla.org/zh-CN/docs/Web/JavaScript/Reference/Statements/try...catch
 */
const handleDelete = async (row: WarehouseVO) => {
  try {
    await easy.confirm('确定删除该仓库吗？');
    await serverApi.deleteWarehouse({ id: row.id! });
    searchPanel.value?.search();
  } catch (e: any) {
    // 用户取消弹窗时什么都不做
  }
};

// 查看日志：打开抽屉面板
const handleViewLog = async (row: WarehouseVO) => {
  await easy.showDrawer(
    WarehouseLogDrawer,
    { warehouseId: row.id! },
    { title: `仓库日志 - ${row.warehouseName}`, size: '30%', closeOnClickModal: true }
  );
};

/*
 * 【知识点：TSX 渲染函数】
 * columnRenderer 用于自定义列内容的渲染
 * 这里使用 JSX 语法动态渲染"编辑/删除/日志"三个按钮
 * 学习 JSX：https://www.typescriptlang.org/docs/handbook/jsx.html
 */
easy.columnRenderer(WarehouseClass, 'vOperate').jsx((param) => {
  const data = param.data!;
  return () => (
    <div>
      <el-button type="primary" link size="small" onClick={() => handleEdit(data)}>
        编辑
      </el-button>
      <el-button type="danger" link size="small" onClick={() => handleDelete(data)}>
        删除
      </el-button>
      <el-button type="info" link size="small" onClick={() => handleViewLog(data)}>
        日志
      </el-button>
    </div>
  );
});
</script>
