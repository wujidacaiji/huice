package com.huice.study.setting.application;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.huice.study.infrastructure.lock.PurchaseOrderLockKeys;
import com.huice.study.setting.domain.model.entity.PurchaseOrderAgg;
import com.huice.study.setting.domain.model.query.PurchaseOrderQuery;
import com.huice.study.setting.domain.repository.PurchaseOrderRepository;
import com.huice.study.setting.domain.service.PurchaseOrderAggDomainService;
import com.huice.study.support.domain.exception.SystemException;
import com.huice.study.support.lock.IDistributedObjectLock;
import com.huice.study.support.lock.ISingleObjectLocker;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;

/**
 * 采购订单的应用服务，位于DDD架构的Application层
 */

@Slf4j
@Service
public class PurchaseOrderApplicationService {

    @Resource
    private PurchaseOrderRepository purchaseOrderRepository;

    @Resource
    private PurchaseOrderAggDomainService purchaseOrderAggDomainService;

    // IDistributedObjectLock：分布式锁接口。
    // 用于防止并发操作同一数据（比如两个用户同时修改同一个仓库）。
    // 分布式锁 vs Java synchronized：synchronized 只在本 JVM 有效，
    // 分布式场景下多个服务器同时操作需要"跨 JVM 的锁"。
    @Resource
    private IDistributedObjectLock distributedObjectLock;

    // 分页模糊查询，支持采购单号、规格名称、商家编码、供应商搜索
    public IPage<PurchaseOrderAgg> queryPage(PurchaseOrderQuery query){
        return purchaseOrderRepository.findPage(query);
    }

    // 根据采购单id查询
    public PurchaseOrderAgg getOrderAgg(Long id){
        PurchaseOrderAgg agg = purchaseOrderRepository.findAggById(id);
        if (agg == null){
            throw new SystemException("ORDER_NOT_FOUND","采购订单不存在");
        }
        return agg;
    }

    // 新建采购单并保存

    public Long createPOrder(PurchaseOrderAgg agg){

        // 校验采购单号的唯一性
        String orderNo = agg.getMainOrder().getOrderNo();
        boolean existsOrderNo =purchaseOrderRepository.isExistsOrderNo(orderNo);
        if(existsOrderNo){
            throw new SystemException("ORDER_NO_REPEAT", "当前商户下订单编号已重复");
        }

        // 保存
        purchaseOrderRepository.saveAgg(agg);
        return agg.getMainOrder().getId();
    }

    /**
     * 修改采购单
     * 加分布式锁，防止并发修改同一订单
     * 先校验订单是否存在
     * 采购单明细执行：删除旧明细→更新主单→插入新明细
     */
    public void updateOrder(Long id,PurchaseOrderAgg agg){
        try (ISingleObjectLocker locker = distributedObjectLock.lock(PurchaseOrderLockKeys.PURCHASE_ORDER, id)) {
            if (locker.isFail()) {
                throw new SystemException("LOCK_FAILED", "操作过于频繁，请稍后重试");
            }
            PurchaseOrderAgg oldAgg = purchaseOrderRepository.findAggById(id);
            if (oldAgg == null) {
                throw new SystemException("ORDER_NOT_FOUND", "采购订单不存在");
            }
        }

        // 如果修改了订单编号，还需要再次校验订单编号的唯一性
        String newOrderNo = agg.getMainOrder().getOrderNo();
        boolean existsNewOrderNo = purchaseOrderRepository.isExistsOrderNo(newOrderNo);
        if (existsNewOrderNo) {
            throw new SystemException("ORDER_NO_REPEAT", "当前商户下订单编号已重复");
        }

        agg.getMainOrder().setId(id);
        purchaseOrderRepository.saveAgg(agg);
    }
}
