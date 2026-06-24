package com.huice.study.setting.domain.repository;

import com.huice.study.setting.domain.model.entity.WarehouseLog;

import java.util.List;

/**
 * 仓库日志 Repository 接口。
 */
public interface IWarehouseLogRepository {

    // ★ findByWarehouseId — Spring Data / MyBatis Plus 命名规范
    //   方法名即语义：find + By + 字段名 + 连接词(And/Or)。
    //   参考：https://docs.spring.io/spring-data/jpa/reference/repositories/query-methods-details.html
    List<WarehouseLog> findByWarehouseId(Long warehouseId);

    void save(WarehouseLog log);

    // ★ deleteByWarehouseId — 按条件删除，不需要先查再删。
    //   MyBatis Plus 的 mapper 可以实现 where warehouse_id = ? 的 SQL。
    void deleteByWarehouseId(Long warehouseId);
}