package com.huice.study.setting.repository;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huice.study.setting.domain.model.entity.Warehouse;
import com.huice.study.setting.domain.repository.IWarehouseRepository;
import com.huice.study.setting.domain.model.query.WarehouseQuery;
import com.huice.study.setting.domain.model.types.WarehouseStatus;
import com.huice.study.setting.domain.model.types.WarehouseType;
import com.huice.study.infrastructure.mapper.entity.WarehouseEntity;
import com.huice.study.infrastructure.mapper.IWarehouseMapper;
import com.huice.study.support.core.tenant.TenantContextHolder;
import org.springframework.stereotype.Repository;

import javax.annotation.Resource;

/**
 * 仓库 Repository 实现，在领域对象和数据实体之间做转换。
 */
// @Repository：Spring 数据访问层注解（DAO层）
// 作用：1) 标记为 Bean 让 Spring 自动扫描注册  2) Spring 会自动转换数据库异常（如 SQLException）
//     为 Spring 的 DataAccessException（统一异常体系）
// 学习 Spring 数据访问：https://docs.spring.io/spring-framework/reference/data-access/dao.html
@Repository
public class WarehouseRepositoryImpl implements IWarehouseRepository {

    @Resource
    private IWarehouseMapper warehouseMapper;

    @Override
    public IPage<Warehouse> findPage(WarehouseQuery query) {
        // 多租户（Multi-Tenancy）：从当前请求线程中获取租户 ID，确保只能操作自己租户的数据
        // TenantContextHolder 使用 ThreadLocal 存储租户 ID（每个请求线程独立）
        // ensureTenantId()：如果当前线程没有租户 ID 会抛出异常，防止"忘记设置租户"
        // 学习多租户设计：https://martinfowler.com/articles/multi-tenant-common-approaches.html
        String tenantId = TenantContextHolder.ensureTenantId();
        // MyBatis Plus 分页：Page<>(currentPage, pageSize)，底层自动拼接 LIMIT 和 COUNT 语句
        // 无需手写 SQL 分页逻辑
        // 学习 MyBatis Plus 分页：https://baomidou.com/pages/97710a/
        Page<WarehouseEntity> page = new Page<>(query.getCurrentPage(), query.getPageSize());
        IPage<WarehouseEntity> entityPage = warehouseMapper.selectPageByConditions(page, query, tenantId);
        // IPage.convert(转换函数)：MyBatis Plus 的内置方法，将 Page<Entity> → Page<Domain>
        // this::toDomain 是"方法引用"，等价于 entity -> toDomain(entity)
        // 学习 IPage.convert()：https://baomidou.com/pages/297cea/#convert
        return entityPage.convert(this::toDomain);
    }

    @Override
    public Warehouse findById(Long id) {
        String tenantId = TenantContextHolder.ensureTenantId();
        WarehouseEntity entity = warehouseMapper.selectByIdAndTenantId(id, tenantId);
        if (entity == null) {
            return null;
        }
        return toDomain(entity);
    }

    @Override
    public Long save(Warehouse warehouse) {
        String tenantId = TenantContextHolder.ensureTenantId();
        WarehouseEntity entity = toEntity(warehouse);
        entity.setTenantId(tenantId);
        warehouseMapper.insert(entity);
        return entity.getId();
    }

    @Override
    public void update(Warehouse warehouse) {
        String tenantId = TenantContextHolder.ensureTenantId();
        WarehouseEntity entity = toEntity(warehouse);
        warehouseMapper.updateByIdAndTenantId(entity, tenantId);
    }

    @Override
    public void deleteById(Long id) {
        String tenantId = TenantContextHolder.ensureTenantId();
        warehouseMapper.deleteByIdAndTenantId(id, tenantId);
    }

    // toDomain()：数据库实体（Entity）→ 领域对象（Domain）
    // 这是 Repository 的核心职责："数据转换器"——在数据库表和 Java 业务模型之间搭桥
    // 转换要点：数据库字段（int）→ 领域枚举（Enum），从 int code 还原为有业务含义的枚举值
    // 学习 DDD Repository 模式：https://martinfowler.com/eaaCatalog/repository.html
    private Warehouse toDomain(WarehouseEntity entity) {
        Warehouse warehouse = new Warehouse();
        warehouse.setId(entity.getId());
        warehouse.setTenantId(entity.getTenantId());
        warehouse.setWarehouseCode(entity.getWarehouseCode());
        warehouse.setWarehouseName(entity.getWarehouseName());
        // int → 枚举逆转换：数据库存的是 int（如 1），这里用 WarehouseType.fromCode(1) 转回枚举对象
        // fromCode() 是枚举中的静态查找方法（遍历枚举值找到 code 匹配的）
        // 学习 Java 枚举：https://docs.oracle.com/javase/tutorial/java/javaOO/enum.html
        warehouse.setWarehouseType(WarehouseType.fromCode(entity.getWarehouseType()));
        warehouse.setContactName(entity.getContactName());
        warehouse.setContactMobile(entity.getContactMobile());
        warehouse.setProvince(entity.getProvince());
        warehouse.setCity(entity.getCity());
        warehouse.setDistrict(entity.getDistrict());
        warehouse.setAddress(entity.getAddress());
        // 枚举转换同上：数据库存 int，通过 fromCode() 转为 WarehouseStatus 枚举
        warehouse.setStatus(WarehouseStatus.fromCode(entity.getStatus()));
        warehouse.setRemark(entity.getRemark());
        warehouse.setSort(entity.getSort());
        warehouse.setCreateTime(entity.getCreateTime());
        warehouse.setUpdateTime(entity.getUpdateTime());
        return warehouse;
    }

    // toEntity()：领域对象（Domain）→ 数据库实体（Entity）
    // 与 toDomain 相反的方向：把业务模型"拍平"为数据库表结构
    // 枚举 → int：把有业务含义的枚举转成数据库能存的数字（或字符串）
    private WarehouseEntity toEntity(Warehouse warehouse) {
        WarehouseEntity entity = new WarehouseEntity();
        entity.setId(warehouse.getId());
        entity.setTenantId(warehouse.getTenantId());
        entity.setWarehouseCode(warehouse.getWarehouseCode());
        entity.setWarehouseName(warehouse.getWarehouseName());
        // 枚举 → int null-safe 转换：如果枚举不为 null 则取它的 code 值，否则存入 null
        // 为什么不用 warehouse.getWarehouseType().getCode() 直接取？—— 因为枚举可能为 null
        // 三目运算符 ? : 是 Java 的简洁条件判断
        entity.setWarehouseType(warehouse.getWarehouseType() != null ? warehouse.getWarehouseType().getCode() : null);
        entity.setContactName(warehouse.getContactName());
        entity.setContactMobile(warehouse.getContactMobile());
        entity.setProvince(warehouse.getProvince());
        entity.setCity(warehouse.getCity());
        entity.setDistrict(warehouse.getDistrict());
        entity.setAddress(warehouse.getAddress());
        entity.setStatus(warehouse.getStatus() != null ? warehouse.getStatus().getCode() : null);
        entity.setRemark(warehouse.getRemark());
        entity.setSort(warehouse.getSort());
        entity.setCreateTime(warehouse.getCreateTime());
        entity.setUpdateTime(warehouse.getUpdateTime());
        return entity;
    }
}