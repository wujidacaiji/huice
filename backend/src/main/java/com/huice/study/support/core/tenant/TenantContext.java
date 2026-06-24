package com.huice.study.support.core.tenant;

/**
 * 租户上下文接口，定义当前请求的租户信息。
 */
public interface TenantContext {
    String getTenantId();  // 租户 ID，标识数据属于哪个客户（多租户隔离的核心字段）

    String getUserId();    // 当前操作用户 ID

    String getUserName();  // 当前操作用户名称

    String getSessionId(); // 会话 ID，用于追踪本次登录会话

    String getTraceId();   // 链路追踪 ID，用于分布式日志串联（一次请求的全局唯一标识）
}
