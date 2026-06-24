<template>
  <EasyForm ref="formRef" name="warehouse-form" :model="formData" :rules="rules" label-width="100px">
    <FormItems>
      <fi-input name="warehouseCode" label="仓库编码" :maxlength="50" required />
      <fi-input name="warehouseName" label="仓库名称" :maxlength="100" required />
      <fi-select name="warehouseType" label="仓库类型" required>
        <el-option label="普通仓库" :value="0"></el-option>
        <el-option label="档口仓库" :value="1"></el-option>
        <el-option label="分销仓库" :value="2"></el-option>
      </fi-select>
      <fi-select name="status" label="状态" required>
        <el-option label="使用中" :value="0"></el-option>
        <el-option label="停用" :value="1"></el-option>
      </fi-select>
      <fi-input name="contactName" label="联系人" :maxlength="50" />
      <fi-input name="contactMobile" label="手机号" :maxlength="20" />
      <fi-input name="province" label="省" :maxlength="50" />
      <fi-input name="city" label="市" :maxlength="50" />
      <fi-input name="district" label="区" :maxlength="50" />
      <fi-input name="address" label="详细地址" :maxlength="200" />
      <fi-input name="remark" label="备注" type="textarea" :maxlength="500" />
    </FormItems>

    <!--
      【知识点：表格操作工具栏 TableCmdBar】
      cmd-menu 定义工具栏上的操作按钮。
      index 是按钮标识，label 是显示文字。
    -->
    <TableCmdBar :handles="handles">
      <cmd-menu index="addWorker" label="添加作业人员(行)" text></cmd-menu>
      <cmd-menu index="addWorkerDialog" label="添加作业人员(弹窗)" text></cmd-menu>
      <cmd-menu index="deleteWorker" label="删除选中行" text></cmd-menu>
    </TableCmdBar>

    <!--
      【知识点：内嵌可编辑表格 FormTable】
      FormTable 是内部封装的表格组件，支持行内编辑。
      :column-defs 绑定列定义（由 WorkerClass 的装饰器定义）
      row-selection="multiple" 允许选中多行
      配合 TableCmdBar 实现对表格数据的增删改操作。
    -->
    <FormTable
      ref="formTableRef"
      name="workers"
      :column-defs="WorkerClass"
      :row-height="60"
      row-selection="multiple"
    />
  </EasyForm>
</template>

<script lang="ts" setup>
import * as easy from '@/components/easy';
import { reactive, ref } from 'vue';
import { serverApi } from '@/api/server';
// 【知识点：类型导入（import type）】
// type 关键字表示只导入类型声明，编译后会被移除，不会产生运行时代码
// WarehouseVO: 仓库数据类型的接口定义
// WarehouseWorkerVO: 作业人员数据类型的接口定义
import type { WarehouseVO, WarehouseWorkerVO } from '@openapi/server/models';
// 从当前目录的 WorkerClass.ts 导入列定义类和工具函数
// 使用相对路径 ./ 表示当前目录
import { WorkerClass, calcTotalSalary } from './WorkerClass';
import WorkerSelect from './WorkerSelect.vue';
// 【知识点：lodash-es 工具函数库】
// lodash 提供了大量操作数组、对象、集合的实用函数。
// 这里用到的两个函数：
// - remove(array, predicate)：按条件移除数组元素，并返回被移除的元素（见下面 deleteWorker 处理函数）
// - pull(array, value)：移除数组中等于某个值的所有元素（当前未使用，导入作为学习参考）
// 文档：https://www.lodashjs.com/
import { pull, remove } from 'lodash-es';

const props = defineProps<{
  mode: 'create' | 'edit';
  data?: WarehouseVO;
  popupCtx?: easy.PopupCtx<boolean>;
}>();

// usePopup：内部封装的弹窗逻辑工具，提供 resultDef（确定按钮回调）、done（关闭弹窗）等功能
const popup = easy.usePopup(props);

// ref：Vue 3 的响应式引用，用于获取子组件实例
// <IEasyForm> 是泛型参数，指明 formRef 绑定的组件类型
// 文档：https://cn.vuejs.org/api/reactivity-core.html#ref
const formRef = ref<easy.IEasyForm>();
const formTableRef = ref<easy.IFormTable>();

const formData = reactive({
  warehouseCode: '',
  warehouseName: '',
  warehouseType: 0,
  status: 0,
  contactName: '',
  contactMobile: '',
  province: '',
  city: '',
  district: '',
  address: '',
  remark: '',
  // 【知识点：数组类型注解 as】
  // as WarehouseWorkerVO[] 是 TypeScript 的类型断言
  // 告诉 TypeScript 这个数组的每个元素都是 WarehouseWorkerVO 类型
  // 文档：https://www.typescriptlang.org/docs/handbook/2/everyday-types.html#type-assertions
  workers: [] as WarehouseWorkerVO[]
});

const rules: easy.FormRules = {
  warehouseCode: [{ required: true, message: '请输入仓库编码', trigger: 'blur' }],
  warehouseName: [{ required: true, message: '请输入仓库名称', trigger: 'blur' }],
  warehouseType: [{ required: true, message: '请选择仓库类型', trigger: 'change' }],
  status: [{ required: true, message: '请选择状态', trigger: 'change' }],
  // 【知识点：嵌套字段校验 'workers.workerNo'】
  // 使用点号语法 'workers.workerNo' 校验数组嵌套对象的字段
  // workers 是数组，这条规则会校验数组中每一项的 workerNo 字段
  'workers.workerNo': [{ required: true, message: '工号不能为空', trigger: 'change' }],
  'workers.workerName': [{ required: true, message: '姓名不能为空', trigger: 'change' }],
  // 【知识点：自定义校验器 validator】
  // 当内置校验规则（required、min/max 等）不够用时，
  // 可以用 validator 写自定义校验函数。
  // callback(new Error('提示信息')) 表示校验失败；
  // callback() 无参数表示校验通过。
  'workers.age': [
    {
      validator: (rule: any, value: any, callback: any) => {
        if (value !== null && value !== undefined && (value < 18 || value > 60)) {
          callback(new Error('年龄必须在 18-60 岁之间'));
          return;
        }
        callback();
      },
      trigger: 'blur'
    }
  ]
};

// TableCmdHandles：操作按钮的事件管理器
// handles.$('addWorker') 获取 index 为 'addWorker' 的按钮
// .handle = () => { ... } 绑定点击处理函数
const handles = new easy.TableCmdHandles();

// 添加作业人员：在表格中插入一行空数据
handles.$('addWorker').handle = () => {
  // ?. 可选链操作符：formTableRef.value 可能为 undefined，直接返回
  const tableApi = formTableRef.value?.api();
  if (!tableApi) return;

  // 【知识点：负数临时 ID】
  // 用负数作为新增行的临时 ID，数据库已有记录的 ID 都是正数，
  // 正负号区分"未保存"和"已保存"的记录，保证不会 ID 冲突。
  // 服务端提交时看到负数 ID，会用雪花算法重新生成正式 ID 插入数据库。
  const rowId = -Date.now();
  const newRow = {
    id: String(rowId),
    workerNo: '',
    workerName: '',
    age: undefined,
    hireDate: undefined,
    baseSalary: undefined,
    performanceSalary: undefined,
    totalSalary: undefined
  };

  // applyTransaction：AG Grid 的事务更新接口
  // { add: [...] } 表示向表格添加行
  // 文档：https://www.ag-grid.com/javascript-data-grid/data-transaction/
  tableApi.applyTransaction({ add: [newRow] });

  // 同时更新响应式数据 formData.workers
  // push 是数组的末尾添加方法
  formData.workers.push(newRow);
};



handles.$('addWorkerDialog').handle = async () => {

  const tableApi = formTableRef.value?.api();
  if (!tableApi) return;

  const result = await easy.showDialog(
      WorkerSelect,
      {},
      {
        title: '选择作业人员',
        size: '80%',
        defaultFooter: true,
      }
  )

  const newRowSet: WorkerClass[] = [];
  for (let worker of result) {
    const newRow: WorkerClass = new WorkerClass()
    newRow.id = worker.id;
    newRow.workerNo = worker.workerNo;
    newRow.workerName = worker.workerName;
    newRow.age = worker.age;
    newRow.hireDate = worker.hireDate;
    newRow.baseSalary = worker.baseSalary;
    newRow.performanceSalary = worker.performanceSalary;
    newRow.totalSalary = worker.totalSalary;
    newRowSet.push(newRow)
  }

  console.log("newRowSet ",newRowSet)

  tableApi.applyTransaction({ add: newRowSet });

  formData.workers.push(...newRowSet);
  
};

// 删除选中的作业人员行
handles.$('deleteWorker').handle = () => {
  const tableApi = formTableRef.value?.api();
  if (!tableApi) return;

  // getSelectedRows() 获取表格中当前选中的所有行数据
  const selectedRows = tableApi.getSelectedRows();
  if (selectedRows.length === 0) {
    easy.notifyWarning('请先选择要删除的行');
    return;
  }

  // applyTransaction({ remove: [...] }) 从表格中删除行
  tableApi.applyTransaction({ remove: selectedRows });

  // 从 formData.workers 中也同步删除选中的项
  // extract：从对象数组中提取指定字段值组成新数组
  const selectedIds = easy.extract(selectedRows, 'id');
  // remove：lodash 方法，按条件移除数组元素
  remove(formData.workers, w => selectedIds.includes(w.id));
};

if (props.mode === 'edit' && props.data) {
  Object.assign(formData, {
    warehouseCode: props.data.warehouseCode || '',
    warehouseName: props.data.warehouseName || '',
    warehouseType: props.data.warehouseType ?? 0,
    status: props.data.status ?? 0,
    contactName: props.data.contactName || '',
    contactMobile: props.data.contactMobile || '',
    province: props.data.province || '',
    city: props.data.city || '',
    district: props.data.district || '',
    address: props.data.address || '',
    remark: props.data.remark || '',
    // 【知识点：数组的 map 方法 + 展开运算符 ...】
    // map 遍历数组的每个元素，返回一个新数组
    // ...w 是展开运算符，将 w 的所有属性展开到新对象中
    // 文档 - map：https://developer.mozilla.org/zh-CN/docs/Web/JavaScript/Reference/Global_Objects/Array/map
    // 文档 - 展开运算符：https://developer.mozilla.org/zh-CN/docs/Web/JavaScript/Reference/Operators/Spread_syntax
    workers: (props.data.workers || []).map((w: any) => ({
      ...w,
      totalSalary: calcTotalSalary(w.baseSalary, w.performanceSalary)
    }))
  });
}

// 【知识点：async/await 异步函数】
// async 声明该函数是异步的，内部可以使用 await 等待异步操作完成
// await formRef.value?.validate() 等待表单校验结果
// 文档：https://developer.mozilla.org/zh-CN/docs/Web/JavaScript/Reference/Statements/async_function
popup.resultDef(async () => {
  await formRef.value?.validate();

  if (props.mode === 'create') {
    await serverApi.createWarehouse(formData);
  } else {
    await serverApi.updateWarehouse({ ...formData, id: props.data!.id });
  }
  popup.done(true);
});
</script>