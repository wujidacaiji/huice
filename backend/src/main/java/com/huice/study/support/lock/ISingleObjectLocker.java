package com.huice.study.support.lock;

/**
 * 单对象锁接口，实现 AutoCloseable 以支持 try-with-resources 语法。
 */
public interface ISingleObjectLocker extends AutoCloseable {

    boolean isFail();

    boolean isLocked();

    @Override
    void close();
}
