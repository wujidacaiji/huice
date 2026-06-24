package com.huice.study.setting.domain.repository;

import com.huice.study.setting.domain.model.entity.WarehouseWorker;

import java.util.List;

/**
 * 仓管员仓储接口 —— DDD 仓储模式（Repository Pattern）。
 *
 * 仓储（Repository）的作用：
 *   领域层通过接口定义"我需要的持久化操作"，不关心底层是 MyBatis、JPA 还是 JDBC。
 *   ★ 核心原则：领域层依赖接口（抽象），不依赖实现（具体）。
 *
 * DDD 四层架构：
 *   Interfaces（控制器/VO） → Application（应用服务） → Domain（领域服务/仓储接口） → Infrastructure（Mapper/RepositoryImpl）
 *   ★ 箭头表示依赖方向：外层依赖内层，内层不依赖外层。
 *
 * 学习 Repository Pattern：https://martinfowler.com/eaaCatalog/repository.html
 * 学习 DDD 分层架构：https://www.baeldung.com/clean-architecture-ddd-spring
 */
public interface IWarehouseWorkerRepository {

    /**
     * 根据仓库 ID 查询所有仓管员。
     * 返回 List<WarehouseWorker> —— List 是有序集合，可重复。
     * 领域层使用 WarehouseWorker（领域实体），而非 WarehouseWorkerEntity（数据实体）。
     */
    List<WarehouseWorker> findByWarehouseId(Long warehouseId);

    /**
     * 批量保存（新增）。
     * void 返回类型：方法不返回结果，只执行操作。
     */
    void saveBatch(List<WarehouseWorker> workers);

    /**
     * 批量更新。
     * 参数是 List<WarehouseWorker> —— 遍历列表，逐条或分批执行 UPDATE。
     */
    void updateBatch(List<WarehouseWorker> workers);

    /**
     * 根据仓库 ID 删除所有相关仓管员记录。
     */
    void deleteByWarehouseId(Long warehouseId);

    /**
     * 根据 ID 列表批量删除。
     */
    void deleteByIds(List<Long> ids);
}