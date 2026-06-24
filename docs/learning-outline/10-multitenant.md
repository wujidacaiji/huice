# 10. 多租户架构

## 10.1 什么是多租户

一套系统服务多个客户（租户），每个租户的数据相互隔离。就像一栋写字楼里有多家公司，共享电梯和大厅（系统），但各公司的办公室（数据）互不干扰。

## 10.2 三种隔离模式

| 模式 | 说明 | 隔离性 | 成本 |
|------|------|--------|------|
| 独立数据库 | 每个租户一个库 | 最高 | 最高 |
| 共享库 + 独立 Schema | 每个租户一套表 | 较高 | 中等 |
| 共享库 + 共享表 + `tenant_id` | 所有租户在同一张表，通过 `tenant_id` 区分 | 中等 | 最低 |

**本项目使用第三种**：共享表 + `tenant_id` 行级隔离。

## 10.3 数据流转

```
浏览器 → 请求头 X-Tenant-Id: t1
    ↓
Filter 解析 → TenantContextHolder.setTenantId("t1")  （ThreadLocal 存储）
    ↓
Controller / Service / Mapper → TenantContextHolder.ensureTenantId()
    ↓
SQL 中：WHERE tenant_id = 't1'     ← 数据隔离的关键
```

## 10.4 为什么每个表都要有 `tenant_id`

> **隔离是业务底线**——A 租户不能看到 B 租户的数据。

- 没有 `tenant_id`：SQL 漏了条件就查出所有租户的数据，数据泄露事故
- 即使 SQL 写错，数据按 `tenant_id` 分布在行中，不至于跨租户混淆
- 未来要升级为独立数据库时，`tenant_id` 就是迁移分片键

## 10.5 为什么 `tenant_id` 要放在每个联合索引的最前面

联合索引遵循**最左前缀原则**：

```sql
-- 索引：idx (tenant_id, status, create_time)

-- ✅ 走索引：查询条件从 tenant_id 开始
WHERE tenant_id = 't1' AND status = 1        -- 匹配前两列
WHERE tenant_id = 't1'                        -- 匹配第一列

-- ❌ 不走索引：跳过了最左列 tenant_id
WHERE status = 1                               -- 索引无效
```

因为**所有业务查询都必然带 `tenant_id`**（不可能跨租户查数据），所以：

- 放在最前面 → 每个查询都能利用索引
- 不放在最前面 → 每次都要回表或全表扫描

> **一句话**：`tenant_id` 是"必带查询条件"，放在联合索引第一位能让每条 SQL 都命中索引。
