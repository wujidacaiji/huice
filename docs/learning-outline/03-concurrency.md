# 3. 多线程与线程池

## 3.1 为什么需要多线程

- **充分利用 CPU 多核**：一个线程等 IO 时，另一个线程可以继续运算
- **提高响应速度**：用户请求用单独线程处理，不会阻塞其他请求
- Web 容器（Tomcat）本身就是多线程的——每个 HTTP 请求分配一个线程

---

## 3.2 线程安全问题

多个线程同时读写**共享可变数据**时，结果不可预测：

```java
// ❌ 线程不安全：两个线程同时执行 count++
private int count = 0;
public void increment() { count++; }
// 预期：2，实际可能 = 1（count++ 不是原子操作：读 → 改 → 写，两步之间被插入其他线程）

// ✅ 加锁：同一时刻只有一个线程能执行
private int count = 0;
public synchronized void increment() { count++; }
```

> 核心思路：**不可变数据（`final` 字段、无状态方法）天然线程安全**。只有在需要修改共享状态时才考虑锁。

## 3.3 `synchronized` 关键字 —— 互斥锁

```java
// 1. 锁方法：同一对象同一时刻只能有一个线程执行此方法
public synchronized void doSomething() { ... }

// 2. 锁代码块：缩小锁定范围，提高并发度
public void process() {
    // 不涉及共享数据的部分无需锁
    readFromDatabase();

    // 只锁必要的临界区
    synchronized (this) {
        sharedCounter++;
    }
}
```

## 3.4 `Lock` 接口（`ReentrantLock`）

`synchronized` 是 Java 内置的隐式锁，简单但不够灵活。`java.util.concurrent.locks.Lock` 接口提供了更丰富的锁操作：

```java
Lock lock = new ReentrantLock();

// lock()：阻塞等待，直到获取锁
lock.lock();
try {
    // 临界区
} finally {
    lock.unlock();    // 必须手动释放（一般放 finally）
}

// tryLock()：尝试获取锁，拿不到就返回 false，不阻塞
if (lock.tryLock()) {
    try {
        // 拿到锁了
    } finally {
        lock.unlock();
    }
} else {
    // 没拿到锁，走其他逻辑（不阻塞等待）
}

// tryLock(timeout)：在规定时间内等待锁，超时放弃
if (lock.tryLock(3, TimeUnit.SECONDS)) {
    // 3 秒内拿到了锁
}
```

### `synchronized` vs `Lock`

| 对比 | `synchronized` | `Lock`（`ReentrantLock`） |
|------|---------------|--------------------------|
| 获取锁方式 | 自动获取/释放 | 手动 `lock()` / `unlock()` |
| 尝试获取锁 | 拿不到就阻塞 | 支持 `tryLock()` 超时返回 |
| 可中断 | 不可中断 | 支持 `lockInterruptibly()` |
| 公平性 | 非公平 | 支持公平锁构造 `new ReentrantLock(true)` |
| 条件等待 | `wait() / notify()` | `Condition.await() / signal()` |

> `synchronized` 够用就用 `synchronized`，代码更简洁。需要超时/可中断/多条件等待时用 `Lock`。项目中的分布式锁（Redisson `RLock`）实现了 `Lock` 接口，所以也支持 `tryLock()`。

---

## 3.5 `volatile` 关键字

保证**可见性**：一个线程修改了变量，其他线程立即看到新值。但不保证原子性。

```java
private volatile boolean running = true;

// 线程 A：修改标记
public void stop() { running = false; }

// 线程 B：读取标记（没有 volatile 可能一直读到 true——CPU 缓存未刷新）
while (running) {
    // 处理任务
}
```

> `running` 被一个线程写、其他线程读的场景适合 `volatile`。多个线程同时写的场景需要 `synchronized` 或 `AtomicLong`。

---

## 3.5 线程池

### 为什么用线程池，而不是每次 `new Thread()`

```java
// ❌ 每次 new Thread：无限制创建，系统资源耗尽
new Thread(() -> doSomething()).start();

// ✅ 线程池：复用线程，控制并发数
ExecutorService executor = Executors.newFixedThreadPool(10);
executor.submit(() -> doSomething());
```

### `ThreadPoolExecutor` 核心参数

| 参数 | 作用 |
|------|------|
| `corePoolSize` | 核心线程数（常驻线程） |
| `maxPoolSize` | 最大线程数 |
| `keepAliveTime` | 超过核心线程数的空闲线程多久后被回收 |
| `workQueue` | 任务队列（核心线程满时，任务先排队） |
| `threadFactory` | 自定义线程名称（方便排查） |
| `handler` | 队列也满了 → 拒绝策略 |

### 任务处理流程

```
请求 → 核心线程未满 → 创建核心线程执行
     → 核心线程已满 → 放入工作队列
     → 队列已满 → 创建临时线程（最多 maxPoolSize）
     → 临时线程也满了 → 执行拒绝策略
```

### `Executors` 工厂方法的陷阱

```java
// ❌ 无界队列（Integer.MAX_VALUE），任务积压可能 OOM
Executors.newFixedThreadPool(10);

// ❌ 最大线程数 Integer.MAX_VALUE，高并发创建大量线程
Executors.newCachedThreadPool();

// ✅ 建议：手动 new ThreadPoolExecutor，明确参数
new ThreadPoolExecutor(
    5,                           // corePoolSize
    10,                          // maxPoolSize
    60, TimeUnit.SECONDS,        // keepAliveTime
    new ArrayBlockingQueue<>(100), // 有界队列
    new ThreadFactoryBuilder().setNameFormat("biz-pool-%d").build(),
    new ThreadPoolExecutor.CallerRunsPolicy()  // 拒绝时由调用线程执行
);
```

## 3.6 `ThreadLocal` —— 线程本地变量

每个线程有自己独立的一份副本，互不干扰：

```java
// 工具类：持有当前请求的租户信息
public class TenantContextHolder {
    private static final ThreadLocal<String> TENANT_ID = new ThreadLocal<>();

    public static void setTenantId(String tenantId) {
        TENANT_ID.set(tenantId);
    }

    public static String getTenantId() {
        return TENANT_ID.get();
    }

    public static void clear() {
        TENANT_ID.remove();   // 防止内存泄漏
    }
}
```

工作流程：
1. `Filter` 拦截请求 → 从请求头解析 `X-Tenant-Id` → `TenantContextHolder.setTenantId(...)`
2. Controller / Service / Mapper 任意地方调用 `TenantContextHolder.getTenantId()` 获取
3. 请求结束 → `Filter` 中 `TenantContextHolder.clear()`

> **坑**：线程池中线程会被复用，不清除 `ThreadLocal` 可能导致下个请求读到上一个请求的租户 ID。项目用 `TransmittableThreadLocal（TTL）` 让线程池也能正确传递上下文。

---

## 3.7 CAS（Compare And Swap）—— 无锁并发

```java
// 项目中雪花算法的并发控制：用 AtomicLong + CAS 代替锁
private final AtomicLong sequence = new AtomicLong(0);

public long nextId() {
    // CAS：如果当前值是 expect，就更新为 update，否则重试
    for (;;) {
        long current = sequence.get();
        long next = (current + 1) & maxSequence;
        if (sequence.compareAndSet(current, next)) {
            return next;   // CAS 成功，退出循环
        }
        // CAS 失败 → 自旋重试（其他线程改了值）
    }
}
```

> CAS 比 `synchronized` 开销小（不需要线程挂起和恢复），但自旋会占用 CPU。
