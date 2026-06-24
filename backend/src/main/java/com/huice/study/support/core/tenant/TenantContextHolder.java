package com.huice.study.support.core.tenant;

import com.alibaba.ttl.TransmittableThreadLocal;
import org.apache.commons.lang3.StringUtils;

/**
 * 租户上下文持有器，使用 ThreadLocal 在当前线程中传递租户信息。
 */
// TenantContextHolder —— 租户上下文的"持有者"
// 核心思想：用一个静态 ThreadLocal 变量，在当前线程中保存租户信息
// 这样整个请求链路中（Controller → Service → DAO）都可以通过
// TenantContextHolder.getTenantId() 获取当前用户/租户，无需在方法参数中层层传递
// 参考：https://docs.oracle.com/javase/8/docs/api/java/lang/ThreadLocal.html
public class TenantContextHolder {
    // ThreadLocal<TenantContext> —— 线程局部变量
    // 每个线程有自己的"独立副本"：线程 A 设置的值，线程 B 读不到
    // 作用：一个 HTTP 请求由一个线程处理，所以用 ThreadLocal 在该线程内共享请求上下文
    //
    // TransmittableThreadLocal —— 阿里巴巴开源的增强版 ThreadLocal
    // 解决的问题：ThreadLocal 在"线程池"场景下会"丢数据"
    // 比如：线程 A 设置 userId=123，提交任务到线程池，线程池用线程 B 执行，
    // 线程 B 的 ThreadLocal 没有 userId，于是丢了。
    // TTL 会自动把父线程的上下文"传递"给子线程/线程池中的线程。
    // 参考：https://github.com/alibaba/transmittable-thread-local
    private static final ThreadLocal<TenantContext> CONTEXT = new TransmittableThreadLocal<>();

    public static void set(TenantContext context) {
        CONTEXT.set(context);
    }

    public static TenantContext get() {
        return CONTEXT.get();
    }

    public static String getTenantId() {
        TenantContext context = CONTEXT.get();
        return context != null ? context.getTenantId() : null;
    }

    public static String ensureTenantId() {
        String tenantId = getTenantId();
        if (StringUtils.isEmpty(tenantId)) {
            throw new IllegalStateException("TenantContext is not set");
        }
        return tenantId;
    }

    public static String ensure() {
        return ensureTenantId();
    }

    // clear() —— 清除当前线程的上下文
    // 为什么一定要调用 clear()？
    // ThreadLocal 中存储的引用不会被 JVM 自动回收！
    // 如果不清除，在线程池场景中，这个线程被复用时还保留着上次请求的租户信息
    // 更严重的是：如果不清除，ThreadLocal 中的对象永远无法被 GC（垃圾回收），导致 OOM（内存溢出）
    // 所以 clear() 必须在每个请求结束时调用（通常在 Filter 的 finally 块中）
    // 参考：https://www.baeldung.com/java-threadlocal-memory-leak
    public static void clear() {
        CONTEXT.remove();
    }

    // doWithContext(context, runnable) —— "模板方法模式"的典型实现
    // 它做的事情：保存旧上下文 → 设置新上下文 → 执行业务 → 恢复旧上下文
    // 这确保了：在 runnable 执行期间上下文是正确的，执行完后无论成功还是异常都恢复原状
    // 关键点：finally 块保证"一定执行恢复逻辑"（即使 runnable.run() 抛异常）
    // 参考：https://refactoring.guru/design-patterns/template-method
    public static void doWithContext(TenantContext context, Runnable runnable) {
        TenantContext previous = get();
        try {
            set(context);
            runnable.run();
        } finally {
            if (previous != null) {
                set(previous);
            } else {
                clear();
            }
        }
    }
}
