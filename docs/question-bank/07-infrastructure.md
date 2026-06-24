# 多租户 / 雪花算法 / DDD / Lombok / RocketMQ

## 多租户

1. tenant_id 为什么必须放在每个联合索引的最左边？

    **答案：** 所有业务查询都必然带 tenant_id。放在最左边符合最左前缀原则，每条 SQL 都能利用索引。不放最左边则索引失效。

2. 我们公司的 tenant_id 字段类型和长度是什么？

    **答案：** VARCHAR(20)。

## 雪花算法

2. 为什么分布式系统不用数据库自增主键？

    **答案：** 自增主键在单库内唯一，多库部署时不同库可能生成相同 ID，全局不唯一。分布式系统需要全局唯一的 ID。

3. 雪花算法 64 位包含哪几部分？它是严格递增的吗？

    **答案：** 时间戳（毫秒级）+ 机器 ID + 序列号。是趋势递增，不是严格递增——同一毫秒内的 ID 通过序列号递增，但不同毫秒间如果时钟回拨或上毫秒 sequence 未用完可能产生更小的 ID。

## DDD

4. DDD 四层架构从外到内是哪四层？各层的职责是什么？

    **答案：** interfaces（Controller/VO，接收请求返回响应）→ application（业务编排，事务、锁）→ domain（业务规则，核心）→ infrastructure（数据库/Redis 等技术实现）。上层依赖下层。

5. 项目中 application 层和 domain 层各做什么？能否把业务逻辑写在 application 层？

   **答案：** application 只做编排（事务、锁），不写业务逻辑。domain 层是核心，包含充血模型和领域服务。业务逻辑写在 application 层会导致领域逻辑散落、难以复用。

6. 充血模型和贫血模型有什么区别？项目中 Warehouse 是哪种？

   **答案：** 贫血模型只有 getter/setter，业务逻辑在 Service 中。充血模型对象包含数据和行为。Warehouse 是充血模型，有 initDefaults() 初始化自身、computeChangeMessage() 计算变更等行为。

7. 项目中为什么有 Warehouse（领域实体）、WarehouseVO（视图对象）、WarehouseEntity（数据实体）三个类？RepositoryImpl 在其中做了什么转换？

    **答案：** 各层解耦：领域层不暴露给接口层（用 VO），数据库表结构不污染领域层（用 Entity）。RepositoryImpl 做 toDomain() / toEntity() 转换，是防腐层。

## Lombok

8. @Slf4j 注解自动生成了什么？项目中为什么推荐 @Getter @Setter 而不是 @Data？

    **答案：** @Slf4j 生成 private static final Logger log。@Data = @Getter + @Setter + @ToString + @EqualsAndHashCode，超过 30 个字段的类用 @Data 会生成大量冗余的 equals/hashCode（可能包含大文本字段影响性能），应精确控制。

9. @UtilityClass 和 @SneakyThrows 分别用在什么场景？

    **答案：** @UtilityClass 用于工具类，所有方法自动变 static，构造方法 private。@SneakyThrows 用于确定不会抛异常的工具方法，绕过编译器对受检异常的检查。

## RocketMQ

10. RocketMQ 的 Topic 和 Tag 分别是什么？怎么用？

    **答案：** Topic 是消息的一级分类（如 order-topic），Tag 是 Topic 下的二级分类（如 order-paid、order-canceled）。Consumer 订阅时通过 Tag 过滤，只消费需要的消息子集。

11. RocketMQ 集群消费和广播消费有什么区别？

    **答案：** 集群消费：一条消息只被同一个消费者组中的一个实例消费一次。广播消费：每个消费者实例都收到同一条消息。集群适合每条消息处理一次的业务，广播适合每个服务刷新本地缓存。
