# 6. 雪花算法

## 6.1 为什么需要分布式 ID

传统单库自增主键（`AUTO_INCREMENT`）在分布式环境下不适用：

| | 自增主键 | 雪花算法 ID |
|---|---|---|
| 唯一性 | 库内唯一，多库冲突 | 全局唯一 |
| 排序 | 递增 | 趋势递增 |
| 生成 | 由数据库生成 | 由应用生成，无中心 |
| 适用 | 单库单表 | 微服务、分库分表 |

## 6.2 雪花算法的好处

```java
@Bean
public IdGenerator idGenerator(SnowflakeIdWorker snowflake) {
    IdGenerator.register(snowflake::nextId);   // 注册雪花算法策略
    return IdGenerator.INSTANCE;
}

// 使用时
Long id = IdGenerator.nextId();
```

- **全局唯一**：64 位 long，永不重复
- **趋势递增**：按时间排序，B+ Tree 索引写入性能好（不像 UUID 随机无序导致页分裂）
- **高性能**：纯内存运算，CAS 无锁并发，单机每秒可生成数百万 ID
- **无中心**：应用层直接生成，不依赖数据库或 Redis 中心节点

## 6.3 `IdGenerator` 门面模式

```java
@UtilityClass
public class IdGenerator {
    private Supplier<Long> idSupplier;

    public static void register(Supplier<Long> supplier) {
        idSupplier = supplier;
    }

    public static long nextId() {
        return idSupplier.get();
    }
}
```

> 门面模式的好处：业务代码只知道 `IdGenerator.nextId()`，底层可以是雪花/号段/UUID，切换策略时**业务代码不用改**。
