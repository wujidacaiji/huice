# 学员开发任务

参考项目现有 `warehouse`（仓库管理）模块，完成下列前后端功能。

---

## 前置准备

1. 创建个人数据库，数据库名为 **姓名全拼**（如 `zhangsan`）。
2. 在自己的数据库中建表，单品表名为 `goods_sku`。

---

## 任务1：单品管理 / 单表增删查改

### 页面功能
- 列表页：支持按 **单品名称** 和 **商家编码** 搜索。  
- 功能：新建规格  编辑规格(行内或者按钮) 批量停用 批量启用

### 数据要求
- 字段至少包含：**名称、商家编码、状态  采购价  供货商**  
- **商家编码**需满足：未填写时系统生成，生成规则自定义，保证唯一即可；新增时校验唯一性；允许与已停用的编码重复。

### 实现效果
![img_3.png](./resource/images/img_3.png)
![img_1.png](./resource/images/img_1.png)
---

## 任务2：采购功能 / 多表增删查改


#### ② 采购单
- 列表页：支持按 **采购单号 规格名称 商家编码 供应商** 搜索
- 功能：新建采购单 编辑采购单
- 数据要求：
  - 采购单字段至少包含：采购单号 采购时间 运费 备注 整单采购总金额  采购单号保证唯一
  - 采购单明细至少包含：采购价 供应商 采购数量  采购总金额
  - 添加货品使用 **弹窗模式** 货品弹窗的商品数据取自 任务1的商品数据，商品的默认供应商和默认采购价带入到采购单明细，并支持修改
  - 采购单明细的 采购价  采购数量 采购总金额 支持修改 满足公式  采购价 * 采购数量 = 采购总金额

### 实现效果
![img_4.png](./resource/images/img_4.png)
![img_5.png](./resource/images/img_5.png)

#### ③ 采购汇总报表
（可参考采购汇总报表：https://erp.ali.huice.cc/#/app/base/summary-prepare）
- 按 **单品** 展示采购总数量  采购总金额
- 按 **供货商 + 单品** 展示采购总数量 采购总金额

> **参考系统**：https://erp.ali.huice.cc/  
> 测试帐号 — 租户：`qatest`，用户：`admin`，密码：`Qa123!@#`

### 数据关系

```mermaid
erDiagram
    goods_sku ||--o{ purchase_order_item : "sku_id"
    purchase_order ||--o{ purchase_order_item : "purchase_id"

    goods_sku {
        string name "名称"
        decimal purchase_price "采购价(新增)"
        string supplier "供货商(新增)"
    }

    purchase_order {
        string order_no "单号"
    }

    purchase_order_item {
        int quantity "数量"
    }
```

---

## 纪律与提交要求

- 以 example 项目为原型，自己在gitea上新建一个自己名字的仓库开发代码，禁止在 example 上提交代码
- 禁止使用 AI 编程工具辅助写代码。
- 前端使用公司封装的 `easyui` 组件，禁止直接使用 Element Plus 原生组件。
- 后端遵循项目已有分层结构。
- 在自己的仓库每天提交一次代码