package com.huice.study.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huice.study.infrastructure.mapper.entity.PurchaseOrderItemEntity;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 *采购单明细接口，继承 MyBatis Plus BaseMapper 获得基础 CRUD，并定义自定义 SQL 方法，自动拥有增删改查
 */

@Mapper
public interface PurchaseOrderItemMapper extends BaseMapper<PurchaseOrderItemEntity> {

    // 根据订单ID删除明细
    @Delete("DELETE FROM purchase_order_item WHERE purchase_id = #{purchaseId}")
    void deleteByPurchaseId(@Param("purchaseId") Long purchaseId);

    // 批量插入明细
    int batchInsert(@Param("list") List<PurchaseOrderItemEntity> itemList);

    void deleteByPurchaseIdAndTenantId(Long id, String tenantId);

    List<PurchaseOrderItemEntity> selectListByOrderIdAndTenant(Long id, String tenantId);
}
