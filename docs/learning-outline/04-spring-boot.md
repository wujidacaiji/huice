# 4. Spring Boot 核心

## 4.0 为什么用 IoC 容器（控制反转）

### 不用容器：对象自己 new，依赖自己管

```java
// 没有容器时：每个对象自己创建依赖
public class WarehouseApi {
    private WarehouseApplicationService service;

    public WarehouseApi() {
        // 手动创建依赖
        this.service = new WarehouseApplicationService();
    }
}

public class WarehouseApplicationService {
    private IWarehouseRepository repository;

    public WarehouseApplicationService() {
        // 又要手动创建
        this.repository = new WarehouseRepositoryImpl();
    }
}
```

这样做的**问题**：
- **耦合紧密**：`WarehouseApi` 直接依赖了 `WarehouseApplicationService` 的具体类，换实现必须改代码
- **测试困难**：想给 `WarehouseApi` 做单元测试，`service` 是真实实现，无法替换成 Mock
- **对象管理混乱**：谁负责创建、谁负责销毁、单例还是每次新建——没有统一规则

### 用 Spring 容器：对象交给容器管理

```java
// 只需要声明"我需要什么"
@RestController
public class WarehouseApi {
    @Resource
    private WarehouseApplicationService service;  // 容器自动注入
}

@Service
public class WarehouseApplicationService {
    @Resource
    private IWarehouseRepository repository;      // 容器自动注入
}
```

Spring 容器带来的变化：

| 对比 | 没有 IoC 容器 | 有 IoC 容器 |
|------|-------------|------------|
| 对象创建 | 自己 new | 容器 `@ComponentScan` 扫描并创建 |
| 依赖管理 | 手动赋值 | `@Resource` / `@Autowired` 容器自动注入 |
| 生命周期 | 各自管理 | 容器统一管理（单例/原型、初始化、销毁） |
| 替换实现 | 改代码 | 改 Bean 配置即可 |
| 单元测试 | 难（依赖真实实现） | 容易（Mock 替换） |
| 配置外部化 | 硬编码 | `application.yml` + `@Value` 注入 |

> **总结**：IoC 容器帮你做了"对象管理"这件事，让你的代码只关心业务逻辑，不关心对象怎么创建、怎么注入、什么时候销毁。

---

## 4.1 注解 —— 声明式编程

Spring Boot 用注解表达"是什么"和"做什么"，代替 XML 配置。每个注解对应一个"你在写什么角色/做什么事的代码"：

| 注解 | 加在什么代码上 | 用途 |
|------|---------------|------|
| `@SpringBootApplication` | 启动类（`main` 方法所在类） | 组合注解，启动 Spring 的入口 |
| `@RestController` | Controller 类 | 处理 HTTP 请求并返回 JSON（Web 层） |
| `@RequestMapping` / `@PostMapping` | Controller 方法 | 把 HTTP 地址映射到 Java 方法 |
| `@Service` | Service 类 | 声明业务逻辑组件（业务层） |
| `@Configuration` | 配置类 | 声明里面有 `@Bean` 方法，用来创建第三方组件 |
| `@Bean` | 配置类的方法 | 把返回的对象注册到容器（如 `ObjectMapper`、`MybatisPlusInterceptor`） |
| `@Resource` / `@Autowired` | 字段 / setter | 告诉容器"把这个对象注入给我" |
| `@Value("${xxx}")` | 字段 | 从 `application.yml` 读取配置值 |
| `@Transactional` | Service 方法 | 声明式事务（后面详讲） |
| `@Component` | 通用类 | 被容器扫描并管理，不属于 Controller/Service 的其他组件 |

```java
@SpringBootApplication          // 组合注解 = @Configuration + @EnableAutoConfiguration + @ComponentScan
@RestController                 // @Controller + @ResponseBody，返回 JSON
@RequestMapping("/api/...")     // 请求路径映射
@Service                        // 声明业务层 Bean
@Configuration                  // 声明配置类（里面放 @Bean）
@Bean                           // 方法返回的对象注册为 Spring 容器管理的 Bean
@Resource / @Autowired          // 依赖注入
@Value("${xxx}")                // 从配置文件读取值
@Slf4j                          // 自动生成 log 字段
```

```java
@RestController
@RequestMapping("/api/setting/warehouse")
public class WarehouseApi {

    @Resource
    private WarehouseApplicationService service;

    @PostMapping("/page")             // POST 请求映射
    public ApiResult<PagedResult<WarehouseVO>> page(@RequestBody WarehouseQuery query) {
        return ApiResult.ok(service.page(query));
    }

    @PostMapping("/save")
    @Operation(summary = "保存仓库")  // Swagger 文档注解
    public ApiResult<Void> save(@RequestBody Warehouse warehouse) {
        service.save(warehouse);
        return ApiResult.ok();
    }
}
```

---

## 4.2 AOP 与代理机制

### Spring 为什么需要代理

```
@Transactional / @Cacheable / @Secured 这些注解的作用是"在方法前后加横切逻辑"。
Spring 不能修改你的源码，所以运行时创建一个代理对象包裹你的 Bean。
调用方法时，先经过代理的增强逻辑，再进真正的方法。
```

**代理的本质**：对方法的调用进行拦截，在方法执行前后插入额外逻辑。

```
外部调用 → 代理对象 → [调用前逻辑] → 真实方法 → [调用后逻辑] → 返回结果
                ↑                           ↑
          事务开启、权限检查         事务提交、日志记录
```

比如 `@Transactional` 的代理拦截过程：

```
proxy.save() 被调用
  → 代理拦截到 save() 调用
  → 开启数据库事务（BEGIN）
  → 调用真正的 save() 方法
  → 真正的 save() 执行完毕
  → 判断：有异常 → ROLLBACK，无异常 → COMMIT
  → 返回给调用方
```

> 所以没有代理，`@Transactional` 这些注解就无法工作。代理是 Spring 声明式功能的执行基础。

### JDK 动态代理 vs CGLIB

| | JDK 动态代理 | CGLIB |
|--|-------------|-------|
| 条件 | 类必须实现接口 | 不需要接口 |
| 原理 | 创建接口的代理实例 | 继承目标类生成子类 |
| 默认使用 | Spring 检测到接口 | 没有接口时 |

### 两个经典问题

**问题 1：为什么 `@Transactional` 放在 `private` 方法上无效？**

```java
@Service
public class UserService {

    @Transactional
    private void saveLog() {     // ❌ 事务不生效
        // ...
    }
}
```

CGLIB 通过继承生成子类来增强方法，但 `private` 方法不能被子类重写，所以增强逻辑无法织入。

> `protected` / `public` 方法上的 `@Transactional` 才有效。

**问题 2：为什么 `this.method()` 调用事务代理失效？**

```java
@Service
public class UserService {

    public void createUser() {
        // ...
        this.saveLog();     // ❌ 这时 this 指向原始对象，不是代理对象
    }

    @Transactional
    public void saveLog() { ... }
}
```

```
外部调用：proxy.createUser()          ✅ 经过代理
  ↓
createUser() 中的 this.saveLog()    ❌ this = 原始对象，不经过代理
```

**解决方式**：注入自身代理

```java
@Service
public class UserService {
    @Resource
    @Lazy    // 避免循环依赖
    private UserService self;

    public void createUser() {
        self.saveLog();     // ✅ 通过代理调用，事务生效
    }

    @Transactional
    public void saveLog() { ... }
}
```

---

## 4.3 `@Transactional` 声明式事务

### 基本用法

```java
@Service
public class WarehouseApplicationService {

    @Resource
    private IWarehouseRepository repository;

    @Transactional(rollbackFor = Exception.class)  // 遇到任何异常都回滚
    public void save(Warehouse warehouse) {
        warehouse.initDefaults();
        repository.save(warehouse);
        sendNotification(warehouse);   // 如果这里抛出异常，保存也回滚
    }
}
```

### 常用配置

```java
@Transactional(readOnly = true)                       // 只读查询优化
@Transactional(rollbackFor = Exception.class)          // 非运行时异常也回滚
@Transactional(propagation = Propagation.REQUIRES_NEW) // 独立新事务
@Transactional(timeout = 30)                           // 超时秒数
```

### 失效场景（面试高频）

| 场景 | 原因 |
|------|------|
| `private` 方法 | 代理无法重写 private 方法 |
| `this.method()` 调用 | `this` 是原始对象，不是代理 |
| `try/catch` 吞了异常 | 事务拦截器收不到异常信号 |
| 异步线程中调用 | 事务绑定在原始线程，新线程拿不到连接 |
| `@Transactional` 加在接口方法上（CGLIB 模式） | CGLIB 代理子类不继承接口注解 |

---

## 4.4 Filter / Interceptor / ControllerAdvice

### Filter（Servlet 过滤器）

请求入口最先经过的地方，**在 Spring 处理请求之前**：

```java
@Component
public class TenantContextFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain) {
        // 1. 从请求头解析租户 ID
        String tenantId = ((HttpServletRequest) request).getHeader("X-Tenant-Id");
        // 2. 设置到 ThreadLocal
        TenantContextHolder.setTenantId(tenantId);
        try {
            chain.doFilter(request, response);
        } finally {
            // 3. 清理（防止内存泄漏）
            TenantContextHolder.clear();
        }
    }
}
```

### `@ControllerAdvice` + `@ExceptionHandler`（全局异常处理）

```java
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(SystemException.class)
    public ApiResult<Void> handleSystem(SystemException e) {
        log.error("系统异常", e);
        return ApiResult.fail(e.getCode(), e.getMessage());
    }

    @ExceptionHandler(Exception.class)
    public ApiResult<Void> handleUnknown(Exception e) {
        log.error("未知异常", e);
        return ApiResult.fail(500, "系统繁忙");
    }
}
```

> 避免每个 Controller 里都写 `try/catch`，一处处理所有异常。

---

## 4.5 Spring 事件机制

```java
// 1. 定义事件
public class WarehouseCreatedEvent extends ApplicationEvent {
    private final Long warehouseId;
    public WarehouseCreatedEvent(Object source, Long warehouseId) {
        super(source);
        this.warehouseId = warehouseId;
    }
}

// 2. 发布事件
@Service
public class WarehouseApplicationService {
    @Resource
    private ApplicationEventPublisher publisher;

    public void save(Warehouse warehouse) {
        repository.save(warehouse);
        publisher.publishEvent(new WarehouseCreatedEvent(this, warehouse.getId()));
    }
}

// 3. 监听事件（触发日志、通知等后续操作）
@Component
public class WarehouseEventListener {
    @EventListener
    public void onWarehouseCreated(WarehouseCreatedEvent event) {
        // 记录日志、发送通知——与保存逻辑解耦
    }
}
```

> 好处：保存仓库和记录日志/发通知**解耦**，即使监听逻辑报错，不影响主流程。
