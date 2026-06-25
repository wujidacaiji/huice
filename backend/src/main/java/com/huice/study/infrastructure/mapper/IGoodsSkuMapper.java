package com.huice.study.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huice.study.infrastructure.mapper.entity.GoodsSkuEntity;
import com.huice.study.infrastructure.mapper.entity.WarehouseEntity;
import com.huice.study.setting.domain.model.query.WarehouseQuery;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 商品sku Mapper 接口，继承 MyBatis Plus BaseMapper 获得基础 CRUD，并定义自定义 SQL 方法，自动拥有增删改查
 */

@Mapper
public interface IGoodsSkuMapper extends BaseMapper<GoodsSkuEntity> {

    // IPage 是 MyBatis Plus 的分页模型，Page 是它的实现类。
    // MyBatis Plus 会自动在 SQL 末尾拼接 LIMIT 实现分页，无需手动写 limit
    IPage<WarehouseEntity> selectPageByConditions(Page<GoodsSkuEntity> page,
                                                  @Param("query") GoodsSkuQuery query,
                                                  @Param("tenantId") String tenantId);
}
