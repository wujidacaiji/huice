package com.huice.study.setting.repository;

import com.huice.study.infrastructure.mapper.IWarehouseWorkerMapper;
import com.huice.study.infrastructure.mapper.entity.WarehouseWorkerEntity;
import com.huice.study.setting.domain.model.entity.WarehouseWorker;
import com.huice.study.setting.domain.repository.IWarehouseWorkerRepository;
import org.springframework.stereotype.Repository;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 仓管员仓储实现 —— 实现了 IWarehouseWorkerRepository 接口。
 *
 * @Repository 注解：
 *   与 @Service 类似，告诉 Spring 这是一个"仓储"组件，Spring 会管理其生命周期。
 *   ★ 为什么要有 @Repository？—— 让 Spring 能自动扫描并注入它。
 *
 * ★ 这个类的核心职责：领域对象（WarehouseWorker）↔ 数据实体（WarehouseWorkerEntity）的转换。
 *   为什么需要转换？
 *     领域对象：纯 Java POJO，不含任何框架注解，可被任何层使用。
 *     数据实体：含 @TableName/@TableId 等 MyBatis-Plus 注解，与框架强耦合。
 *   ★ 领域层不依赖框架，这是"整洁架构"的核心思想。
 * 学习 @Repository 注解：https://docs.spring.io/spring-framework/reference/core/beans/annotation-config/bean-annotations.html
 */
@Repository
public class WarehouseWorkerRepositoryImpl implements IWarehouseWorkerRepository {

    @Resource
    private IWarehouseWorkerMapper warehouseWorkerMapper;

    @Override
    public List<WarehouseWorker> findByWarehouseId(Long warehouseId) {
        // MyBatis Mapper 返回的是 Entity（数据实体），转成 Domain（领域对象）再返回。
        List<WarehouseWorkerEntity> entities = warehouseWorkerMapper.selectByWarehouseId(warehouseId);
        if (entities == null || entities.isEmpty()) {
            return new ArrayList<>();
        }
        List<WarehouseWorker> workers = new ArrayList<>();
        for (WarehouseWorkerEntity entity : entities) {
            workers.add(toDomain(entity));
        }
        return workers;
    }

    @Override
    public void saveBatch(List<WarehouseWorker> workers) {
        if (workers == null || workers.isEmpty()) {
            return;
        }
        // Domain → Entity 转换后，调用 Mapper 写数据库。
        List<WarehouseWorkerEntity> entities = new ArrayList<>();
        for (WarehouseWorker worker : workers) {
            entities.add(toEntity(worker));
        }
        warehouseWorkerMapper.batchInsert(entities);
    }

    @Override
    public void updateBatch(List<WarehouseWorker> workers) {
        if (workers == null || workers.isEmpty()) {
            return;
        }
        for (WarehouseWorker worker : workers) {
            WarehouseWorkerEntity entity = toEntity(worker);
            entity.setUpdateTime(LocalDateTime.now());
            // ★ MyBatis-Plus 内置方法：根据主键 ID 更新非空字段。
            // 不需要写 SQL，BaseMapper 自带 updateById。
            warehouseWorkerMapper.updateById(entity);
        }
    }

    @Override
    public void deleteByWarehouseId(Long warehouseId) {
        warehouseWorkerMapper.deleteByWarehouseId(warehouseId);
    }

    @Override
    public void deleteByIds(List<Long> ids) {
        if (ids != null && !ids.isEmpty()) {
            warehouseWorkerMapper.deleteByIds(ids);
        }
    }

    /**
     * Entity → Domain 转换（数据库行 → 业务对象）。
     * 每个字段逐一手动 set——虽然啰嗦，但最清晰、最可控、最易调试。
     * ★ 为什么不直接用 BeanUtils.copyProperties()？
     *   偶尔字段名不一样会静默失败，手写虽然代码多，但绝对不会出错。
     */
    private WarehouseWorker toDomain(WarehouseWorkerEntity entity) {
        WarehouseWorker worker = new WarehouseWorker();
        worker.setId(entity.getId());
        worker.setWarehouseId(entity.getWarehouseId());
        worker.setWorkerNo(entity.getWorkerNo());
        worker.setWorkerName(entity.getWorkerName());
        worker.setAge(entity.getAge());
        worker.setHireDate(entity.getHireDate());
        worker.setBaseSalary(entity.getBaseSalary());
        worker.setPerformanceSalary(entity.getPerformanceSalary());
        worker.setCreateTime(entity.getCreateTime());
        worker.setUpdateTime(entity.getUpdateTime());
        return worker;
    }

    /**
     * Domain → Entity 转换（业务对象 → 数据库行）。
     */
    private WarehouseWorkerEntity toEntity(WarehouseWorker worker) {
        WarehouseWorkerEntity entity = new WarehouseWorkerEntity();
        entity.setId(worker.getId());
        entity.setWarehouseId(worker.getWarehouseId());
        entity.setWorkerNo(worker.getWorkerNo());
        entity.setWorkerName(worker.getWorkerName());
        entity.setAge(worker.getAge());
        entity.setHireDate(worker.getHireDate());
        entity.setBaseSalary(worker.getBaseSalary());
        entity.setPerformanceSalary(worker.getPerformanceSalary());
        entity.setCreateTime(worker.getCreateTime());
        entity.setUpdateTime(worker.getUpdateTime());
        return entity;
    }
}