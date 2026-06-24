# 9. Redis 与分布式锁

## 9.1 Redis 能做什么

- **缓存**：热点数据放 Redis，减轻数据库压力
- **分布式锁**：多服务共享锁，避免并发冲突
- **计数器**：访问量、库存等实时计数
- **Session 共享**：多实例共享登录态

## 9.2 基础数据结构

### String —— 最常用

```bash
# 存值
SET user:1:name "张三"
# 取值
GET user:1:name          # "张三"

# 自增（计数器）
SET page:visit:count 0
INCR page:visit:count     # 1
INCR page:visit:count     # 2

# 设置过期时间（单位：秒）
SET token:abc123 "xxxx" EX 7200    # 2 小时后自动删除
```

**场景**：缓存（用户信息、配置）、计数器（访问量、库存）、Token 存储。

### Hash —— 存对象

```bash
# 一个 key 对应多个 field
HSET user:1 name "张三" age "25" dept "技术部"
HGET user:1 name          # "张三"
HGETALL user:1            # 获取所有字段

# 比起用 String 存 JSON 字符串，Hash 支持单独读写某个字段
```

**场景**：对象缓存（用户、商品信息），只需读写部分字段时比 String + JSON 方便。

### List —— 有序列表

```bash
# 从左侧推入（最新消息在最前面）
LPUSH notify:user:1 "消息1"
LPUSH notify:user:1 "消息2"
LPUSH notify:user:1 "消息3"

# 从右侧弹出（先进先出——消息队列）
RPOP notify:user:1        # "消息1"

# 取最新 N 条
LRANGE notify:user:1 0 4  # 取最近 5 条
```

**场景**：消息队列（FIFO）、最新列表（公告、通知）、操作日志列表。

### Set —— 无序不可重复

```bash
# 添加标签
SADD article:1:tags "java" "redis" "spring"
SADD article:1:tags "java"        # 重复的不会添加

# 判断是否存在
SISMEMBER article:1:tags "java"   # 1（存在）

# 取交集（共同关注）
SINTER user:1:follow user:2:follow   # 两个用户共同关注的人
```

**场景**：标签系统、去重判断、共同关注/好友、抽奖（不重复中奖）。

### ZSet（Sorted Set）—— 有序集合

```bash
# 添加成员 + 分数（排行榜）
ZADD rank:score 100 "张三"
ZADD rank:score 85 "李四"
ZADD rank:score 92 "王五"

# 按分数排名（从高到低）
ZREVRANGE rank:score 0 2 WITHSCORES    # 前三名

# 查看某人排名
ZREVRANK rank:score "张三"             # 0（第一名）
```

**场景**：排行榜、延时队列（以时间戳为分数）、优先级队列。

---

## 9.3 分布式锁（Redisson）

### 为什么需要分布式锁

```
单机场景：synchronized / ReentrantLock 就能解决线程并发问题。
多实例场景：淘宝有 100 台服务器，synchronized 只能锁住同一台 JVM 内的线程。
            需要一把"所有机器都能看到"的锁 → 放在 Redis 中。
```

### Redisson 分布式锁的使用

```java
// 注入 Redisson 客户端
@Resource
private RedissonClient redissonClient;

// 获取锁
RLock lock = redissonClient.getLock("lock:warehouse:42");

// 尝试获取锁，最多等 3 秒，锁自动释放 10 秒
boolean locked = lock.tryLock(3, 10, TimeUnit.SECONDS);
if (locked) {
    try {
        // 业务代码
    } finally {
        lock.unlock();
    }
}
```

### 项目中的简化封装

项目中通过 `IDistributedObjectLock` 接口和 `try-with-resources` 简化使用：

```java
// 项目中实际使用的是这个简化写法：
try (ISingleObjectLocker locker = distributedLock.lock("warehouse", warehouseId)) {
    if (locker.isFail()) {
        throw new SystemException("获取锁失败");
    }
    // 业务代码
    warehouse.setWarehouseName(newName);
    repository.save(warehouse);
}
// 代码块结束自动释放锁（close() 方法）
```

### 看门狗（Watchdog）机制

```
调用 tryLock() 时不传 leaseTime（或传 -1）→ Redisson 启动看门狗。
看门狗每 10 秒检查一次业务是否还在执行 → 是则续期 30 秒。
这样业务时间超过预期时不会提前释放锁。
```

### 锁的 Key 设计

```java
// key 格式：{tenantId}:lock:{type}:{id}
// 示例： t1:lock:warehouse:42
// 包含租户 ID 确保不同租户的同 ID 资源互不影响
String lockKey = tenantId + ":lock:" + type + ":" + id;
```

> 分布式锁的 Key 要包含租户、资源类型和资源 ID，确保锁的粒度最细。

---

## 9.4 缓存常见问题

### 缓存穿透

查询一个**肯定不存在**的数据，每次请求都打到数据库：

```java
// 恶意请求：查 id = -1 的用户，缓存里没有，每次都查数据库
User user = redis.get("user:-1");
if (user == null) {
    user = db.queryById(-1);    // 数据库里也没有
    // 下次请求又来，又查数据库
}
```

**解决方式**：

```java
// 方式一：缓存空值（即使是 null 也缓存，设置短过期时间）
redis.set("user:-1", "NULL", 60);   // 60 秒内不再查数据库

// 方式二：布隆过滤器（判断"肯定不存在"的提前过滤）
// 不在布隆过滤器中的 key，直接返回，不查数据库
```

### 缓存击穿

**某个热点 key** 在过期瞬间，大量并发请求同时打到数据库：

```java
// 热点数据：比如首页推荐商品，大量用户同时访问
Product product = redis.get("hot:product:1");
if (product == null) {
    // 假设此刻 key 过期，1000 个请求同时到这里
    // 全部打到数据库，数据库可能被打垮
    product = db.queryProduct(1);
    redis.set("hot:product:1", product);
}
```

**解决方式**：

```java
// 方式一：互斥锁（只让一个请求查数据库，其他等待）
String locked = redis.setnx("lock:hot:product:1", "1", 3);  // 获取锁
if (locked) {
    product = db.queryProduct(1);       // 唯一查数据库的请求
    redis.set("hot:product:1", product);
    redis.del("lock:hot:product:1");    // 释放锁
} else {
    Thread.sleep(100);                  // 等待后重试
    product = redis.get("hot:product:1");
}

// 方式二：热点数据不过期（后台异步刷新）
// 不设 expire，由定时任务定期更新缓存
```

### 缓存雪崩

**大量 key 在同一时间过期**，大量请求同时打到数据库：

```java
// 错误做法：所有缓存设同样的过期时间
redis.set("product:1", p1, 3600);
redis.set("product:2", p2, 3600);
redis.set("product:3", p3, 3600);
// 1 小时后，这些 key 同时过期 → 大量请求涌向数据库

// 正确做法：过期时间加随机值
redis.set("product:1", p1, 3600 + random.nextInt(600));   // 3600~4200 秒
redis.set("product:2", p2, 3600 + random.nextInt(600));
redis.set("product:3", p3, 3600 + random.nextInt(600));
// 过期时间分散在不同时刻，不会同时过期
```

---

## 9.5 租户隔离

项目通过 `TenantRedissonClientProxy` 自动给所有 Redis Key 加上租户前缀：

```java
@Bean
@Primary
public RedissonClient tenantRedisson(InnerRedissonClient innerRedisson) {
    return new TenantRedissonClientProxy(innerRedisson.getRedisson(), true);
    // 自动将 key "abc" → "t1:abc"
}
```

> 同一套 Redis，不同租户的 Key 不冲突，逻辑隔离。
