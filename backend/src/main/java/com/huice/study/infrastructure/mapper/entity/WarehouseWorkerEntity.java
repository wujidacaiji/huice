package com.huice.study.infrastructure.mapper.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 仓管员数据库实体 —— 一张数据库表的"映射"。
 *
 * 这个类 = 数据库表 cfg_warehouse_worker 的一行记录在 Java 中的表示。
 * 每个字段对应表的一个列，每条记录对应这个类的一个实例（对象）。
 *
 * 关键注解：
 *   @TableName("cfg_warehouse_worker") —— 告诉 MyBatis-Plus 这个类对应哪张表。
 *     如果不写，默认用类名小写驼峰转下划线（如 WarehouseWorkerEntity → warehouse_worker_entity）。
 *   @TableId —— 标记主键字段。type = IdType.ASSIGN_ID 表示由程序（IdGenerator）赋值 ID，
 *     而不是依赖数据库自增。好处：分布式环境下 ID 唯一，不存在自增 ID 冲突问题。
 *     IdType 可选值：AUTO(自增) / ASSIGN_ID(雪花算法) / INPUT(手动输入) 等。
 *
 * 学习 MyBatis-Plus 注解：https://baomidou.com/pages/223848/
 * Serializable 接口：https://docs.oracle.com/javase/8/docs/api/java/io/Serializable.html
 */
@Getter
@Setter
@TableName("cfg_warehouse_worker")
public class WarehouseWorkerEntity implements Serializable {

    // ★ serialVersionUID：Serializable 的版本号。
    //   反序列化时 JVM 用这个号验证类版本一致性，不一致会抛 InvalidClassException。
    //   不管用不用序列化，MyBatis-Plus 的实体类惯例上都会加。
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    // ★ Long 类型：数据库 bigint 映射 Java Long（包装类型，可接受 null）。
    //   用 long（基本类型）不行——数据库字段可能为 NULL，基本类型不能是 null。
    private Long warehouseId;

    private String workerNo;      // 工号

    private String workerName;    // 姓名

    // ★ Integer：数据库 int 映射 Java Integer。年龄用包装类型，允许 null（未知年龄）。
    private Integer age;

    // ★ LocalDate：Java 8 日期类型，只含年月日（无时分秒）。
    //   相比 java.util.Date：更清晰，线程安全，不可变。
    //   学习 Java 8 日期时间 API：https://www.baeldung.com/java-8-date-time-intro
    private LocalDate hireDate;   // 入职日期

    // ★ BigDecimal：金额计算的"唯一正确类型"。
    //   为什么不用 double/float？—— 浮点数有精度误差（0.1+0.2≠0.3），
    //   金额计算一分都不能差，必须用 BigDecimal。
    //   学习 BigDecimal：https://www.baeldung.com/java-bigdecimal-basics
    private BigDecimal baseSalary;           // 基本工资

    private BigDecimal performanceSalary;    // 绩效工资

    // ★ LocalDateTime：含日期+时间，如 2025-05-27 14:30:00
    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}