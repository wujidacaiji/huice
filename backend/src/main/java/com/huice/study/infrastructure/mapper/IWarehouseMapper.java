package com.huice.study.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huice.study.setting.domain.model.query.WarehouseQuery;
import com.huice.study.infrastructure.mapper.entity.WarehouseEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 仓库 Mapper 接口，继承 MyBatis Plus BaseMapper 获得基础 CRUD，并定义自定义 SQL 方法。
 */
@Mapper
public interface IWarehouseMapper extends BaseMapper<WarehouseEntity> {

    // IPage 是 MyBatis Plus 的分页模型，Page 是它的实现类。
    // MyBatis Plus 会自动在 SQL 末尾拼接 LIMIT 实现分页，无需手动写 limit。
    // 参考分页插件：https://baomidou.com/plugins/pagination/
    IPage<WarehouseEntity> selectPageByConditions(Page<WarehouseEntity> page,
                                                   @Param("query") WarehouseQuery query,
                                                   @Param("tenantId") String tenantId);

    // 自定义查询：根据 id + tenantId 查单个仓库。
    // 在 XML 中写 WHERE id = #{id} AND tenant_id = #{tenantId}
    WarehouseEntity selectByIdAndTenantId(@Param("id") Long id, @Param("tenantId") String tenantId);

    // 返回值 int 表示"受影响的行数"。
    // 如果返回 0 说明没有匹配的记录，业务层可以据此判断删除是否成功。
    int deleteByIdAndTenantId(@Param("id") Long id, @Param("tenantId") String tenantId);

    // 更新时传整个 Entity 对象，MyBatis Plus 只更新非 null 字段（需要配置）。
    // @Param("entity") 对应 XML 中的 #{entity.warehouseName} 这样的写法。
    int updateByIdAndTenantId(@Param("entity") WarehouseEntity entity, @Param("tenantId") String tenantId);
}
