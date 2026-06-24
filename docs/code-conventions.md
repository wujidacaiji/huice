# 前后端代码规范

## 一、后端规范（Java / Spring Boot）

### 1.1 命名规范

| 元素 | 规范 | 示例 |
|------|------|------|
| 类名 | PascalCase | `WarehouseService` |
| 抽象类 | Abstract / Base 开头 | `AbstractBaseService`, `BaseEntity` |
| 异常类 | Exception 结尾 | `BusinessException` |
| 测试类 | Test 结尾 | `WarehouseServiceTest` |
| 方法名 | camelCase | `findByCode` |
| 常量 | UPPER_SNAKE_CASE | `DEFAULT_STATUS` |
| 包名 | 全小写 | `com.huice.study.setting.interfaces.web` |
| REST 路径 | kebab-case | `/api/setting/warehouse/list` |
| 数据库列 | snake_case | `warehouse_name` |
| 布尔变量 | 禁止加 is 前缀 | `deleted`（非 `isDeleted`） |
| 数据库表名 | `{domain}_{entity}` | `purchase_order`、`goods_sku` |
| 数据库列 | snake_case | `warehouse_name` |
| 索引 | `idx_表名_字段名` / `uk_表名_字段名` | `idx_warehouse_status` |

### 1.2 编码约定

**Lombok**
- 避免使用 `@Data`（`@EqualsAndHashCode` 可能引发问题）

**OOP 规约**
- 重写 `equals` 必须重写 `hashCode`
- 构造器禁止塞入业务逻辑，仅做参数赋值
- 不要将 `Map` 当 DTO 使用，必须定义明确的 POJO 类

**集合处理**
- 初始化集合时若已知大小，指定容量避免频繁扩容
  ```java
  // 推荐（已知大小 16）
  List<String> list = new ArrayList<>(16);
  ```
- 不确定大小时不指定容量，由 JDK 自动扩容
- `foreach` 循环中不要进行 `remove` / `add` 操作，使用 `Iterator`
  ```java
  // 不推荐
  for (String item : list) {
      if (condition) list.remove(item);
  }

  // 推荐
  Iterator<String> it = list.iterator();
  while (it.hasNext()) {
      if (condition) it.remove();
  }
  ```
- `Arrays.asList()` 返回不可变列表，不可调用 `add` / `remove`
- 优先使用 `List.of()`、`Map.of()`、`Set.of()` 创建不可变集合

**并发处理**
- 如无必要，不要使用 JDK 线程池；如需使用，通过 Spring Boot 的 `ThreadPoolTaskExecutor` 配置类统一管理
  ```java
  @Bean(name = "asyncExecutor")
  public ThreadPoolTaskExecutor asyncExecutor() {
      ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
      executor.setCorePoolSize(10);
      executor.setMaxPoolSize(50);
      executor.setQueueCapacity(1024);
      executor.setRejectedExecutionHandler(new ThreadPoolExecutor.AbortPolicy());
      executor.setThreadNamePrefix("async-");
      executor.initialize();
      return executor;
  }
  ```
- `SimpleDateFormat` 是线程不安全的，使用 `DateTimeFormatter` 替代
- 锁范围内不要包含耗时的 I/O 操作

**控制语句**
- 使用卫语句减少嵌套深度，超过 3 层必须重构
  ```java
  // 不推荐
  if (condition1) {
      if (condition2) {
          // 业务逻辑
      }
  }

  // 推荐
  if (!condition1) return;
  if (!condition2) return;
  // 业务逻辑
  ```
- 避免使用 `if-else` 超过 3 层，改用策略模式或表驱动

**常量与魔法值**
- 禁止魔法值直接出现在代码中，必须定义为常量
  ```java
  // 不推荐
  if (status == 1) { ... }

  // 推荐
  private static final Integer STATUS_ENABLED = 1;
  ```
- 常量统一放在常量类或枚举中

**API 响应**
- 不要使用 `@PathVariable`，统一使用 `@RequestBody`
  ```java
  // 不推荐
  @GetMapping("/warehouse/{id}")
  public ApiResult get(@PathVariable Long id)

  // 推荐
  @PostMapping("/warehouse/get")
  public ApiResult get(@RequestBody IdQuery query)
  ```
- 单字段 JSON 入参，使用项目中自定义的 `@JsonArg` 注解，无需定义包装对象
- 所有操作统一使用 POST，不要使用 GET / PUT / DELETE
- 分页查询入参继承 `PageQuery`，出参使用 `PageResult`

**对象转换**
- 使用静态工厂方法 `of()` / `fromXXX()` / `toXXX()` 进行 VO / Entity 转换
- static 方法放在哪个类，取决于 MODEL 所在的 DDD 层级及依赖关系：
  ```java
  // interfaces 层 VO → 可依赖 domain 层 Entity，提供 of(Entity) 或 from(Entity)
  public class WarehouseVO {
      public static WarehouseVO from(Warehouse entity) { ... }
      public static List<WarehouseVO> from(List<Warehouse> entities) { ... }
  }

  // domain 层 Entity → 不依赖 interfaces 层 VO，不可反向转换
  public class Warehouse { ... }

  // application 层 DTO → 可依赖多层，酌情提供双向转换
  public class WarehouseDTO {
      public static WarehouseDTO from(Warehouse entity) { ... }
      public Warehouse toEntity() { ... }
  }
  ```
- 遵循依赖方向：interfaces → application → domain，不可反向
- 禁止使用 `BeanUtils.copyProperties`（反射性能差），直接用 setter/getter 或 Builder

**枚举**
- 使用 `code` + `desc` 模式，提供 `fromCode(Integer)` 静态方法
  ```java
  @Getter
  @AllArgsConstructor
  public enum WarehouseStatus {
      ENABLED(1, "启用"),
      DISABLED(2, "禁用");

      private final Integer code;
      private final String desc;

      public static WarehouseStatus fromCode(Integer code) { ... }
  }
  ```

**异常处理**
- 业务异常抛出 `BusinessException`，由 `GlobalExceptionHandler` 统一处理
- 如果无必要，不要在 Controller 中 try-catch 业务异常
- catch 异常必须处理，不能吞掉异常

**日志规范**
- 尽量减少日志打印，错误及异常时应打印日志
- 使用 SLF4J 接口，配合 `@Slf4j` 注解
- 日志占位符替代字符串拼接
  ```java
  // 不推荐
  log.info("save warehouse: " + warehouse.getId());

  // 推荐
  log.info("save warehouse: {}", warehouse.getId());
  ```
- 日志分级使用：ERROR（异常）→ WARN（预期外）→ INFO（关键流程）→ DEBUG（调试）

**ID 策略**
- 使用 Snowflake 算法生成分布式 ID，类型为 `Long`
- 实体 ID 统一使用 `Long`（包装类型），不用 `long`

- 优先使用 Apache Commons（`commons-lang3`、`commons-io`、`commons-codec`），不要使用 Hutool；如无必要，不要手写

**MyBatis-Plus**
- Entity 字段使用包装类型（`Integer`， `Long`），DB 可空字段映射为 `null`
- 简单查询使用 LambdaQueryWrapper，复杂查询使用 XML

**SQL 与数据库**
- 避免 SQL 注入，禁止拼接 SQL 字符串，使用 MyBatis-Plus 或 XML 参数绑定

### 1.3 多租户

- 后端通过 `TenantContextHolder` 获取当前租户
- 所有 SQL 查询自动拼接租户过滤条件

---

## 二、前端规范（Vue 3 / TypeScript）

### 2.1 命名规范

| 元素 | 规范 | 示例 |
|------|------|------|
| 组件名 | 多单词 PascalCase | `WarehouseForm.vue` |
| 目录名 | kebab-case | `setting/warehouse/` |
| 方法名 | camelCase | `fetchData` |
| 常量 | UPPER_SNAKE_CASE | `MAX_FILE_SIZE` |
| 响应式变量 | camelCase | `userList` |
| 事件名 | kebab-case | `@confirm-delete` |
| Props | camelCase（模板中 kebab-case） | `:page-size` |

### 2.2 组件规范

**书写风格**
- 使用 Composition API + `<script setup lang="ts">` 或 TSX

```vue
<script setup lang="ts">
import { ref, computed } from 'vue'

const count = ref(0)
const doubled = computed(() => count.value * 2)
</script>

<template>
  <div>{{ doubled }}</div>
</template>

<style scoped lang="scss">
/* 样式 */
</style>
```

**组件设计**
- 单一职责：一个组件只做一件事
- Props 类型必须明确声明，不要用 `any`
- 禁止直接修改 Props，使用 emit 通知父组件
- 复杂组件优先使用 `v-model` 或 `defineModel` 实现双向绑定

### 2.3 TypeScript 规范

- 接口命名使用 `I` 前缀（如 `IWarehouseQuery`）
- 避免使用 `any`，优先使用 `unknown` + 类型守卫
- 业务数据类型优先使用 `interface`，联合类型使用 `type`

### 2.4 表格与下拉

- 表格使用 AG-Grid
- 下拉列表数据量大时使用虚拟滚动

### 2.5 API 调用

- 所有 API 通过 OpenAPI 生成的客户端调用（`serverApi`）
- 不要直接调用 `axios`
- 尽量使用 `async/await`，不要使用 `promise.then()`
- 生成的客户端代码放置于 `openapi/` 目录，不手动修改
- 更新 API 客户端流程：
  ```bash
  npm run openapi:fetch   # 从后端获取最新 OpenAPI JSON
  npm run openapi         # 重新生成客户端代码
  ```

### 2.6 路由规范

- 使用 Hash 模式
- 路由路径使用 kebab-case：`/app/settings/warehouse`
- 页面组件使用动态导入：
  ```ts
  () => import('@/pages/setting/warehouse/index.vue')
  ```
- 菜单配置与路由定义统一在 `router/index.ts` 中

### 2.7 样式规范

- 使用 SCSS（`.scss`）
- 组件样式使用 `scoped` 隔离
- 全局变量定义在 `assets/css/` 中
- 类名使用 kebab-case

### 2.8 状态管理

- 不引入 Pinia / Vuex

### 2.9 Git 提交

- 提交信息格式：`<type>(<scope>): <subject>`
- type: `feat` / `fix` / `refactor` / `docs` / `style` / `chore`
- scope: `backend` / `frontend` / `docs`

