# 项目架构总览

> 本文档描述本项目的前后端架构设计。

---

## 一、整体架构

```
┌─────────────────────────────────────────────────┐
│                   前端 (Frontend)                  │
│  Vue 3 + TypeScript + Easy UI + Element Plus     │
│  AG-Grid + Vite                                 │
└──────────────────┬──────────────────────────────┘
                   │ HTTP (RESTful API)
                   │ X-Tenant-Id
                   ▼
┌─────────────────────────────────────────────────┐
│                   后端 (Backend)                   │
│  Spring Boot 2.7 + MyBatis Plus + Redisson       │
│  ┌─────────────────────────────────────────────┐ │
│  │  DDD 分层架构                                │ │
│  │  interfaces → application → domain → infra   │ │
│  └─────────────────────────────────────────────┘ │
│  ┌─────────────────────────────────────────────┐ │
│  │  多租户 (Multi-Tenant)                       │ │
│  │  共享表 + tenant_id 行级隔离                 │ │
│  └─────────────────────────────────────────────┘ │
└──────────────────┬──────────────────────────────┘
                   │
                   ▼
         ┌──────────────────┐
         │   MySQL / Redis   │
         └──────────────────┘
```

---

## 二、后端架构

### 2.1 DDD 分层架构

本项目采用 **领域驱动设计（DDD）四层架构**（非严格实现，根据项目规模做了简化调整）：

```
┌───────────────────────────────────────────┐
│  interfaces  （接口层）                     │
│  └─ Controller, VO                        │
│  职责：接收HTTP请求，参数校验，返回视图对象    │
├───────────────────────────────────────────┤
│  application  （应用层）                    │
│  └─ ApplicationService                    │
│  职责：事务编排，用例流程组织                 │
├───────────────────────────────────────────┤
│  domain  （领域层）★ 核心                   │
│  ├─ entity/   → 充血模型实体               │
│  ├─ types/    → 枚举                       │
│  ├─ repository/ → 仓储接口                 │
│  └─ service/  → 领域服务                   │
│  职责：业务规则，领域逻辑，仓储抽象           │
├───────────────────────────────────────────┤
│  infrastructure  （基础设施层）              │
│  ├─ mapper/   → MyBatis Mapper            │
│  ├─ config/   → 全局配置                  │
│  └─ redis/    → Redis 配置                │
│  职责：技术实现，数据库/缓存/消息等           │
└───────────────────────────────────────────┘
```

**各层说明：**

- **接口层**：REST 控制器 + VO，不暴露领域对象
- **应用层**：薄层，只做编排（事务、锁），不含业务逻辑
- **领域层**：核心，包含充血模型、仓储接口、领域服务，不依赖基础设施
- **基础设施层**：Mapper 实现、Redis 配置等具体技术

**项目模块组织：**

```
com.huice.study
├── setting/          # 领域模块：仓库管理
│   ├── interfaces/   #   WarehouseApi, WarehouseVO
│   ├── application/  #   WarehouseApplicationService
│   ├── domain/       #   Warehouse(充血模型), IWarehouseRepository
│   └── repository/   #   WarehouseRepositoryImpl
├── purchase/         # 领域模块：采购管理（骨架预留）
├── infrastructure/   # 基础设施层
└── support/          # 共享支持层
```

> **DDD 学习资源推荐：**
>
> | 资源 | 链接 |
> |------|------|
> | 华为云 - DDD 领域驱动设计实战：分层架构及代码目录结构 | https://bbs.huaweicloud.com/blogs/273978 |

### 2.2 多租户架构

多租户（Multi-Tenant）指一套系统同时服务于多个租户（客户），每个租户的数据相互隔离不可见。本项目采用共享数据库 + 共享表 + `tenant_id` 行级隔离的模型，通过 `X-Tenant-Id` 请求头标识当前租户，系统据此自动完成数据隔离。

### 2.3 API 设计

统一返回格式：

```json
{
  "code": 0,
  "msg": "success",
  "data": {}
}
```

API 文档地址（开发环境）：`/swagger-ui.html`

---

## 三、前端架构

### 3.1 技术栈

| 组件       | 技术                            | 说明             |
| ---------- | ------------------------------- | ---------------- |
| 框架       | Vue 3.4 + TypeScript 5.9        | Composition API |
| 构建       | Vite 4.5                        | 开发/构建        |
| 组件库     | Easy UI（内部封装）+ Element Plus 2.2 | 业务组件        |
| 表格       | AG-Grid 28.2                    | 企业级表格       |
| 路由       | Vue Router 4                    | Hash 模式        |
| HTTP       | Axios + OpenAPI 生成            | API 调用         |

### 3.2 Easy UI 组件库

Easy UI 是基于 Vue 3 + Element Plus + AG-Grid 封装的业务组件库，详细使用文档见 [docs/easy-ui.md](./easy-ui.md)。

核心组件分类：

```
components/easy/
├── search/       # 搜索场景（SearchPanel, SearchTable, 搜索字段组件）
├── form/         # 表单场景（EasyForm, 表单项组件）
├── common/       # 通用组件（EasyPage, EasyTabs, 弹窗系统, 命令栏, 小部件）
├── core/         # 基础设施（租户上下文, API协议, 数据转换, 插件）
└── css/          # 全局样式
```

### 3.3 前端页面组织

```
src/
├── pages/             # 页面（按业务模块）
├── layouts/           # 布局（侧边栏 + 顶栏 + 多页签）
├── components/easy/   # Easy UI 组件库
├── router/            # 路由 + 菜单生成 + 守卫
├── api/               # Axios + OpenAPI 生成代码
└── utils/             # 工具函数
```

### 3.4 前端多租户

前端在每个 HTTP 请求中自动携带 `X-Tenant-Id` 请求头，租户信息从 JWT Cookie 中解析。本地存储按租户维度隔离（`tenantId:userId` 作为 key 前缀），确保多租户数据在浏览器端不串扰。

---

## 四、相关文档

| 文档                                  | 说明                   |
| ------------------------------------- | ---------------------- |
| [docs/easy-ui.md](./easy-ui.md)       | Easy UI 组件库使用文档 |
| [docs/local-development-guide.md](./local-development-guide.md) | 本地开发环境搭建与启动 |
| [docs/development-tools.md](./development-tools.md) | 开发工具推荐         |
