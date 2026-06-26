package com.huice.study.setting.domain.repository;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.huice.study.setting.domain.model.entity.PurchaseOrderAgg;
import com.huice.study.setting.domain.model.query.PurchaseOrderQuery;

public interface PurchaseOrderRepository {

    // 唯一写入入口：保存整张单据（主单+所有明细）
    void saveAgg(PurchaseOrderAgg purchaseOrderAgg);

    // 查询整张单据：一次性查出表头和全部明细，用于编辑回显
    PurchaseOrderAgg findAggById(Long purchaseId);

    // 分页查询订单主单列表
    IPage<PurchaseOrderAgg> findPage(PurchaseOrderQuery query);

    // 校验采购单号唯一性
    boolean isExistsOrderNo(String orderNo);
}
