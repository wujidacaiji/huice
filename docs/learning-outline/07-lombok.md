# 7. Lombok

## 7.1 为什么用 Lombok

消除 Java 类的样板代码（getter、setter、构造方法、toString 等），让代码更简洁。

## 7.2 常用注解

### `@Getter` / `@Setter` —— 最常用

```java
@Getter
@Setter
public class Warehouse {
    private Long id;
    private String warehouseCode;
    private String warehouseName;
    private Integer status;
}
```

等价于手写所有字段的 getter/setter（约 50 行代码 → 5 行注解）。

### `@Slf4j` —— 自动生成日志对象

```java
@Slf4j
@Service
public class WarehouseApplicationService {
    // 自动生成：private static final Logger log = LoggerFactory.getLogger(...)
    public void save() {
        log.info("保存仓库成功, id={}", id);   // 直接使用
    }
}
```

### `@AllArgsConstructor` —— 全参构造

```java
@AllArgsConstructor
@Getter
public static class InnerRedissonClient {
    private RedissonClient redisson;
}
```

等价于手动写 `public InnerRedissonClient(RedissonClient redisson) { this.redisson = redisson; }`。

### `@UtilityClass` —— 工具类

```java
@UtilityClass
public class JacksonUtils {
    // 所有方法自动变成 static，构造方法自动设为 private
    public static <T> T parse(String json, Class<T> clazz) { ... }
}
```

> 防止外部 `new JacksonUtils()`，强制通过 `JacksonUtils.parse()` 调用。

### `@SneakyThrows` —— 绕过受检异常

```java
@UtilityClass
public class JacksonUtils {

    @SneakyThrows    // 不必在方法上写 throws IOException
    public static <T> T parse(String json, Class<T> clazz) {
        return objectMapper.readValue(json, clazz);  // readValue 声明了 IOException
    }
}
```

> 适合工具类中**确定不会发生异常**的调用，不要滥用。

## 7.3 注意事项

**不要在大类上使用 `@Data`**：

```java
// ❌ @Data = @Getter + @Setter + @ToString + @EqualsAndHashCode + @RequiredArgsConstructor
// 给一个含 30+ 字段的实体类加 @Data，toString 和 equals/hashCode 生成大量冗余代码，
// equals/hashCode 可能包含不必要的字段（如大文本字段），影响性能。
@Data
public class LargeEntity { ... }

// ✅ 按需声明，精确控制
@Getter
@Setter
public class LargeEntity {
    // @EqualsAndHashCode.Exclude 标记不需要的字段
    @EqualsAndHashCode.Exclude
    private String largeTextField;
}

// ✅ 或者根本不生成 equals/hashCode，只加 @Getter @Setter
@Getter
@Setter
public class WarehouseEntity {
    private Long id;
    private String warehouseCode;
    // ...
}
```

> **经验**：`@Getter` `@Setter` `@Slf4j` 是最实用的三个注解。需要构造方法时加 `@AllArgsConstructor`。尽量避免用 `@Data`。
