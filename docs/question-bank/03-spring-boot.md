# Spring Boot 核心

1. IoC 和使用 new 创建对象相比有什么好处？

    **答案：** IoC 容器统一管理对象的创建和注入。没有容器时每个对象自己 new 依赖，换实现要改代码、测试无法 Mock、生命周期混乱。IoC 让对象只声明"需要什么"，容器负责注入，解耦、可测、集中管理。

2. @Resource 和 @Autowired 有什么区别？标准来源分别是什么？

    **答案：** @Resource 来自 javax.annotation（Java EE 标准，按名称注入），@Autowired 来自 Spring 原生（按类型注入）。两套标准，不同来源。项目中常用 @Resource。

3. Spring 为什么需要代理？

    **答案：** 代理在方法调用前后插入横切逻辑（事务、缓存、权限），不修改目标类的源码。比如 @Transactional 的代理在方法前开启事务，异常时回滚，正常时提交。

4. 为什么 @Transactional 加在 private 方法上不生效？

   **答案：** CGLIB 通过继承生成子类来增强，但 private 方法不能被子类重写，增强逻辑无法织入。

5. 为什么同一个类中 this.method() 调用 @Transactional 方法事务不生效？如何解决？

   **答案：** this 指向原始对象而非代理对象，调用不经过代理，事务拦截器不会执行。解决方式：注入自身代理 @Lazy，通过代理调用；或用 AopContext.currentProxy() 获取代理对象。

6. @Transactional 的 rollbackFor 默认值是什么？为什么项目中通常在 save 方法上写 rollbackFor = Exception.class？

   **答案：** 默认只对 RuntimeException 和 Error 回滚，对 checked exception 不回滚。写 rollbackFor = Exception.class 确保所有异常（包括 IOException 等）都触发回滚。

7. 说出 @Transactional 失效的三种场景。

    **答案：** ①private 方法 ②this.method() 自调用 ③try/catch 吞掉异常 ④异步线程中调用 ⑤@Transactional 加在接口方法上（CGLIB 模式）。

8. @ControllerAdvice + @ExceptionHandler 解决了什么问题？

    **答案：** 统一处理所有 Controller 抛出的异常，避免每个 Controller 都写 try/catch。项目中 GlobalExceptionHandler 将业务异常转为 ApiResult.fail() 返回。

9. 项目中 @JsonArg 注解是做什么的？

    **答案：** @JsonArg 从请求 JSON Body 中提取单个字段的值，避免为每个参数都定义 VO 类。

10. Spring 事件机制和 RocketMQ 有什么区别？分别在什么场景下使用？

    **答案：** Spring 事件同一 JVM 内同步/异步调用，监听器出异常可能影响主事务，适合同一个进程内解耦（如保存仓库后记录日志）。RocketMQ 跨进程、异步、消息可持久化、支持重试和死信队列，适合跨服务解耦（如下单后通知库存和积分服务）、削峰填谷、最终一致性。
