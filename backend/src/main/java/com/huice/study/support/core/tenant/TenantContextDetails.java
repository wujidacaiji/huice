package com.huice.study.support.core.tenant;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

/**
 * 租户上下文详情，TenantContext 接口的实现类。
 */
@Getter // 自动生成所有字段的 getter 方法
@Setter // 自动生成所有字段的 setter 方法
@Builder // 自动生成 Builder 链式构造方法
public class TenantContextDetails implements TenantContext {
    private String tenantId;
    private String userId;
    private String userName;
    private String sessionId;
    private String traceId;
}
