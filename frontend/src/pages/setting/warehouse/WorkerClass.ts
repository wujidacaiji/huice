// ============================================================
// WorkerClass.ts —— 作业人员 表格列定义
//
// 【知识点：TypeScript 类 + 装饰器（Decorator）】
// 用"类 + 装饰器"的方式定义表格的列结构。
// @ColInfo 是自定义装饰器，用来描述列的标题、宽度、编辑方式等。
// 装饰器是 TypeScript 的实验特性，以 @ 开头，可以附加到类/属性/方法上。
// 文档：https://www.typescriptlang.org/docs/handbook/decorators.html
//
// 【知识点：ES Module（模块）】
// export 导出类/函数，其他文件可以用 import 引入。
// 这是 JavaScript 的模块化标准。
// 文档：https://developer.mozilla.org/zh-CN/docs/Web/JavaScript/Guide/Modules
// ============================================================

import Big from 'big.js';
import * as easy from '@/components/easy';

// 从 easy 中解构出常用的装饰器和工具函数
// 解构赋值：从对象中提取属性，赋值给同名变量
// 文档：https://developer.mozilla.org/zh-CN/docs/Web/JavaScript/Reference/Operators/Destructuring_assignment
const { RowId, ColInfo, FormParam } = easy;

// -------------------------------------------------------
// WorkerClass：定义作业人员子表的每一列
//
// 每个属性对应表格的一列：
// - 属性名 = 字段名（对应后端数据字段）
// - @ColInfo('标题', { 配置 }) 定义列标题和显示方式
// - @FormParam() 标记该字段为表单参数，提交时会被包含
// -------------------------------------------------------
export class WorkerClass {
  // @RowId() 标记 id 字段为行的唯一标识（AG Grid 需要）
  @RowId()
  id = '';

  // mode: 'textEdit' 表示该列可编辑（文本输入框）
  // redstar: true 表示该列为必填，显示红色星号
  @ColInfo('工号', { width: 120, mode: 'textEdit', redstar: true })
  @FormParam()
  workerNo = '';

  @ColInfo('姓名', { width: 120, mode: 'textEdit', redstar: true })
  @FormParam()
  workerName = '';

  // mode: 'numberEdit' 表示数字输入框
  // TypeScript 中 ? 表示该属性可能为 undefined（可选属性）
  // 文档：https://www.typescriptlang.org/docs/handbook/2/everyday-types.html#optional-properties
  @ColInfo('年龄', {
    width: 80,
    mode: 'numberEdit'
  })
  @FormParam()
  age?: number;

  // mode: 'dateEdit' 表示日期选择器
  // cellRenderer: 'agDateStringCellRenderer' 指定内置的日期渲染格式
  @ColInfo('入职日期', {
    width: 140,
    mode: 'dateEdit',
    cellRenderer: 'agDateStringCellRenderer'
  })
  @FormParam()
  hireDate = '';

  // editValueChange：编辑值变化时的回调函数
  // 当基本工资变化时，自动重新计算总计工资
  // cellRenderer: 'agNumberCellRenderer' 数字格式化渲染（保留小数位）
  @ColInfo('基本工资', {
    width: 120,
    mode: 'numberEdit',
    editValueChange: baseSalaryChange,
    cellRenderer: 'agNumberCellRenderer',
    cellRendererParams: {
      decimal: 2
    }
  })
  @FormParam()
  baseSalary?: string;

  @ColInfo('绩效工资', {
    width: 120,
    mode: 'numberEdit',
    editValueChange: performanceSalaryChange,
    cellRenderer: 'agNumberCellRenderer',
    cellRendererParams: {
      decimal: 2
    }
  })
  @FormParam()
  performanceSalary?: string;

  // 总计工资为只读列（没有 mode 属性，不可编辑）
  // 由基本工资 + 绩效工资自动计算得出
  @ColInfo('总计工资', {
    width: 120,
    cellRenderer: 'agNumberCellRenderer',
    cellRendererParams: {
      decimal: 2
    }
  })
  totalSalary: string = '0.00';
}

export class WorkerSelectClass {
  // @RowId() 标记 id 字段为行的唯一标识（AG Grid 需要）
  @RowId()
  id = '';

  @ColInfo('工号', { width: 120})
  workerNo = '';

  @ColInfo('姓名', { width: 120})
  workerName = '';

  @ColInfo('年龄', {
    width: 80,
  })
  age?: number;

  @ColInfo('入职日期', {
    width: 140,
  })
  hireDate = '';


  @ColInfo('基本工资', {
    width: 120,
  })
  baseSalary?: string;

  @ColInfo('绩效工资', {
    width: 120,
  })
  performanceSalary?: string;


  @ColInfo('总计工资', {
    width: 120,
  })
  totalSalary: string = '0.00';
}

// -------------------------------------------------------
// calcTotalSalary —— 计算工资合计
//
// 【知识点：TypeScript 函数类型注解】
// (baseSalary: number | undefined, ...): string 表示：
//   参数的类型是 number 或 undefined，返回值是 string
// | 表示"联合类型"（Union Type），可以是几种类型之一
// 文档：https://www.typescriptlang.org/docs/handbook/2/everyday-types.html#union-types
//
// 【知识点：big.js 高精度计算】
// JavaScript 的浮点数计算有精度问题（0.1 + 0.2 !== 0.3），
// big.js 可以避免此类问题，适合金额计算。
// -------------------------------------------------------
export function calcTotalSalary(baseSalary: number | undefined, performanceSalary: number | undefined): string {
  // Big() 创建高精度数字，.plus() 做加法，.toFixed(2) 保留两位小数
  return new Big(baseSalary || 0).plus(performanceSalary || 0).toFixed(2);
}

// 基本工资变化时：重新计算总计工资
// params.data 是当前行的数据对象（引用传递，修改会同步到表格）
function baseSalaryChange(params: easy.ICellRendererParams, newValue: number | null) {
  const baseSalary = newValue || 0;
  const performanceSalary = params.data.performanceSalary || 0;
  params.data.baseSalary = newValue;
  params.data.totalSalary = calcTotalSalary(baseSalary, performanceSalary);
}

// 绩效工资变化时：重新计算总计工资，并调用 setData 通知表格更新
function performanceSalaryChange(params: easy.ICellRendererParams, newValue: number | null) {
  const baseSalary = params.data.baseSalary || 0;
  const performanceSalary = newValue || 0;
  params.data.performanceSalary = newValue;
  params.data.totalSalary = calcTotalSalary(baseSalary, performanceSalary);
  // setData 触发 AG Grid 的行数据更新，确保界面刷新
  params.node.setData(params.data);
}

