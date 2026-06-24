# 本地开发环境搭建与启动指南

> 适用系统：Windows / macOS
> 技术栈：Java 11 + Spring Boot 2.7 + MyBatis-Plus + Vue 3 + Vite + TypeScript + Element Plus
> 数据库和 Redis 使用远程开发环境，无需本地安装

---

## 一、工具链安装

### 1.1 Java 11 JDK

**Windows：** 下载 https://adoptium.net/temurin/releases/?version=11 → 安装 `.msi` → 设置 `JAVA_HOME` 环境变量

```cmd
java -version
```

**macOS：**

```bash
brew install --cask temurin@11
java -version
```

### 1.2 Node.js 24.15

**Windows：** 下载 https://nodejs.org/ → 安装 → 验证

```cmd
node -v
npm -v
```

**macOS：**

```bash
brew install nvm
nvm install 24.15
nvm use 24.15
node -v
npm -v
```

### 1.3 IDE

**IntelliJ IDEA Community Edition（免费）** https://www.jetbrains.com/idea/download/
- IDEA 自带 Maven，无需单独安装
- 打开项目根目录即可，IDEA 会自动识别并下载依赖

---

> ⚠️ **必须在公司内网环境下**才能访问远程开发库和 Redis。

## 二、启动后端服务

1. 用 IntelliJ IDEA 打开项目根目录
2. 等待 Maven 索引和依赖下载完成
3. 运行 `com.huice.study.StudyApplication.java`
4. 控制台显示 `Started StudyApplication` 即启动成功

## 三、启动前端服务

```bash
cd frontend

npm install                                  # 安装依赖（首次）
npm run openapi:fetch && npm run openapi     # 生成 API 客户端代码（后端需已启动）
npm run dev                                  # 启动开发服务器
```

启动后浏览器访问 **http://localhost:3001/**

## 四、查看 DEMO 功能

侧边栏菜单点击 `仓库管理`，功能如下：

| 功能 | 操作 |
|------|------|
| 仓库列表查询 | 进入页面自动显示，支持按编码/名称/类型搜索 |
| 新建仓库 | 点击"新增"按钮 |
| 编辑仓库 | 点击行上"编辑"，保存时自动记录变更日志 |
| 删除仓库 | 点击行上"删除"，有分布式锁防并发 |
| 操作日志 | 点击行上"日志" |
