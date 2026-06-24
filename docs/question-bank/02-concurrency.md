# 多线程与线程池

1. 为什么 count++ 在多线程环境下不安全？

   **答案：** count++ 不是原子操作，分为"读 → 改 → 写"三步，两步之间可能被其他线程插入，导致两次递增只加了一次。

2. synchronized 和 ReentrantLock 有什么区别？项目中为什么用 Lock 实现分布式锁？

   **答案：** synchronized 自动获取/释放，Lock 需手动 unlock()。Lock 支持 tryLock() 超时和可中断等待。项目中分布式锁用 Redisson 的 RLock（实现了 Lock 接口），超时获取锁和看门狗续期都需要 Lock 的高级特性。

3. volatile 解决了什么问题？它和 synchronized 有什么区别？

    **答案：** volatile 保证可见性——一个线程修改后其他线程立即看到新值。但不保证原子性。synchronized 同时保证可见性和原子性。

4. ThreadLocal 有什么用？项目中 TenantContextHolder 用了 ThreadLocal，在多线程池场景下有什么问题？如何解决？

    **答案：** ThreadLocal 为每个线程维护独立的变量副本。线程池中线程会被复用，不清除 ThreadLocal 会导致下个请求读到上一个请求的数据。项目用 TransmittableThreadLocal（TTL）解决，请求结束时在 Filter 中 clear()。

5. 为什么要用 CAS？相比 synchronized 有什么好处？项目中哪里用到了 CAS？

    **答案：** CAS 是无锁并发，不需要线程挂起和恢复，开销比 synchronized 小。缺点是自旋占用 CPU。项目中雪花算法用 AtomicLong 的 CAS 控制 sequence 递增，高并发下性能优于加锁。

6. AtomicInteger 的 incrementAndGet 为什么是线程安全的？它和普通 int++ 有什么区别？

    **答案：** AtomicInteger 底层基于 CAS（Compare-And-Swap）实现，`incrementAndGet` 在硬件级别保证"读-改-写"原子完成，无需加锁。普通 `int++` 是三步操作，多线程下会出现丢失更新。项目中雪花算法就用 AtomicLong 保证 sequence 递增的线程安全。
