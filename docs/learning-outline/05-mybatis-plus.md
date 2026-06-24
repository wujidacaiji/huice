# 5. MyBatis-Plus

## 5.1 自动 CRUD

继承 `BaseMapper<T>` 后，自动获得基本增删改查方法：

```java
@Mapper
public interface IWarehouseMapper extends BaseMapper<WarehouseEntity> {
    // 无需写任何代码即可使用：
    // insert(entity)        → INSERT
    // updateById(entity)    → UPDATE ... WHERE id=?
    // deleteById(id)        → DELETE ... WHERE id=?
    // selectById(id)        → SELECT ... WHERE id=?
    // selectList(wrapper)   → SELECT ... WHERE ...
    // selectPage(page, wrapper)  → SELECT ... LIMIT ... + SELECT COUNT(1)
}
```

## 5.2 实体映射

```java
@Data
@TableName("cfg_warehouse")              // 指定表名
public class WarehouseEntity {
    @TableId(value = "id", type = IdType.ASSIGN_ID)   // 雪花算法生成 ID
    private Long id;

    private String warehouseCode;         // 驼峰 → 下划线：warehouse_code

    private String warehouseName;         // warehouse_name

    private LocalDateTime createTime;     // create_time
}
```

MP 自动将 `warehouseCode`（Java 驼峰）映射到 `warehouse_code`（MySQL 下划线），无需显式 `@TableField`。

## 5.3 条件构造器（QueryWrapper / LambdaQueryWrapper）

```java
// QueryWrapper：列名写字符串（容易拼错）
QueryWrapper<WarehouseEntity> qw = new QueryWrapper<>();
qw.eq("tenant_id", tenantId)
  .like("warehouse_code", keyword)
  .orderByDesc("create_time");

// LambdaQueryWrapper：列名用方法引用，类型安全
LambdaQueryWrapper<WarehouseEntity> lqw = new LambdaQueryWrapper<>();
lqw.eq(WarehouseEntity::getTenantId, tenantId)
   .like(WarehouseEntity::getWarehouseCode, keyword)
   .orderByDesc(WarehouseEntity::getCreateTime);

List<WarehouseEntity> list = mapper.selectList(lqw);
```

> 推荐用 `LambdaQueryWrapper`：列名写错时编译期就能发现。

## 5.4 分页

```java
// 只需传 Page 对象，MP 自动处理 LIMIT + COUNT
Page<WarehouseEntity> page = new Page<>(current, size);   // 第 1 页，每页 10 条
Page<WarehouseEntity> result = mapper.selectPage(page, queryWrapper);

// result 里包含：
result.getRecords()      // 本页数据
result.getTotal()        // 总记录数
result.getCurrent()      // 当前页码
result.getPages()        // 总页数
```

注册分页插件：

```java
@Configuration
public class MybatisPlusConfig {
    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor(DbType.MYSQL));
        return interceptor;
    }
}
```

## 5.5 自定义 SQL（XML）

```xml
<!-- WarehouseMapper.xml -->
<select id="selectPageByConditions" resultType="com.huice.study.infrastructure.mapper.entity.WarehouseEntity">
    SELECT * FROM cfg_warehouse
    WHERE tenant_id = #{tenantId}
    <if test="query.warehouseCode != null and query.warehouseCode != ''">
        AND warehouse_code LIKE CONCAT('%', #{query.warehouseCode}, '%')
    </if>
    ORDER BY create_time DESC
</select>
```

```java
@Mapper
public interface IWarehouseMapper extends BaseMapper<WarehouseEntity> {
    IPage<WarehouseEntity> selectPageByConditions(
        Page<WarehouseEntity> page,
        @Param("query") WarehouseQuery query,
        @Param("tenantId") String tenantId
    );
}
```

> 复杂 SQL（多表 JOIN、子查询、特殊函数）写在 XML 中，简单查询用 BaseMapper 内置方法。
