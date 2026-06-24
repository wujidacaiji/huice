package com.huice.study.setting.domain.service;

import com.huice.study.setting.domain.model.entity.Warehouse;
import com.huice.study.setting.domain.repository.IWarehouseRepository;
import com.huice.study.support.domain.exception.SystemException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.time.LocalDateTime;

/**
 * 仓库领域服务 —— 封装"仓库"这个业务概念的核心操作逻辑。
 *
 * 领域服务（Domain Service） vs 应用服务（Application Service）：
 *   领域服务：跟业务强相关，一个方法对应一个业务规则（如"创建仓库时需要检查编码唯一性"）
 *   应用服务：编排多个领域服务，处理事务、锁、日志等"非业务"的横切关注点
 *
 * @Service 注解：
 *   Spring 会把这个类实例化并放入容器（IoC 容器）。
 *   ★ IoC（控制反转）：不是 new 出来的对象，而是 Spring 帮你创建和管理。
 *   参考 Spring IoC 入门：https://docs.spring.io/spring-framework/reference/core/beans/introduction.html
 */
@Service
public class WarehouseDomainService {

    /**
     * @Resource：依赖注入的一种方式（类似 @Autowired）。
     * Spring 容器会找到 IWarehouseRepository 的实现类，自动赋值给这个字段。
     * ★ 依赖注入（DI）：不用自己 new，由框架注入。好处：松耦合，方便测试和替换实现。
     * 学习 @Resource vs @Autowired：https://www.baeldung.com/inject-vs-resource-vs-autowired
     */
    @Resource
    private IWarehouseRepository warehouseRepository;

    public Warehouse findById(Long id) {
        return warehouseRepository.findById(id);
    }

    /**
     * 验证仓库是否存在，不存在则抛异常。
     * ★ 防御性编程：在操作前先验证前置条件。
     * 自定义异常 SystemException：带 errorCode（机器识别）和 message（人类可读）。
     */
    public void validateWarehouseExists(Long id) {
        Warehouse existing = warehouseRepository.findById(id);
        if (existing == null) {
            throw new SystemException("WAREHOUSE_NOT_FOUND", "仓库不存在");
        }
    }

    /**
     * 创建仓库。
     * try-catch 捕获 DuplicateKeyException：
     *   数据库有唯一索引（如 warehouse_code），插入重复编码时 MySQL 会报
     *   DuplicateKeyException。这里将其转为业务异常（带友好提示），
     *   而不是让用户看到"Duplicate entry 'XXX' for key 'uk_code'"这样的数据库报错。
     */
    public void createWarehouse(Warehouse warehouse) {
        warehouse.initDefaults();
        try {
            warehouseRepository.save(warehouse);
        } catch (Exception e) {
            if (isDuplicateKeyException(e)) {
                throw new SystemException("WAREHOUSE_CODE_EXISTS", "仓库编码已存在");
            }
            throw e;
        }
    }

    public String computeChangeMessage(Warehouse old, Warehouse newWarehouse) {
        return old.computeChangeMessage(newWarehouse);
    }

    public void updateWarehouse(Warehouse warehouse, Long id) {
        warehouse.setId(id);
        warehouse.setUpdateTime(LocalDateTime.now());
        try {
            warehouseRepository.update(warehouse);
        } catch (Exception e) {
            if (isDuplicateKeyException(e)) {
                throw new SystemException("WAREHOUSE_CODE_EXISTS", "仓库编码已存在");
            }
            throw e;
        }
    }

    public void deleteWarehouse(Long id) {
        warehouseRepository.deleteById(id);
    }

    /**
     * 判断异常是否为 DuplicateKeyException。
     *
     * ★ 为什么用 while(cause != null) 遍历 cause 链？
     *   Spring 的事务管理可能会把原始异常包在多层的 RuntimeException 中，
     *   真正的 DuplicateKeyException 可能在最内层。
     *   getCause() 获取原始异常 → 再 getCause() 获取更原始的异常 → 直到 null。
     *   学习异常链：https://docs.oracle.com/javase/tutorial/essential/exceptions/chained.html
     */
    private boolean isDuplicateKeyException(Exception e) {
        Throwable cause = e;
        while (cause != null) {
            if (cause instanceof DuplicateKeyException) {
                return true;
            }
            cause = cause.getCause();
        }
        return false;
    }
}