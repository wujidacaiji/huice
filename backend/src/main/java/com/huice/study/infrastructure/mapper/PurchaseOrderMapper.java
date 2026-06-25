package com.huice.study.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huice.study.infrastructure.mapper.entity.PurchaseOrderEntity;
import com.huice.study.setting.domain.model.entity.PurchaseOrder;
import com.huice.study.setting.domain.model.query.PurchaseOrderQuery;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 商品sku Mapper 接口，继承 MyBatis Plus BaseMapper 获得基础 CRUD，并定义自定义 SQL 方法，自动拥有增删改查
 */
@Mapper
public interface PurchaseOrderMapper  extends BaseMapper<PurchaseOrderEntity> {

    // 多页模糊查询
    IPage<PurchaseOrderEntity> selectPageList(Page<PurchaseOrderEntity> page,@Param("query") PurchaseOrderQuery query);

    // 采购单号唯一性校验
    Long countByOrderNo(@Param("orderNo") String orderNo);

    void updateByIdAndTenantId(PurchaseOrderEntity po, String tenantId);

    PurchaseOrderEntity selectByIdAndTenant(Long id, String tenantId);

    Long countByOrderNoAndTenant(String orderNo, String tenantId);

    IPage<PurchaseOrderEntity> selectOrderPage(Page<PurchaseOrderEntity> page, PurchaseOrderQuery query, String tenantId);
}
