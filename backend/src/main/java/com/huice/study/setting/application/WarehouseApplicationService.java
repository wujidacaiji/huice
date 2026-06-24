package com.huice.study.setting.application;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.huice.study.setting.domain.model.entity.Warehouse;
import com.huice.study.setting.domain.model.entity.WarehouseLog;
import com.huice.study.setting.domain.model.entity.WarehouseWorker;
import com.huice.study.setting.domain.model.query.WarehouseQuery;
import com.huice.study.setting.domain.repository.IWarehouseRepository;
import com.huice.study.setting.domain.service.WarehouseDomainService;
import com.huice.study.setting.domain.service.WarehouseLogDomainService;
import com.huice.study.setting.domain.service.WarehouseWorkerDomainService;
import com.huice.study.support.core.tenant.TenantContextHolder;
import com.huice.study.support.domain.exception.SystemException;
import com.huice.study.support.lock.IDistributedObjectLock;
import com.huice.study.support.lock.ISingleObjectLocker;
import com.huice.study.infrastructure.lock.WarehouseLockKeys;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;

/**
 * 仓库应用服务 —— 位于 DDD 架构的 Application 层。
 *
 * 应用服务的定位："编排"而非"实现"。
 *   它不写业务逻辑，而是调用领域服务（DomainService）和仓储（Repository）来完成操作。
 *   就像餐厅的经理（应用服务）不亲自做菜（业务逻辑），而是协调厨师（领域服务）和服务员（仓储）。
 *
 * @Slf4j：Lombok 注解，自动生成 log 字段（logger），
 *   可用于打印日志：log.info("xxx") / log.error("xxx")
 *   学习 SLF4J：https://www.baeldung.com/slf4j-with-log4j2-logback
 *
 * @Service：声明为 Spring Bean，由 IoC 容器管理。
 * @Transactional：声明式事务——方法内的所有数据库操作要么全部成功，要么全部回滚。
 *   学习 @Transactional：https://docs.spring.io/spring-framework/reference/data-access/transaction/declarative/annotations.html
 */
@Slf4j
@Service
public class WarehouseApplicationService {

    /**
     * @Resource：依赖注入。Spring 自动把实现类实例注入到这些字段中。
     * ★ 注意：这里只声明了"接口类型"，不关心具体实现。
     *   这叫"面向接口编程"——代码依赖抽象，不依赖具体实现。
     */
    @Resource
    private IWarehouseRepository warehouseRepository;
    @Resource
    private WarehouseDomainService warehouseDomainService;
    @Resource
    private WarehouseWorkerDomainService warehouseWorkerDomainService;
    @Resource
    private WarehouseLogDomainService warehouseLogDomainService;
    // IDistributedObjectLock：分布式锁接口。
    // 用于防止并发操作同一数据（比如两个用户同时修改同一个仓库）。
    // 分布式锁 vs Java synchronized：synchronized 只在本 JVM 有效，
    // 分布式场景下多个服务器同时操作需要"跨 JVM 的锁"。
    // 学习分布式锁：https://redis.io/docs/manual/transactions/#lock
    @Resource
    private IDistributedObjectLock distributedObjectLock;

    /**
     * 分页查询仓库列表。
     * IPage（分页接口）：MyBatis-Plus 的分页封装，包含 total（总数）、records（当前页数据）等。
     * WarehouseQuery：自定义的查询条件对象，封装了"按编码搜索、按状态过滤"等参数。
     */
    public IPage<Warehouse> queryPage(WarehouseQuery query) {
        return warehouseRepository.findPage(query);
    }

    /**
     * 获取单个仓库详情（含仓管员列表）。
     * 这里的逻辑是"组装"——从多个领域服务获取数据后拼装成一个完整的对象返回。
     */
    public Warehouse getWarehouse(Long id) {
        Warehouse warehouse = warehouseDomainService.findById(id);
        if (warehouse != null) {
            // 查到这个仓库后，再去查这个仓库下的所有仓管员，set 到 warehouse 对象中。
            // ★ 这种"查主表 + 查子表"是 1:N 关联查询的常见做法。
            List<WarehouseWorker> workers = warehouseWorkerDomainService.findByWarehouseId(id);
            warehouse.setWorkers(workers);
        }
        return warehouse;
    }

    /**
     * 创建仓库 + 关联的仓管员。
     * @Transactional 保证：create + saveWorkers 要么都成功，要么都回滚。
     * ★ 事务（Transaction）：数据库的"要么全做，要么全不做"。
     *   例如：仓库创建成功但仓管员保存失败 → 事务回滚 → 仓库创建也取消。
     *   学习数据库事务 ACID：https://www.baeldung.com/spring-transactional-propagation-isolation
     */
    @Transactional
    public Long createWarehouse(Warehouse warehouse) {
        warehouseDomainService.createWarehouse(warehouse);
        Long warehouseId = warehouse.getId();
        warehouseWorkerDomainService.saveWorkers(warehouseId, warehouse.getWorkers());
        return warehouseId;
    }

    /**
     * 更新仓库信息 + 仓管员差异更新。
     *
     * try-with-resources（try(…)语法）：
     *   括号里的对象必须实现 AutoCloseable 接口。
     *   作用：try 代码块结束后自动调用 locker.close() 释放锁，不用手动写 finally。
     *   ★ 这是 Java 7 引入的语法糖，避免忘记释放资源导致死锁。
     *   学习 try-with-resources：https://docs.oracle.com/javase/tutorial/essential/exceptions/tryResourceClose.html
     *
     * 操作步骤：
     *   ① 加分布式锁 —— 防止并发更新
     *   ② 查旧数据 —— 对比变化，生成变更记录
     *   ③ 写变更日志 —— 记录谁改了哪个字段、改前改后是什么
     *   ④ 更新仓管员 —— 差异更新（新增/修改/删除）
     */
    @Transactional
    public void updateWarehouse(Long id, Warehouse warehouse) {
        try (ISingleObjectLocker locker = distributedObjectLock.lock(WarehouseLockKeys.WAREHOUSE, id)) {
            if (locker.isFail()) {
                // 获取锁失败：说明另一个请求正在操作同一条记录
                throw new SystemException("LOCK_FAILED", "操作过于频繁，请稍后重试");
            }

            Warehouse existing = warehouseDomainService.findById(id);
            if (existing == null) {
                throw new SystemException("WAREHOUSE_NOT_FOUND", "仓库不存在");
            }

            // 计算新旧差异，生成"仓库名称: 旧→新, 联系人: 旧→新"这样的变更描述
            String changeMessage = warehouseDomainService.computeChangeMessage(existing, warehouse);
            if (StringUtils.isNotBlank(changeMessage)) {
                warehouseDomainService.updateWarehouse(warehouse, id);
                // TenantContextHolder：获取当前登录用户信息（多租户上下文）
                String operator = TenantContextHolder.get().getUserName();
                warehouseLogDomainService.log(id, operator, changeMessage);
            }

            warehouseWorkerDomainService.updateWorkers(id, warehouse.getWorkers());
        }   // ★ try-with-resources：到这里自动释放锁，不管有没有抛异常
    }

    /**
     * 删除仓库 + 关联的仓管员和日志。
     * 删除顺序：先删子表（日志 + 仓管员），再删主表（仓库）。
     * 为什么这个顺序？—— 外键约束：如果数据库有外键，先删主表会违反约束报错。
     */
    @Transactional
    public void deleteWarehouse(Long id) {
        try (ISingleObjectLocker locker = distributedObjectLock.lock(WarehouseLockKeys.WAREHOUSE, id)) {
            if (locker.isFail()) {
                throw new SystemException("LOCK_FAILED", "操作过于频繁，请稍后重试");
            }

            Warehouse existing = warehouseDomainService.findById(id);
            if (existing == null) {
                throw new SystemException("WAREHOUSE_NOT_FOUND", "仓库不存在");
            }

            warehouseLogDomainService.deleteByWarehouseId(id);
            warehouseWorkerDomainService.deleteWorkers(id);
            warehouseDomainService.deleteWarehouse(id);
        }
    }

    public List<WarehouseLog> getWarehouseLogs(Long warehouseId) {
        return warehouseLogDomainService.findByWarehouseId(warehouseId);
    }
}