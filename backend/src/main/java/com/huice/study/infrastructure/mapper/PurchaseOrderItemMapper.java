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
    void deleteByPurchaseIdAndTenantId(@Param("purchaseId") Long purchaseId, @Param("tenantId") String tenantId);

    // 批量插入明细
    int batchInsert(@Param("list") List<PurchaseOrderItemEntity> itemList);

    // 根据采购单ID查询
    List<PurchaseOrderItemEntity> selectListByPurchaseIdAndTenant(@Param("purcahseId") Long purcahseId, @Param("tenantId") String tenantId);
}
