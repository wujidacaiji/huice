package com.huice.study.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huice.study.infrastructure.mapper.entity.GoodsSkuEntity;
import com.huice.study.setting.domain.model.query.GoodsSkuQuery;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 商品sku Mapper 接口，继承 MyBatis Plus BaseMapper 获得基础 CRUD，并定义自定义 SQL 方法，自动拥有增删改查
 */

@Mapper
public interface GoodsSkuMapper extends BaseMapper<GoodsSkuEntity> {

    // IPage 是 MyBatis Plus 的分页模型，Page 是它的实现类。
    // MyBatis Plus 会自动在 SQL 末尾拼接 LIMIT 实现分页，无需手动写 limit
    IPage<GoodsSkuEntity> selectPageList(Page<GoodsSkuEntity> page, @Param("query") GoodsSkuQuery query);

    // 商家编码查重
    Long countMerchantCode(@Param("merchantCode") String merchantCode);

    // 批量停用或启用
    int  batchUpdateStatus(@Param("idList") List<Long> idList, @Param("status") Integer status);

    // 根据ID+租户查询
    GoodsSkuEntity selectByIdAndTenantId(@Param("id") Long id, @Param("tenantId") String tenantId);

    // 根据ID+租户更新
    int updateByIdAndTenantId(@Param("entity") GoodsSkuEntity entity, @Param("tenantId") String tenantId);

    // 根据ID+租户删除
    @Delete("DELETE FROM goods_sku WHERE id = #{id} AND tenant_id = #{tenantId}")
    void deleteByIdAndTenantId(@Param("id") Long id, @Param("tenantId") String tenantId);
}
