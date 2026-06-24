package com.huice.study.setting.repository;

import com.huice.study.setting.domain.model.entity.WarehouseLog;
import com.huice.study.setting.domain.repository.IWarehouseLogRepository;
import com.huice.study.infrastructure.mapper.entity.WarehouseLogEntity;
import com.huice.study.infrastructure.mapper.IWarehouseLogMapper;
import com.huice.study.support.core.IdGenerator;
import com.huice.study.support.core.tenant.TenantContextHolder;
import org.springframework.stereotype.Repository;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 仓库日志 Repository 实现，在领域对象和数据实体之间做转换。
 */
@Repository
public class WarehouseLogRepositoryImpl implements IWarehouseLogRepository {

    @Resource
    private IWarehouseLogMapper warehouseLogMapper;

    @Override
    public List<WarehouseLog> findByWarehouseId(Long warehouseId) {
        String tenantId = TenantContextHolder.ensureTenantId();
        List<WarehouseLogEntity> entities = warehouseLogMapper.selectByWarehouseId(warehouseId, tenantId);
        // Stream API：将 List<Entity> 转为 List<Domain>
        // .stream() → 开启流处理管道
        // .map(this::toDomain) → 每个 Entity 逐一调用 toDomain() 转为 Domain 对象
        // .collect(Collectors.toList()) → 收集结果到新的 List
        // 这行代码等价于传统 for 循环：for(WarehouseLogEntity e : entities) { list.add(toDomain(e)); }
        // 学习 Stream API：https://docs.oracle.com/javase/tutorial/collections/streams/
        return entities.stream().map(this::toDomain).collect(Collectors.toList());
    }

    @Override
    public void save(WarehouseLog log) {
        String tenantId = TenantContextHolder.ensureTenantId();
        WarehouseLogEntity entity = toEntity(log);
        entity.setTenantId(tenantId);
        // IdGenerator.nextId()：分布式 ID 生成器（通常基于雪花算法 Snowflake）
        // 为什么不用 MySQL 自增 ID？
        //   1) 分布式部署时，多个数据库实例各自自增会产生重复 ID
        //   2) Snowflake ID 包含时间戳，可以按创建时间排序
        //   3) 无需等待数据库返回自增 ID，性能更好
        // 学习分布式 ID 方案：https://en.wikipedia.org/wiki/Snowflake_ID
        entity.setId(IdGenerator.nextId());
        entity.setCreateTime(LocalDateTime.now());
        warehouseLogMapper.insert(entity);
    }

    @Override
    public void deleteByWarehouseId(Long warehouseId) {
        String tenantId = TenantContextHolder.ensureTenantId();
        warehouseLogMapper.deleteByWarehouseId(warehouseId, tenantId);
    }

    private WarehouseLog toDomain(WarehouseLogEntity entity) {
        WarehouseLog log = new WarehouseLog();
        log.setId(entity.getId());
        log.setTenantId(entity.getTenantId());
        log.setWarehouseId(entity.getWarehouseId());
        log.setOperator(entity.getOperator());
        log.setMessage(entity.getMessage());
        log.setCreateTime(entity.getCreateTime());
        return log;
    }

    private WarehouseLogEntity toEntity(WarehouseLog log) {
        WarehouseLogEntity entity = new WarehouseLogEntity();
        entity.setId(log.getId());
        entity.setTenantId(log.getTenantId());
        entity.setWarehouseId(log.getWarehouseId());
        entity.setOperator(log.getOperator());
        entity.setMessage(log.getMessage());
        entity.setCreateTime(log.getCreateTime());
        return entity;
    }
}