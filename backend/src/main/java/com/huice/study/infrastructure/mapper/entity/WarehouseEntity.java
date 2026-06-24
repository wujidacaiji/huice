package com.huice.study.infrastructure.mapper.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 仓库数据实体，与数据库表 cfg_warehouse 一一对应。
 */
@Getter // 自动生成所有字段的 getter 方法
@Setter // 自动生成所有字段的 setter 方法
@TableName("cfg_warehouse")
public class WarehouseEntity implements Serializable {

    // serialVersionUID：Java 序列化时用来验证版本一致性。
    // 如果反序列化时 class 的 UID 不一致会抛出 InvalidClassException。
    // 参考：https://docs.oracle.com/javase/8/docs/api/java/io/Serializable.html
    private static final long serialVersionUID = 1L;

    // @TableId 标记主键字段，value = "id" 对应数据库列名。
    // IdType.ASSIGN_ID：使用雪花算法（Snowflake）生成全局唯一 ID。
    // 雪花算法生成的 ID 是 64 位 long，趋势递增，适合分布式场景。
    // 参考：https://baomidou.com/annotations/tableId/
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    // 租户 ID：多租户（SaaS）场景中，用此字段区分不同租户的数据。
    // 查询时 WHERE tenant_id = #{tenantId}，确保租户间数据隔离。
    private String tenantId;

    // 以下字段与 cfg_warehouse 表的列名一一映射。
    // MyBatis Plus 默认使用"驼峰→下划线"命名转换：
    // warehouseCode → warehouse_code。参考：https://baomidou.com/guides/auto-fill/
    private String warehouseCode;

    private String warehouseName;

    // Integer 是包装类型，可以赋 null。
    // 如果数据库 warehouse_type 列允许 NULL，用基本类型 int（默认 0）会丢失 null 语义。
    private Integer warehouseType;

    private String contactName;

    private String contactMobile;

    private String province;

    private String city;

    private String district;

    private String address;

    private Integer status;

    private String remark;

    private Integer sort;

    // LocalDateTime：Java 8 引入的时间类型，对应 MySQL 的 DATETIME/TIMESTAMP。
    // 相比旧的 java.util.Date，LocalDateTime 不可变、线程安全、API 更清晰。
    // 参考：https://docs.oracle.com/javase/tutorial/datetime/iso/datetime.html
    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
