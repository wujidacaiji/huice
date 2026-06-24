package com.huice.study.setting.domain.model.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 仓库操作日志领域实体。
 */
@Getter // 自动生成所有字段的 getter 方法
@Setter // 自动生成所有字段的 setter 方法
public class WarehouseLog {
    private Long id;         // ★ Long（大写 L）是引用类型，可以存 null
                             //   long（小写）是基本类型，默认 0，不能为 null
                             //   因为数据库 id 自动生成前为 null，所以用 Long
    private String tenantId; // String 也是引用类型，初始值 null
    private Long warehouseId;
    private String operator;
    private String message;
    private LocalDateTime createTime; // ★ Java 8 新时间类型，线程安全
}
