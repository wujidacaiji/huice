package com.huice.study.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huice.study.infrastructure.mapper.entity.PurchaseOrderEntity;
import com.huice.study.setting.domain.model.query.PurchaseOrderQuery;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 商品sku Mapper 接口，继承 MyBatis Plus BaseMapper 获得基础 CRUD，并定义自定义 SQL 方法，自动拥有增删改查
 */
@Mapper
public interface PurchaseOrderMapper  extends BaseMapper<PurchaseOrderEntity> {

    // 采购单号唯一性校验
    Long countByOrderNoAndTenantId(@Param("orderNo") String orderNo, @Param("tenantId") String tenantId);

    // 根据采购单ID和租户ID进行修改更新
    void updateByIdAndTenantId(@Param("po") PurchaseOrderEntity po, @Param("tenantId") String tenantId);

    // 根据租户ID和采购单ID查找
    PurchaseOrderEntity selectByIdAndTenant(@Param("id") Long id, @Param("tenantId") String tenantId);

    // 分页模糊查询
    IPage<PurchaseOrderEntity> selectOrderPage(Page<PurchaseOrderEntity> page,@Param("query") PurchaseOrderQuery query, @Param("tenantId") String tenantId);
}
