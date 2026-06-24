# MySQL

1. 项目中为什么每条 SQL 都要带 tenant_id 条件？

   **答案：** 多租户行级隔离，A 租户不能看到 B 租户的数据。漏了 tenant_id 就是数据泄露事故。

2. 事务的原子性是什么意思？举一个违反原子性的业务例子。

    **答案：** 原子性指事务内的操作要么全成功，要么全不成功（回滚）。例子：扣钱成功但加库存失败，如果没有事务，钱少了库存没加上。事务保证加库存失败时扣钱也回滚。

3. 什么时候选择 REPEATABLE READ 隔离级别，什么时候选 READ COMMITTED？READ COMMITTED 有什么好处？

    **答案：** RR 防止不可重复读和幻读（InnoDB 用了间隙锁），适合对账等需要多次读取一致的场景。RC 防止脏读但允许不可重复读，好处是不用间隙锁、并发性能更高、死锁概率更低。大部分业务系统用 RC 就够了，MySQL 默认 RR。

4. 脏读、不可重复读、幻读分别指什么？

   **答案：** 脏读——读到未提交的数据（可能回滚）。不可重复读——同事务两次读同一行值变了（别的事务修改提交了）。幻读——同条件两次查询结果集行数变了（别的事务插入了新数据）。

5. 聚簇索引和二级索引有什么区别？按主键查和按二级索引查分别需要几次 B+ Tree 查找？

   **答案：** 聚簇索引的叶子节点存数据行；二级索引的叶子节点存主键值。按主键查 1 次，按二级索引查 2 次（先找到主键，再回表查数据）。

6. 联合索引 idx_t_status (tenant_id, status, create_time)，以下哪些查询能走索引？
   - WHERE tenant_id = 't1'
   - WHERE status = 1
   - WHERE tenant_id = 't1' AND status = 1
   - WHERE tenant_id = 't1' ORDER BY create_time

   **答案：** 除 WHERE status = 1 外都能走索引。status 查询跳过了最左列 tenant_id，索引失效。

7. 说出三种索引失效的场景。

   **答案：** ①隐式类型转换（VARCHAR 列传数字）②LIKE 以 % 开头 ③函数包裹列 ④OR 中包含非索引列。

8. 怎么查看和分析 SQL 执行计划？主要关注哪些信息？

    **答案：** EXPLAIN SELECT ... 查看执行计划。主要关注：①type（ALL 全表扫描要优化、ref 非唯一索引、const 唯一匹配）②rows（预估扫描行数，越小越好）③Extra（Using index 覆盖索引不回表、Using filesort 无法利用索引排序、Using where 过滤）。

9. 为什么 WHERE 条件列没有索引时，InnoDB 的行锁可能升级为表锁？

   **答案：** 没有索引时 InnoDB 不知道哪些行被锁住，只能锁整个表（或所有扫描过的行）。所以没有索引的 UPDATE/DELETE 会阻塞其他所有操作。

10.SELECT FOR UPDATE 和普通 SELECT 有什么区别？

    **答案：** 普通 SELECT 不加锁，读到的是快照（MVCC）。SELECT FOR UPDATE 对查询到的行加排他锁（行锁），其他事务的 UPDATE/DELETE 或 SELECT FOR UPDATE 会阻塞，适合需要"查出来立刻改"的业务。

11.针对并发扣库存的场景，乐观锁机制怎么实现？

    **答案：** 给库存表加 version 字段。先 SELECT count, version 读出当前值和版本号，业务层算出新值 V_Count，然后 UPDATE stock SET count = V_Count, version = version + 1 WHERE id = ? AND version = oldVersion。影响行数为 0 表示 version 已被其他事务改了，业务层重试。
