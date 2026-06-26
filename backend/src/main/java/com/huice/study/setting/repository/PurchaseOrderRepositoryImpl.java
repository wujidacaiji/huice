package com.huice.study.setting.repository;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huice.study.infrastructure.mapper.PurchaseOrderItemMapper;
import com.huice.study.infrastructure.mapper.PurchaseOrderMapper;
import com.huice.study.infrastructure.mapper.entity.PurchaseOrderEntity;
import com.huice.study.infrastructure.mapper.entity.PurchaseOrderItemEntity;
import com.huice.study.setting.domain.model.entity.PurchaseOrder;
import com.huice.study.setting.domain.model.entity.PurchaseOrderAgg;
import com.huice.study.setting.domain.model.entity.PurchaseOrderItem;
import com.huice.study.setting.domain.model.query.PurchaseOrderQuery;
import com.huice.study.setting.domain.repository.PurchaseOrderRepository;
import com.huice.study.support.core.tenant.TenantContextHolder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;
import java.util.stream.Collectors;

@Repository
public class PurchaseOrderRepositoryImpl implements PurchaseOrderRepository {
    @Resource
    private PurchaseOrderMapper purchaseOrderMapper;
    @Resource
    private PurchaseOrderItemMapper purchaseOrderItemMapper;

    @Override
    @Transactional
    public void saveAgg(PurchaseOrderAgg purchaseOrderAgg) {
        String tenantId = TenantContextHolder.ensureTenantId();
        PurchaseOrder domain = purchaseOrderAgg.getMainOrder();
        List<PurchaseOrderItem> domainList = purchaseOrderAgg.getItemList();
        PurchaseOrderEntity po = domainToOrderPo(domain);

        if (po.getId() != null){
            // 存在，进行的是编辑修改操作
            purchaseOrderItemMapper.deleteByPurchaseIdAndTenantId(po.getId(), tenantId);
            purchaseOrderMapper.updateByIdAndTenantId(po, tenantId);
        } else {
            // 不存在，进行的是新增草错
            purchaseOrderMapper.insert(po);
            domain.setId(po.getId());
        }

        Long orderId = po.getId();
        List<PurchaseOrderItemEntity> itemEntityList = domainList.stream()
                .map(item -> {
                    PurchaseOrderItemEntity entity = domainToItemPo(item);
                    entity.setPurchaseId(orderId);
                    entity.setTenantId(tenantId);
                    return entity;
                })
                .collect(Collectors.toList());

        if (!itemEntityList.isEmpty()) {
            purchaseOrderItemMapper.batchInsert(itemEntityList);
        }
    }

    // 根据ID+租户查询整单聚合
    @Override
    public PurchaseOrderAgg findAggById(Long id) {
        String tenantId = TenantContextHolder.ensureTenantId();
        PurchaseOrderEntity orderEntity = purchaseOrderMapper.selectByIdAndTenant(id, tenantId);
        if (orderEntity == null) {
            return null;
        }
        List<PurchaseOrderItemEntity> itemEntityList = purchaseOrderItemMapper.selectListByPurchaseIdAndTenant(id, tenantId);

        PurchaseOrderAgg agg = new PurchaseOrderAgg();
        agg.setMainOrder(poToDomain(orderEntity));
        agg.setItemList(itemEntityList.stream().map(this::poToDomain).collect(Collectors.toList()));
        return agg;
    }

    private PurchaseOrder poToDomain(PurchaseOrderEntity orderPo) {
        PurchaseOrder orderDomain = new PurchaseOrder();
        orderDomain.setId(orderPo.getId());
        orderDomain.setTenantId(orderPo.getTenantId());
        orderDomain.setOrderNo(orderPo.getOrderNo());
        orderDomain.setPurchaseTime(orderPo.getPurchaseTime());
        orderDomain.setFreight(orderPo.getFreight());
        orderDomain.setRemark(orderPo.getRemark());
        orderDomain.setTotalAmount(orderPo.getTotalAmount());
        orderDomain.setCreateTime(orderPo.getCreateTime());
        orderDomain.setUpdateTime(orderPo.getUpdateTime());
        return orderDomain;
    }

    private PurchaseOrderItem poToDomain(PurchaseOrderItemEntity itemPo) {
        PurchaseOrderItem itemDomain = new PurchaseOrderItem();
        itemDomain.setId(itemPo.getId());
        itemDomain.setTenantId(itemPo.getTenantId());
        itemDomain.setSkuId(itemPo.getSkuId());
        itemDomain.setSkuName(itemPo.getSkuName());
        itemDomain.setMerchantCode(itemPo.getMerchantCode());
        itemDomain.setPurchasePrice(itemPo.getPurchasePrice());
        itemDomain.setSupplier(itemPo.getSupplier());
        itemDomain.setQuantity(itemPo.getQuantity());
        itemDomain.setTotalAmount(itemPo.getTotalAmount());
        itemDomain.setCreateTime(itemPo.getCreateTime());
        itemDomain.setUpdateTime(itemPo.getUpdateTime());

        return itemDomain;
    }

    // 分页查询订单主单列表
    @Override
    public IPage<PurchaseOrderAgg> findPage(PurchaseOrderQuery query) {
        String tenantId = TenantContextHolder.ensureTenantId();
        Page<PurchaseOrderEntity> page = new Page<>(Long.parseLong(query.getCurrentPage().toString()),
                Long.parseLong(query.getPageSize().toString()));
        IPage<PurchaseOrderEntity> pageResult = purchaseOrderMapper.selectOrderPage(page, query, tenantId);
        return pageResult.convert(entity -> {
            PurchaseOrderAgg agg = new PurchaseOrderAgg();
            agg.setMainOrder(poToDomain(entity));
            return agg;
        });
    }

    // 校验单号唯一
    @Override
    public boolean isExistsOrderNo(String orderNo) {
        String tenantId = TenantContextHolder.ensureTenantId();
        Long count = purchaseOrderMapper.countByOrderNoAndTenantId(orderNo, tenantId);
        return count > 0;
    }

    private PurchaseOrderItemEntity domainToItemPo(PurchaseOrderItem itemDomain) {
        PurchaseOrderItemEntity itemPo = new PurchaseOrderItemEntity();
        itemPo.setId(itemDomain.getId());
        itemPo.setTenantId(itemDomain.getTenantId());
        itemPo.setSkuId(itemDomain.getSkuId());
        itemPo.setSkuName(itemDomain.getSkuName());
        itemPo.setMerchantCode(itemDomain.getMerchantCode());
        itemPo.setPurchasePrice(itemDomain.getPurchasePrice());
        itemPo.setSupplier(itemDomain.getSupplier());
        itemPo.setQuantity(itemDomain.getQuantity());
        itemPo.setTotalAmount(itemDomain.getTotalAmount());
        itemPo.setCreateTime(itemDomain.getCreateTime());
        itemPo.setUpdateTime(itemDomain.getUpdateTime());

        return itemPo;
    }


    private PurchaseOrderEntity domainToOrderPo(PurchaseOrder orderDomain) {
        PurchaseOrderEntity orderPo = new PurchaseOrderEntity();
        orderPo.setId(orderDomain.getId());
        orderPo.setTenantId((orderDomain.getTenantId()));
        orderPo.setOrderNo((orderDomain.getOrderNo()));
        orderPo.setPurchaseTime((orderDomain.getPurchaseTime()));
        orderPo.setFreight(orderDomain.getFreight());
        orderPo.setRemark((orderDomain.getRemark()));
        orderPo.setTotalAmount(orderDomain.getTotalAmount());
        orderPo.setCreateTime((orderDomain.getCreateTime()));
        orderPo.setUpdateTime(orderDomain.getUpdateTime());

        return orderPo;
    }

}
