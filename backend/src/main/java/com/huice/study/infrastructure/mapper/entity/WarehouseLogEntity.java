package com.huice.study.infrastructure.mapper.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 仓库日志数据实体，与数据库表 cfg_warehouse_log 一一对应。
 */
@Getter // 自动生成所有字段的 getter 方法
@Setter // 自动生成所有字段的 setter 方法
@TableName("cfg_warehouse_log")
public class WarehouseLogEntity implements Serializable {

    // serialVersionUID：序列化版本号，改了类结构（增/删字段）需要同步更新此值。
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    // 租户 ID：每个租户只能看到自己的日志，避免数据泄露。
    private String tenantId;

    // 关联的仓库 ID：与 cfg_warehouse 表的主键对应，通过外键观念关联两张表。
    private Long warehouseId;

    // 操作人：记录"谁"做了这个操作，用于审计追踪。
    private String operator;

    // 操作消息：描述了"做了什么"，如"更新了仓库名称"。
    private String message;

    // 创建时间：记录操作发生的时间戳，写入后一般不再修改。
    // 通常由 MySQL 的 DEFAULT CURRENT_TIMESTAMP 设置，或由 Java 代码写入。
    private LocalDateTime createTime;
}
