# 8. MySQL

## 8.1 SQL 基本操作

```sql
-- 查询
SELECT id, warehouse_code, warehouse_name
FROM cfg_warehouse
WHERE tenant_id = 't1'
  AND status = 1
ORDER BY create_time DESC
LIMIT 10 OFFSET 0;

-- 新增
INSERT INTO cfg_warehouse (id, tenant_id, warehouse_code, warehouse_name, status, create_time)
VALUES ('123456', 't1', 'WH001', '主仓库', 1, NOW());

-- 更新
UPDATE cfg_warehouse
SET warehouse_name = '新名称'
WHERE id = '123456' AND tenant_id = 't1';

-- 删除（物理删除）
DELETE FROM cfg_warehouse WHERE id = '123456' AND tenant_id = 't1';

-- 关联查询
SELECT w.warehouse_code, l.content
FROM cfg_warehouse w
LEFT JOIN cfg_warehouse_log l ON l.warehouse_id = w.id
WHERE w.tenant_id = 't1';
```

> **注意**：项目中所有 SQL 都带 `tenant_id` 条件，确保数据不跨租户。

---

## 8.2 事务

### ACID

| 特性 | 说明 | 示例 |
|------|------|------|
| 原子性（Atomicity） | 事务中所有操作要么全成功，要么全不成功 | 扣钱 + 加库存必须同时成功 |
| 一致性（Consistency） | 数据始终满足约束 | 转账前后总金额不变 |
| 隔离性（Isolation） | 事务之间互不干扰 | 不能读到未提交的脏数据 |
| 持久性（Durability） | 事务提交后数据不丢失 | 写入磁盘持久化 |

### 隔离级别

| 级别 | 脏读 | 不可重复读 | 幻读 |
|------|------|-----------|------|
| `READ UNCOMMITTED` | ✅ | ✅ | ✅ |
| `READ COMMITTED`（常见） | ❌ | ✅ | ✅ |
| `REPEATABLE READ`（MySQL 默认） | ❌ | ❌ | ✅ |
| `SERIALIZABLE` | ❌ | ❌ | ❌ |

- **脏读**：读到另一个事务未提交的数据（可能回滚）
- **不可重复读**：同一事务两次读同一行，值不一样（别的事务修改并提交了）
- **幻读**：同一条件两次查询，结果集行数不一样（别的事务插入了新数据）

> MySQL InnoDB 的 `REPEATABLE READ` 通过间隙锁（Gap Lock）解决了幻读问题。

---

## 8.3 索引

### 聚簇索引 vs 二级索引

```
InnoDB 表中数据行以主键为索引存储在 B+ Tree 的叶子节点上（聚簇索引）。
查询时：
  - 按主键查：直接到聚簇索引找数据行（1 次 B+ Tree 查找）
  - 按二级索引查：先在二级索引找到主键值，再回聚簇索引查数据行（2 次查找）
```

### 联合索引与最左前缀原则

```sql
-- 联合索引：idx_tenant_status (tenant_id, status, create_time)

-- ✅ 走索引：查询从最左列开始
SELECT * FROM cfg_warehouse WHERE tenant_id = 't1'                 -- 匹配第一列
SELECT * FROM cfg_warehouse WHERE tenant_id = 't1' AND status = 1  -- 匹配前两列
SELECT * FROM cfg_warehouse WHERE tenant_id = 't1' ORDER BY create_time  -- 匹配第一列，利用索引排序

-- ❌ 不走索引：跳过了最左列
SELECT * FROM cfg_warehouse WHERE status = 1   -- 没带 tenant_id

-- ❌ 部分走索引：跳过了中间列
SELECT * FROM cfg_warehouse WHERE tenant_id = 't1' AND create_time > '2024-01-01'
-- tenant_id 走索引，create_time 无法利用索引（跳过了 status）
```

### 索引失效的常见场景

```sql
-- 1. 隐式类型转换：warehouse_code 是 VARCHAR，传了数字
SELECT * FROM cfg_warehouse WHERE warehouse_code = 123;    -- ❌

-- 2. LIKE 以 % 开头
SELECT * FROM cfg_warehouse WHERE warehouse_code LIKE '%001';   -- ❌

-- 3. 函数包裹列
SELECT * FROM cfg_warehouse WHERE DATE(create_time) = '2024-01-01';  -- ❌
-- 改为：
SELECT * FROM cfg_warehouse WHERE create_time >= '2024-01-01' AND create_time < '2024-01-02';  -- ✅

-- 4. OR 中包含非索引列
-- idx_status 在 status 上，但 name 没有索引
SELECT * FROM cfg_warehouse WHERE status = 1 OR name = '主仓库';   -- ❌ 全表扫描
```

### 覆盖索引

```sql
-- 索引 idx_tenant_status 上有 (tenant_id, status, create_time)
-- 如果只查这三列，不回表（extra 显示 Using index）
SELECT tenant_id, status FROM cfg_warehouse WHERE tenant_id = 't1';  -- ✅ 覆盖索引
```

### 使用 EXPLAIN 分析

```sql
EXPLAIN SELECT * FROM cfg_warehouse WHERE tenant_id = 't1' AND status = 1;
```

关键列：

| 列 | 值 | 含义 |
|----|----|------|
| `type` | `ref` | 走非唯一索引扫描 |
| `type` | `ALL` | 全表扫描（⚠️ 要优化） |
| `type` | `const` | 唯一索引等值匹配 |
| `rows` | `100` | 预估扫描行数 |
| `Extra` | `Using index` | 覆盖索引，不回表 |
| `Extra` | `Using filesort` | 无法利用索引排序 |

---

## 8.4 锁

### 悲观锁 vs 乐观锁

```java
// 悲观锁：假设数据一定会被冲突修改，操作前先加锁
// SQL: SELECT * FROM cfg_warehouse WHERE id = ? FOR UPDATE
// Java 中获取分布式锁再操作
@Transactional
public void updateWarehouse(Long id, String newName) {
    try (ISingleObjectLocker locker = distributedLock.lock("warehouse", id)) {
        // 拿到锁后才操作
        Warehouse warehouse = repository.findById(id);
        warehouse.setWarehouseName(newName);
        repository.save(warehouse);
    }
}
```

```sql
-- 乐观锁：假设数据不会被冲突修改，更新时检查版本号
UPDATE cfg_warehouse
SET warehouse_name = '新名称', version = version + 1
WHERE id = '123456' AND version = 2;   -- version 匹配才更新成功
-- 影响行数为 0 → 说明被别人抢先改了，需要重试
```

### 行锁升级为表锁

```sql
-- ✅ 行锁：条件列有索引
UPDATE cfg_warehouse SET name = '新' WHERE id = '123456';     -- 锁住这一行

-- ❌ 表锁：条件列没有索引 → 行锁升级为表锁，全表被锁
UPDATE cfg_warehouse SET name = '新' WHERE warehouse_code = 'WH001';
-- warehouse_code 没加索引 → 锁整张表 → 其他所有操作都阻塞
```

> **索引失效不仅影响查询性能，还可能导致锁范围扩大**，所以在 InnoDB 中加锁的查询务必确认使用了索引。

---

## 8.5 Redis 分布式锁（Redisson）

详见 [09-redis.md](./09-redis.md#分布式锁-redisson)。
