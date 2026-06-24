package com.huice.study.support.lock;

import com.huice.study.support.core.tenant.TenantContextHolder;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

/**
 * 基于 Redisson 的分布式锁实现。
 */
@Slf4j // 自动生成 log 字段（private static final Logger log）
@Component
public class DistributedObjectLock implements IDistributedObjectLock {

    private static final String LOCK_KEY_PREFIX = "lock:";
    private static final String LOCK_KEY_SEPARATOR = ":";

    // ======== Redisson Client 注入 ========
    // @Resource 是 Java 注解，由 Spring 框架在运行时注入依赖
    // RedissonClient 是 Redisson 框架的核心入口，通过它创建分布式锁（RLock）
    // 学习链接：https://github.com/redisson/redisson/wiki/8.-distributed-locks-and-synchronizers
    @Resource
    private RedissonClient redissonClient;

    @Override
    public ISingleObjectLocker lock(String type, Long id) {
        return lock(type, String.valueOf(id));
    }

    @Override
    public ISingleObjectLocker lock(String type, String id) {
        return tryLock(type, id, -1, -1);
    }

    @Override
    public ISingleObjectLocker tryLock(String type, Long id, long waitTime, long leaseTime) {
        return tryLock(type, String.valueOf(id), waitTime, leaseTime);
    }

    @Override
    public ISingleObjectLocker tryLock(String type, String id, long waitTime, long leaseTime) {
        // ======== 构建锁的 Redis Key ========
        // TenantContextHolder 从当前请求上下文中获取租户 ID（多租户架构）
        // lockKey 格式：{tenantId}:lock:{type}:{id}
        // 示例：my_tenant:lock:warehouse:42
        // 包含租户 ID 确保不同租户的同 ID 资源互不影响
        String tenantId = TenantContextHolder.ensureTenantId();
        String lockKey = buildLockKey(tenantId, type, id);

        // ======== 获取 Redisson 分布式锁（RLock） ========
        // RLock 实现了 java.util.concurrent.locks.Lock 接口
        // 底层原理：Redis SETNX + Lua 脚本保证原子性
        // 可重入：同一线程可以多次 lock 而不会死锁
        // 学习链接：https://redis.io/docs/latest/develop/use/patterns/distributed-locks/
        RLock rLock = redissonClient.getLock(lockKey);
        boolean locked = false;

        // ======== tryLock(waitTime, leaseTime, TimeUnit) 参数详解 ========
        // waitTime：获取锁的最大等待时间（毫秒/秒），超过则放弃，返回 false
        // leaseTime：锁的自动释放时间，超时后锁自动释放（防死锁）
        //
        // 关键点：当 leaseTime = -1 时，启用"看门狗"（Watchdog）机制
        // 看门狗：后台线程每隔 10 秒检查一次，如果业务还在执行就自动续期 30 秒
        // 这样即使业务执行时间超过预期，锁也不会提前释放
        // 参考：https://github.com/redisson/redisson/wiki/8.-distributed-locks-and-synchronizers
        try {
            if (waitTime <= 0 && leaseTime <= 0) {
                // 阻塞等待直到获取锁，使用看门狗自动续期
                locked = rLock.tryLock(0, -1, java.util.concurrent.TimeUnit.SECONDS);
            } else if (waitTime > 0 && leaseTime <= 0) {
                // 在 waitTime 秒内尝试获取锁，使用看门狗自动续期
                locked = rLock.tryLock(waitTime, -1, java.util.concurrent.TimeUnit.SECONDS);
            } else {
                // 有明确的 leaseTime，不启用看门狗，超时后锁自动释放
                locked = rLock.tryLock(waitTime, leaseTime, java.util.concurrent.TimeUnit.SECONDS);
            }
        } catch (InterruptedException e) {
            // ======== 中断异常处理 ========
            // 当线程在等待锁的过程中被其他线程 interrupt() 打断时抛出此异常
            // Thread.currentThread().interrupt() 恢复中断状态标记
            // 让上层调用代码通过 Thread.interrupted() 或 isInterrupted() 感知中断
            Thread.currentThread().interrupt();
            log.warn("获取分布式锁被中断, lockKey={}", lockKey, e);
        }

        return new SingleObjectLocker(rLock, locked);
    }

    private String buildLockKey(String tenantId, String type, String id) {
        return tenantId + LOCK_KEY_SEPARATOR + LOCK_KEY_PREFIX + type + LOCK_KEY_SEPARATOR + id;
    }

    // ======== 内部类：单对象锁实现（实现 AutoCloseable） ========
    // 此类实现了 ISingleObjectLocker 接口，该接口继承 AutoCloseable
    // 支持 try-with-resources 语法糖：
    //
    //   try (ISingleObjectLocker locker = lock(...)) {
    //       // 业务代码 ...
    //   }
    //   // 代码块结束时自动调用 close() 释放锁，无需手动写 unlock()
    //
    // 学习链接：https://docs.oracle.com/javase/tutorial/essential/exceptions/tryResourceClose.html
    private static class SingleObjectLocker implements ISingleObjectLocker {
        private final RLock lock;
        private final boolean locked;

        public SingleObjectLocker(RLock lock, boolean locked) {
            this.lock = lock;
            this.locked = locked;
        }

        @Override
        public boolean isFail() {
            return !locked;
        }

        @Override
        public boolean isLocked() {
            return locked && lock.isHeldByCurrentThread();
        }

        // ======== 释放锁（try-with-resources 自动调用） ========
        // 先检查 lock.isHeldByCurrentThread() 再 unlock 的原因：
        // 1. 避免重复释放（锁已经超时自动释放的情况）
        // 2. 避免释放不属于当前线程的锁（安全性）
        @Override
        public void close() {
            if (locked && lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }
}
