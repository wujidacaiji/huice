package com.huice.study.support.utils;

/**
 * 资源持有器接口，扩展 AutoCloseable 用于 try-with-resources 自动释放资源。
 */
public interface ResourceHolder extends AutoCloseable {
    @Override
    void close();
}
