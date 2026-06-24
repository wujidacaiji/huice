package com.huice.study.support.lock;

/**
 * 分布式对象锁接口，定义获取分布式锁的契约。
 */
public interface IDistributedObjectLock {

    ISingleObjectLocker lock(String type, Long id);

    ISingleObjectLocker lock(String type, String id);

    ISingleObjectLocker tryLock(String type, Long id, long waitTime, long leaseTime);

    ISingleObjectLocker tryLock(String type, String id, long waitTime, long leaseTime);
}
