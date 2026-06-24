package com.huice.study.setting.domain.model.entity;

import com.huice.study.support.core.IdGenerator;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 仓管员领域实体 —— DDD（领域驱动设计）中的"领域模型"。
 *
 * 与 WarehouseWorkerEntity（数据实体）的区别：
 *   WarehouseWorker    → 业务层使用，包含业务逻辑（如计算总工资）
 *   WarehouseWorkerEntity → 持久层使用，仅字段映射，没有业务方法
 *   ★ 为什么分层？—— 业务逻辑变动时只需改领域层，不影响数据库映射。
 *
 * 学习 DDD（领域驱动设计）：https://martinfowler.com/bliki/AnemicDomainModel.html
 * 学习充血模型 vs 贫血模型：https://www.baeldung.com/hexagonal-architecture-ddd-spring
 */
@Getter
@Setter
public class WarehouseWorker {
    private Long id;
    private Long warehouseId;
    private String workerNo;
    private String workerName;
    private Integer age;
    private LocalDate hireDate;
    private BigDecimal baseSalary;
    private BigDecimal performanceSalary;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    /**
     * 初始化默认值（在创建新仓管员时调用）。
     * initDefaults 约定：创建对象后、保存数据库前，调用此方法补全默认值。
     * 这样前端传参时某些字段可以不传，由后端兜底。
     */
    public void initDefaults() {
        if (this.id == null) {
            this.id = IdGenerator.nextId();
        }
        // BigDecimal.ZERO：BigDecimal 的常量，等于 new BigDecimal("0")。
        // 使用常量而非 new BigDecimal(0) 的好处：复用同一对象，节省内存。
        if (this.baseSalary == null) {
            this.baseSalary = BigDecimal.ZERO;
        }
        if (this.performanceSalary == null) {
            this.performanceSalary = BigDecimal.ZERO;
        }

        this.setCreateTime(LocalDateTime.now());
        this.setUpdateTime(LocalDateTime.now());
    }

    /**
     * 计算总工资 = 基本工资 + 绩效工资。
     * 这是一个"行为"，论证为什么叫"充血模型"——实体不只是 getter/setter 的数据容器，
     * 还可以包含业务方法。相反，只有 getter/setter 的叫"贫血模型"。
     *
     * BigDecimal.add()：加法运算，返回新的 BigDecimal（不可变，原对象不变）。
     * 参考：https://docs.oracle.com/javase/8/docs/api/java/math/BigDecimal.html
     */
    public BigDecimal computeTotalSalary() {
        BigDecimal base = this.baseSalary != null ? this.baseSalary : BigDecimal.ZERO;
        BigDecimal perf = this.performanceSalary != null ? this.performanceSalary : BigDecimal.ZERO;
        return base.add(perf);
    }
}