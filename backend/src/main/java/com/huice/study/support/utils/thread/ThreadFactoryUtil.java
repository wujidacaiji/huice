package com.huice.study.support.utils.thread;

import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 线程工厂工具类，创建有名字的线程方便排查问题。
 */
public final class ThreadFactoryUtil {
    // ======== 构建自定义 ThreadFactory ========
    // ThreadFactory 是 Java 并发包（java.util.concurrent）中的函数式接口
    // 用于创建线程，是 Executors.newFixedThreadPool() 等线程池创建线程的底层机制
    // 学习链接：https://www.baeldung.com/java-threadfactory
    public static ThreadFactory build(String prefix) {
        return new ThreadFactory() {
            // AtomicInteger：原子整数，线程安全的计数器
            // 原理：底层使用 CAS（Compare-And-Swap）无锁算法
            // volatile 只能保证可见性，不能保证原子性
            // i++ 不是原子操作（读-改-写三步），多线程下会出问题
            // AtomicInteger.incrementAndGet() 能保证原子递增
            // 学习链接：https://www.baeldung.com/java-atomic-variables
            private final AtomicInteger threadNo = new AtomicInteger(0);

            public Thread newThread(Runnable r) {
                // 自定义线程名：prefix-1, prefix-2, prefix-3, ...
                // 例：build("file-upload") → 线程名 "file-upload-1"
                String threadName = prefix + "-" + threadNo.incrementAndGet();

                Thread t = new Thread(r, threadName);
                // ======== 守护线程 vs 用户线程 ========
                // 守护线程（daemon）：JVM 不会等待守护线程结束再退出
                // 用户线程（user）：JVM 等待所有用户线程都结束才退出
                // 某些框架（如 Tomcat）创建的线程默认是守护线程
                // 这里确保线程是用户线程，防止 JVM 提前退出导致任务中断
                if (t.isDaemon()) {
                    t.setDaemon(false);
                }
                // 保持默认优先级（5），避免因优先级问题导致的线程调度不公平
                if (t.getPriority() != Thread.NORM_PRIORITY) {
                    t.setPriority(Thread.NORM_PRIORITY);
                }

                return t;
            }
        };
    }
}