# 开发工具推荐

> 本文档推荐项目中使用的各类开发工具，覆盖 IDE 插件、数据库客户端、Git 图形化工具等。
> 基础环境（JDK、Node.js、IDEA 安装）请参见 [local-development-guide.md](local-development-guide.md)。

---

## 一、IntelliJ IDEA 插件

| 插件 | 用途 | 安装方式 |
|------|------|----------|
| **Treeinfotip** | 在 IDEA 左侧工程树的目录和 class 上增加文字描述及颜色图标 | 内置市场搜索安装 |
| **MyBatisX** | MyBatis-Plus 增强：Mapper 接口与 XML 之间的快速跳转、代码生成、SQL 自动补全 | 内置市场搜索安装 |
| **SetterHelper** | 根据字段快速生成链式 setter 调用代码，减少手写 | 内置市场搜索安装 |
| **Lombok** | `@Data`、`@Builder` 等注解支持，项目已依赖 Lombok，必须安装 | 内置市场搜索安装 |
| **GitToolBox** | 文件行内显示 Git 提交信息（author、日期）、分支状态提示 | 内置市场搜索安装 |

---

## 二、Visual Studio Code 插件

如果需要使用 VS Code 进行前端开发（Vue 3 + TypeScript）：

| 插件 | 用途 |
|------|------|
| **Vue (Official)** | Vue 3 官方语言支持，语法高亮、类型检查、模板补全（由 Volar 驱动） |
| **TypeScript Vue Plugin** | 配合 Vue (Official)，为 `.ts` 文件中的 Vue 类型提供支持 |
| **ESLint** | 前端代码静态检查，项目已配置 ESLint |
| **Prettier - Code formatter** | 代码格式化，项目已配置 Prettier |
| **Mermaid** | 在 Markdown 中渲染 Mermaid 图表，`docs/` 目录中可能包含流程图 |
| **GitLens** | Git Blame、代码历史、分支可视化的增强工具（功能比 GitToolBox 更全） |

> 项目后端为 Java，核心开发建议使用 IntelliJ IDEA；VS Code 可作为前端的辅助编辑器。

---

## 三、数据库客户端

项目使用 **MySQL 8.x**，远程数据库地址见 `application.yml`。

| 工具 | 说明 | 下载 |
|------|------|------|
| **DBeaver**（推荐） | 免费、跨平台、支持 MySQL 8+、ER 图、SQL 编辑器、数据导出。社区版即可 | https://dbeaver.io/download/ |

---

## 四、API 调试工具

后端 API 可通过 SpringDoc OpenAPI（`/swagger-ui.html`）直接调试。如需独立工具：

| 工具 | 说明 |
|------|------|
| **Postman** | 通用 API 客户端，支持环境变量、脚本、集合管理 |
| **Bruno** | 开源、离线优先的 Postman 替代品，API 定义存为文本文件 |
| **Insomnia** | 轻量级 API 客户端，支持 GraphQL |

> 也可直接在 IDEA 中使用 `.http` 文件（`Tools → HTTP Client`）测试接口。

---

## 五、Git 图形化工具

项目使用 Git 版本管理，推荐以下图形化工具辅助日常操作：

| 工具 | 平台 | 说明 |
|------|------|------|
| **TortoiseGit** | Windows | 右键菜单集成，与资源管理器深度整合，提交/推送/日志/对比操作快捷 |
| **SourceGit** | macOS / Windows / Linux | 开源、轻量、跨平台，界面简洁，支持 stash、cherry-pick 等常用操作 |