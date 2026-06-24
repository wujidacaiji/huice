# MyBatis-Plus

1. 继承 BaseMapper<T> 后自动获得哪些方法？至少说出 3 个。

    **答案：** insert、updateById、deleteById、selectById、selectList、selectPage。

2. @TableId 有什么用？项目中 id 的生成策略是什么？

    **答案：** @TableId 指定主键字段。项目中用 IdType.ASSIGN_ID，由雪花算法生成 ID。

3. 为什么项目中推荐用 LambdaQueryWrapper 而不是 QueryWrapper？

    **答案：** QueryWrapper 的列名写字符串容易拼错且改字段名时不会报错。LambdaQueryWrapper 用方法引用（WarehouseEntity::getWarehouseCode），编译期类型安全。

4. 什么情况下需要写自定义 XML SQL，什么情况下用 BaseMapper 就够了？

    **答案：** 多表 JOIN、子查询、特殊函数等复杂 SQL 写在 XML 中；简单单表 CRUD 和条件查询用 BaseMapper 自带方法。
