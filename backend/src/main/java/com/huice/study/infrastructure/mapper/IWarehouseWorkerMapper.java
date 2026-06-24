package com.huice.study.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huice.study.infrastructure.mapper.entity.WarehouseWorkerEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 仓管员 MyBatis Mapper —— 数据访问层（DAO）的接口。
 *
 * MyBatis 框架核心机制：
 *   ① @Mapper 注解：告诉 Spring 这是一个 MyBatis Mapper，Spring 会为其生成代理实现类
 *   ② BaseMapper<WarehouseWorkerEntity>：MyBatis-Plus 提供的"超级接口"，内置了
 *      insert / updateById / deleteById / selectById / selectPage 等常用 CRUD 方法，
 *      本接口继承后直接可用，无需写 SQL。
 *   ③ 自定义方法需要配 XML（WarehouseWorkerMapper.xml）或 @Select/@Delete 注解来写 SQL。
 *
 * 学习 MyBatis-Plus BaseMapper：https://baomidou.com/pages/49cc81/
 * 学习 @Mapper 注解原理：https://mybatis.org/spring/zh/mappers.html
 */
@Mapper
public interface IWarehouseWorkerMapper extends BaseMapper<WarehouseWorkerEntity> {

    /**
     * 根据仓库ID查询所有仓管员。
     * 方法签名的 List<WarehouseWorkerEntity> 是返回值类型（泛型）。
     * @Param("warehouseId") 将方法参数映射到 SQL 中的 #{warehouseId} 占位符。
     * 在 XML 中通过 SELECT * FROM cfg_warehouse_worker WHERE warehouse_id = #{warehouseId} 执行。
     */
    List<WarehouseWorkerEntity> selectByWarehouseId(@Param("warehouseId") Long warehouseId);

    /**
     * 根据仓库ID删除所有仓管员（物理删除，DELETE SQL）。
     * 返回 int 表示受影响的行数（删了几条记录）。
     */
    int deleteByWarehouseId(@Param("warehouseId") Long warehouseId);

    /**
     * 根据 ID 列表批量删除。
     * List<Long> 是 Java 泛型集合，ids 参数在 XML 中用 <foreach> 展开为 IN (...)。
     * 例如 ids=[1,2,3] → WHERE id IN (1,2,3)
     */
    int deleteByIds(@Param("ids") List<Long> ids);

    /**
     * 批量插入（一次 INSERT 多条记录，减少数据库交互次数）。
     * @Param("list") 对应 XML 中 <foreach collection="list">。
     * 为什么不用 for 循环单条 insert？—— 网络往返多，性能差。
     * 批量 insert 一条 SQL 搞定：INSERT INTO ... VALUES (...), (...), (...)
     */
    int batchInsert(@Param("list") List<WarehouseWorkerEntity> list);
}