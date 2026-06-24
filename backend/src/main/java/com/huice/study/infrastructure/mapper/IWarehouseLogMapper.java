package com.huice.study.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huice.study.infrastructure.mapper.entity.WarehouseLogEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 仓库日志 Mapper 接口，继承 BaseMapper 获得内置 CRUD，并定义批量插入等自定义方法。
 */
@Mapper
public interface IWarehouseLogMapper extends BaseMapper<WarehouseLogEntity> {

    // 根据仓库 ID 查询该仓库的所有操作日志。
    // 返回 List：一条或多条日志记录；如果没有记录则返回空 List（不是 null）。
    List<WarehouseLogEntity> selectByWarehouseId(@Param("warehouseId") Long warehouseId, @Param("tenantId") String tenantId);

    // 批量插入：一次插入多条记录，提升写入性能。
    // MyBatis 的 foreach 在 XML 中遍历 list，生成 (?,?,?), (?,?,?) 的 VALUES 子句。
    int insertBatch(@Param("list") List<WarehouseLogEntity> list);

    // 删除某个仓库下的所有日志（比如仓库被删除时清理日志）。
    int deleteByWarehouseId(@Param("warehouseId") Long warehouseId, @Param("tenantId") String tenantId);
}
