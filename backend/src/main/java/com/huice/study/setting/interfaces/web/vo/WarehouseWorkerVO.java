package com.huice.study.setting.interfaces.web.vo;

import com.huice.study.setting.domain.model.entity.WarehouseWorker;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 仓管员视图对象（VO）—— 接口层与前端之间的数据契约。
 *
 * VO 的作用（View Object）：
 *   ① 隔离领域模型（WarehouseWorker）与前端展示格式
 *   ② 可以做数据脱敏、格式转换、字段裁剪
 *   ③ 接口变更时只改 VO，不改领域层
 *
 * ★ 为什么要有 of() 和 toDomain() 双向转换？
 *   接口接收前端的 VO，转成领域对象去处理；处理完后转成 VO 返回给前端。
 *   这种"转换"在 DDD 中叫"防腐层（Anti-Corruption Layer）"。
 *   学习防腐层：https://docs.microsoft.com/en-us/azure/architecture/patterns/anti-corruption-layer
 */
@Getter
@Setter
public class WarehouseWorkerVO {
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
     * 领域对象 → VO（用于接口返回给前端）。
     * static 方法：直接 WarehouseWorkerVO.of(worker) 调用，不需要先 new 对象。
     * 这叫做"静态工厂方法"，比构造方法更灵活。
     */
    public static WarehouseWorkerVO of(WarehouseWorker worker) {
        WarehouseWorkerVO vo = new WarehouseWorkerVO();
        vo.setId(worker.getId());
        vo.setWarehouseId(worker.getWarehouseId());
        vo.setWorkerNo(worker.getWorkerNo());
        vo.setWorkerName(worker.getWorkerName());
        vo.setAge(worker.getAge());
        vo.setHireDate(worker.getHireDate());
        vo.setBaseSalary(worker.getBaseSalary());
        vo.setPerformanceSalary(worker.getPerformanceSalary());
        vo.setCreateTime(worker.getCreateTime());
        vo.setUpdateTime(worker.getUpdateTime());
        return vo;
    }

    /**
     * 批量转换 List<WarehouseWorker> → List<WarehouseWorkerVO>。
     * for 循环遍历每个 worker，逐个调用 of() 转换。
     */
    public static List<WarehouseWorkerVO> ofList(List<WarehouseWorker> workers) {
        if (workers == null || workers.isEmpty()) {
            return new ArrayList<>();
        }
        List<WarehouseWorkerVO> voList = new ArrayList<>();
        for (WarehouseWorker worker : workers) {
            voList.add(of(worker));
        }
        return voList;
    }

    /**
     * VO → 领域对象（用于接口接收前端参数后，转给领域层处理）。
     * ★ 接口层（Controller）只跟 VO 打交道，领域层只跟 Domain 对象打交道，
     *   谁都不依赖谁——这就是"分层解耦"。
     */
    public static WarehouseWorker toDomain(WarehouseWorkerVO vo) {
        if (vo == null) {
            return null;
        }
        WarehouseWorker worker = new WarehouseWorker();
        worker.setId(vo.getId());
        worker.setWarehouseId(vo.getWarehouseId());
        worker.setWorkerNo(vo.getWorkerNo());
        worker.setWorkerName(vo.getWorkerName());
        worker.setAge(vo.getAge());
        worker.setHireDate(vo.getHireDate());
        worker.setBaseSalary(vo.getBaseSalary());
        worker.setPerformanceSalary(vo.getPerformanceSalary());
        worker.setCreateTime(vo.getCreateTime());
        worker.setUpdateTime(vo.getUpdateTime());
        return worker;
    }

    /**
     * 批量转换 List<WarehouseWorkerVO> → List<WarehouseWorker>。
     */
    public static List<WarehouseWorker> toDomainList(List<WarehouseWorkerVO> voList) {
        if (voList == null || voList.isEmpty()) {
            return new ArrayList<>();
        }
        List<WarehouseWorker> workers = new ArrayList<>();
        for (WarehouseWorkerVO vo : voList) {
            workers.add(toDomain(vo));
        }
        return workers;
    }
}