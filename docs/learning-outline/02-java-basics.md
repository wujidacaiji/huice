# 2. Java 基础

## 2.1 GC（垃圾回收）—— 有 GC 与无 GC 的区别

### 什么是 GC

JVM 自动追踪堆上对象的引用，回收不再被引用的对象内存。Java 程序员**不需要手动释放内存**：

```java
// Java：new 出来的对象用完即弃，GC 自动回收
public void process() {
    List<String> list = new ArrayList<>();  // 堆上分配
    list.add("hello");
    // 方法结束，list 不再被引用 → GC 择机回收
}
```

### 有 GC vs 无 GC

| 特性 | Java（有 GC） | C++ / Rust（无 GC） |
|------|--------------|---------------------|
| 内存管理 | 运行时自动回收 | 手工 delete / 所有权规则 |
| 常见 bug | 内存泄漏（极少） | 内存泄漏、野指针、悬垂引用 |
| 开发效率 | 高，专注于业务 | 低，需操心生命周期 |
| 性能 | 有 STW（暂停）开销 | 无 GC 开销，可预测性强 |
| 适用场景 | 业务系统、Web 应用 | 系统编程、游戏引擎、嵌入式 |

### 原生类型为什么不需要 GC

```java
// 原生类型：分配在栈上，方法结束自动弹出栈，无需 GC
public int sum() {
    int a = 1;     // 栈
    int b = 2;     // 栈
    return a + b;  // 方法结束，a、b 自动销毁
}

// 包装类型（对象）：分配在堆上，GC 决定何时回收
public Integer sum() {
    Integer a = Integer.valueOf(1);  // 堆，可能复用常量池
    Integer b = Integer.valueOf(2);  // 堆
    return a + b;                    // GC 后续回收
}
```

### 什么时候用原生类型，什么时候用包装类型

```java
// ✅ 用原生类型：局部变量、计数器、大量计算的场景
long count = 0;
for (int i = 0; i < 1_000_000; i++) { count += i; }

// ✅ 用包装类型：泛型、集合、ORM、需要 null 语义
Map<Long, String> map = new HashMap<>();    // 泛型必须用包装类型
Integer status = null;                       // null 表示"未设置"
```

> **自动装箱/拆箱陷阱**：`Integer sum = 0; for (int i = 0; i < 10000; i++) sum += i;` 这里每次循环都创建新的 `Integer` 对象，大量触发 GC。大批量数值计算应避包装类型。

---

## 2.2 JDK 常用类

### `String` —— 不可变字符串

```java
String s1 = "hello";
String s2 = "hello";
String s3 = new String("hello");

s1 == s2;         // true （常量池中同一个对象）
s1 == s3;         // false（s3 是 new 出来的新对象）
s1.equals(s3);    // true （equals 比较内容）

// String 不可变：所有"修改"操作都返回新字符串
String s = "a";
s = s + "b";      // 不是在原字符串上追加，而是创建了 "ab" 的新对象
```

> **`==` 比较引用（是不是同一个对象），`equals` 比较内容（值是否相等）**。`String` 重写了 `equals`，所以判断字符串是否相等永远用 `equals()`。

### `==` vs `equals()` 完整对比

```java
// == 比较：两个变量是否指向同一个内存地址（引用相同）
String a = new String("hello");
String b = new String("hello");
System.out.println(a == b);            // false（两个不同的对象）
System.out.println(a.equals(b));       // true（内容相同）

// 包装类型的 ==
Integer x = 127;
Integer y = 127;
System.out.println(x == y);            // true（-128~127 缓存，同一对象）

Integer p = 128;
Integer q = 128;
System.out.println(p == q);            // false（超出缓存范围，不同对象）
System.out.println(p.equals(q));       // true（内容相同）
```

> **经验法则**：所有对象比较都用 `equals()`，除非你确定想比较的是"是不是同一个对象"。

### 包装类与缓存

```java
Integer a = Integer.valueOf(100);   // 推荐写法，会用缓存
Integer b = Integer.valueOf(100);
System.out.println(a == b);         // true（-128~127 范围内复用缓存对象）

Integer c = 100;                    // 自动装箱，等价于 valueOf
Integer d = 100;
System.out.println(c == d);         // true（同样走缓存）

// 浮点数包装类没有缓存
Double e = 1.0;
Double f = 1.0;
System.out.println(e == f);         // false
```

### `BigDecimal` —— 精确小数运算

```java
// 用 double 做金额计算会精度丢失
double result = 0.1 + 0.2;          // 0.30000000000000004 ❌

// 用 BigDecimal
BigDecimal a = new BigDecimal("0.1");  // 构造参数必须用 String
BigDecimal b = new BigDecimal("0.2");
BigDecimal sum = a.add(b);             // 0.3 ✅

BigDecimal price = new BigDecimal("99.90");
BigDecimal tax = price.multiply(new BigDecimal("0.13"));
System.out.println(tax.setScale(2, RoundingMode.HALF_UP));  // 保留两位小数，四舍五入
```

> 金额、利率、税率等场景必须用 `BigDecimal`。构造时传 String 而非 double。

### 日期类

```java
// Java 8 之前：Date + Calendar —— 可变、线程不安全、API 混乱
Date date = new Date();
System.out.println(date.getYear() + 1900);  // getYear() 返回的是 1900 年偏移量

// Java 8 之后：LocalDateTime —— 不可变、线程安全、API 清晰
LocalDateTime now = LocalDateTime.now();
LocalDateTime tomorrow = now.plusDays(1);
boolean before = now.isBefore(tomorrow);     // true
DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd");
System.out.println(now.format(fmt));         // "2024-01-01"
```

> 项目中全部使用 `LocalDateTime`，不用 `Date`。

### `Object` 的三个关键方法

```java
public class User {
    private Long id;
    private String name;

    // equals：定义"两个对象怎样算相等"
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        User user = (User) o;
        return Objects.equals(id, user.id);
    }

    // hashCode：与 equals 保持一致 —— 相等的对象必须有相同的 hashCode
    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    // toString：方便打印调试
    @Override
    public String toString() {
        return "User{id=" + id + ", name='" + name + "'}";
    }
}
```

> **规则**：重写 `equals` 必须重写 `hashCode`。如果两个对象 `equals` 返回 true，它们的 `hashCode` 必须相等。反过来说，`hashCode` 相等不一定 `equals`。

### `List` / `Set` / `Map` 集合

```java
// List：有序、可重复
List<String> list = new ArrayList<>();
list.add("a"); list.add("b"); list.add("a");   // [a, b, a]
String first = list.get(0);                      // "a"

// Set：不可重复，常用于去重
Set<String> set = new HashSet<>();
set.add("a"); set.add("b"); set.add("a");       // [a, b]（重复的 a 被忽略）

// Map：键值对
Map<String, Integer> map = new HashMap<>();
map.put("apple", 5);
map.put("banana", 3);
Integer count = map.get("apple");               // 5
```

### Map 的 key 与 `hashCode` / `equals`

```java
// HashMap 查找 key 的过程：
// 1. 调用 key.hashCode() 找到桶（bucket）
// 2. 如果桶里有多个元素（哈希冲突），再用 key.equals() 逐一比对

// 所以：作为 Map key 的类必须正确重写 hashCode 和 equals
Map<User, String> userMap = new HashMap<>();

User u1 = new User(1L, "张三");
User u2 = new User(1L, "张三");    // 和 u1 逻辑相等

userMap.put(u1, "数据A");
String value = userMap.get(u2);     // 如果 User 没重写 hashCode → null ❌
                                    // 如果 User 重写了 hashCode 和 equals → "数据A" ✅
```

> **结论**：用自定义对象做 Map key 时，务必重写 `hashCode` 和 `equals`。通常直接用 `Long` / `String` 做 key 更省心。

### `StringBuilder` — 字符串拼接

```java
// ❌ 循环中直接用 + 拼接：每次创建新 String 对象
String s = "";
for (int i = 0; i < 1000; i++) { s += i; }   // 性能极差

// ✅ 用 StringBuilder：可变对象，不重复创建
StringBuilder sb = new StringBuilder();
for (int i = 0; i < 1000; i++) { sb.append(i); }
String s = sb.toString();
```

### `Comparable` / `Comparator`

```java
// Comparable：类自身实现"自然排序"
public class User implements Comparable<User> {
    private int age;
    @Override
    public int compareTo(User o) { return this.age - o.age; }
}

// Comparator：分离排序逻辑，灵活切换排序规则
Comparator<User> byAge = Comparator.comparingInt(User::getAge);
Comparator<User> byName = Comparator.comparing(User::getName);
list.sort(byAge.thenComparing(byName));
```

### `Optional<T>` — 优雅处理 null

```java
// 不用 Optional：到处判空，容易遗漏
public String getUserName(User user) {
    if (user != null) {
        Address addr = user.getAddress();
        if (addr != null) {
            return addr.getCity();
        }
    }
    return "未知";
}

// 用 Optional：链式调用，null 安全
public String getUserName(User user) {
    return Optional.ofNullable(user)
        .map(User::getAddress)
        .map(Address::getCity)
        .orElse("未知");
}
```

### `Objects` — null 安全工具

```java
// 手动判空
if (str != null && str.equals("hello")) { }

// Objects.equals — 自动处理 null
if (Objects.equals(str, "hello")) { }

// Objects.hash — 重写 hashCode 的标准写法
public int hashCode() {
    return Objects.hash(id, name, status);
}
```

---

## 2.3 Lambda 与函数式接口

Lambda 是**匿名内部类的简化写法**，核心是"把行为作为参数传递"：

```java
// 旧写法：匿名内部类
button.addActionListener(new ActionListener() {
    @Override
    public void actionPerformed(ActionEvent e) {
        System.out.println("点击");
    }
});

// Lambda 写法
button.addActionListener(e -> System.out.println("点击"));

// 项目中的例子：自定义 Jackson 配置（函数式接口）
@Bean
public Jackson2ObjectMapperBuilderCustomizer customizer() {
    return builder -> {          // Lambda
        builder.serializerByType(Long.class, ToStringSerializer.instance);
    };
}
```

### 常见函数式接口

```java
Supplier<Long>      // 提供值：() -> result
Consumer<String>    // 消费值：(param) -> void
Function<T, R>      // 转换：(T) -> R
Predicate<T>        // 判断：(T) -> boolean
```

> 项目中 `IdGenerator.register(() -> snowflake.nextId())` 就是 `Supplier<Long>`。

---

## 2.4 Java 8 Stream —— 用例子说明"有什么用"

### 场景：从订单列表中找出金额 > 100 的已支付订单，按金额排序，输出订单号

```java
// ❌ 传统方式：for 循环 + if + 临时集合
List<String> result = new ArrayList<>();
for (Order order : orders) {
    if (order.getAmount() > 100 && "PAID".equals(order.getStatus())) {
        result.add(order.getOrderNo());
    }
}
Collections.sort(result);

// ✅ Stream 方式：一行描述"要做什么"，而不是"怎么做"
List<String> result = orders.stream()
    .filter(o -> o.getAmount() > 100 && "PAID".equals(o.getStatus()))
    .map(Order::getOrderNo)
    .sorted()
    .collect(Collectors.toList());
```

**Stream 的好处：**
- **声明式**：表达"要什么"而非"怎么遍历"——代码就是需求文档
- **链式调用**：过滤 → 转换 → 排序 → 收集，一气呵成
- **并行简单**：`.stream()` 改成 `.parallelStream()` 即可利用多核

### 更多例子

```java
// 分组统计：按状态统计订单数量
Map<String, Long> countByStatus = orders.stream()
    .collect(Collectors.groupingBy(Order::getStatus, Collectors.counting()));
// 结果：{PAID: 30, UNPAID: 10, CANCELED: 2}

// 判断是否存在匹配
boolean hasExpensive = orders.stream()
    .anyMatch(o -> o.getAmount() > 10000);

// 提取某个字段到 Set
Set<String> names = users.stream()
    .map(User::getName)
    .collect(Collectors.toSet());
```

---

## 2.5 接口（Interface）

### 接口解决了什么问题

假设没有接口，代码直接依赖具体类：

```java
// 没有接口：WarehouseApplicationService 直接依赖 RedissonDistributedLock
@Service
public class WarehouseApplicationService {
    @Resource
    private RedissonDistributedLock distributedLock;   // 直接指定了 "用 Redis 实现"
}
```

现在出了一个问题：要换一种锁的实现（比如改用 ZooKeeper），或者 Redis 挂了要降级到数据库锁——你必须**修改 `WarehouseApplicationService` 的代码**。这就是"耦合"：高层依赖了低层的具体实现。

```java
// 有接口：WarehouseApplicationService 只依赖接口 IDistributedObjectLock
@Service
public class WarehouseApplicationService {
    @Resource
    private IDistributedObjectLock distributedLock;     // 依赖抽象，不依赖具体
}
```

现在换实现只需要改 Spring 配置（或加新实现类），`WarehouseApplicationService` **一行代码都不用改**。

### 接口的用途和价值

| 问题 | 没有接口 | 有接口 |
|------|---------|--------|
| 替换实现 | 要改调用方代码 | 调用方完全不变，加新实现类即可 |
| 单元测试 | 只能测真实 Redis | 可以用 Mock 实现替代，单元测试可靠又快速 |
| 系统耦合度 | 高层依赖低层，牵一发动全身 | 高层依赖抽象，低层可独立替换 |
| 多人协作 | DemoService 写完了，别人才能用 | 先定接口，前后端/多人可以并行开发 |

### 什么时候用接口

```java
// ✅ 适用：有替换/扩展可能的逻辑（大多业务场景）
// 比如：不同存储方式、不同第三方服务、不同算法策略
public interface IWarehouseRepository {
    void save(Warehouse warehouse);
    Warehouse findById(Long id);
}

// ❌ 不适用：没有替换场景的内部逻辑
// 比如：一个简单的分页查询，项目里不会换框架
// 这种情况下直接注入 Mapper 即可，不必硬加接口
```

> **简单判断标准**：如果你能想到"以后可能换另一种实现"或者"不同环境需要不同实现"，就用接口。

### 代码示例

```java
// 1. 定义接口 —— 只规定"能做什么"
public interface IDistributedObjectLock {
    ISingleObjectLocker lock(String type, Long id);
}

// 2. 实现接口 —— 具体怎么做由实现类决定
@Component
public class DistributedObjectLock implements IDistributedObjectLock {
    @Override
    public ISingleObjectLocker lock(String type, Long id) {
        // Redisson 具体实现...
    }
}

// 3. 使用方 —— 只依赖接口
@Service
public class WarehouseApplicationService {
    @Resource
    private IDistributedObjectLock distributedLock;  // 面向接口编程
}
```

---

## 2.6 异常处理

### try-catch-finally 结构

```java
try {
    // 可能抛出异常的代码
    int result = 1 / 0;            // 抛出 ArithmeticException
} catch (ArithmeticException e) {
    // 捕获特定异常，做处理
    log.error("除法异常", e);
} catch (Exception e) {
    // 捕获更通用的异常（兜底）
    log.error("未知异常", e);
} finally {
    // 不管有没有异常，都会执行
    // 通常用于释放资源（关闭文件、数据库连接等）
    closeResource();
}
```

### 受检异常（Checked）vs 非受检异常（Unchecked）

```java
// 受检异常（Checked Exception）：编译器强制你处理，不处理编译不过
// 常见的：IOException、SQLException、ParseException
public void readFile() {
    // ❌ 编译报错：Unhandled IOException
    FileInputStream fis = new FileInputStream("test.txt");
}

// ✅ 两种处理方式：

// 方式一：throws 声明抛出，交给调用者
public void readFile() throws IOException {
    FileInputStream fis = new FileInputStream("test.txt");
}

// 方式二：try-catch 自己处理
public void readFile() {
    try {
        FileInputStream fis = new FileInputStream("test.txt");
    } catch (IOException e) {
        log.error("文件读取失败", e);
    }
}

// 非受检异常（RuntimeException）：编译器不强制处理
// 常见的：NullPointerException、IllegalArgumentException、
//        IndexOutOfBoundsException、ArithmeticException
public void process(String str) {
    // 可以不处理 NPE
    str.length();   // 如果 str 为 null，运行时抛出 NPE
}
```

### 常见异常

| 异常 | 触发场景 |
|------|---------|
| `NullPointerException` | 调用了 `null` 对象的方法或属性 |
| `IllegalArgumentException` | 方法参数不合法（如负数传给期望正数的参数） |
| `IndexOutOfBoundsException` | 数组/列表索引越界 |
| `ArithmeticException` | 除零等算术错误 |
| `NumberFormatException` | 字符串转数字格式不对（如 `"abc"` 传给 `Integer.parseInt`） |
| `IOException` | IO 操作失败（文件不存在、网络断开） |
| `DuplicateKeyException`（Spring） | 数据库唯一约束冲突 |
| `DataIntegrityViolationException`（Spring） | 数据库完整性约束违反 |

### try-with-resources —— 自动释放资源

```java
// 传统写法：finally 中手动关闭资源，容易漏
FileInputStream fis = null;
try {
    fis = new FileInputStream("test.txt");
    // 读文件
} catch (IOException e) {
    log.error("异常", e);
} finally {
    if (fis != null) {
        fis.close();    // 容易忘写
    }
}

// try-with-resources：实现了 AutoCloseable 的资源自动关闭
try (FileInputStream fis = new FileInputStream("test.txt");
     FileOutputStream fos = new FileOutputStream("out.txt")) {
    // 读写文件
} catch (IOException e) {
    log.error("异常", e);
}
// 离开 try 块时，fis 和 fos 自动 close()
```

> 项目中 `DistributedObjectLock.java` 的 `ISingleObjectLocker` 实现了 `AutoCloseable`，所以可以用 try-with-resources 自动释放分布式锁。

### 异常处理建议

```java
// ❌ 吃异常（空的 catch 块）
try {
    doSomething();
} catch (Exception e) {
    // 什么都没做——异常被吞了，问题找不到
}

// ❌ 打印完不处理
try {
    doSomething();
} catch (Exception e) {
    e.printStackTrace();    // 只是打印，业务逻辑并未恢复
}

// ✅ 合适的做法
try {
    doSomething();
} catch (BusinessException e) {
    // 已知业务异常：返回友好错误提示
    return ApiResult.fail(e.getMessage());
} catch (Exception e) {
    // 未知异常：记日志，返回通用错误
    log.error("系统异常", e);
    return ApiResult.fail("系统繁忙");
}
```

---

## 2.7 日期与时间 API

```java
// Java 8 以前：Date + SimpleDateFormat —— 线程不安全
SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");  // ❌ 不能共用
Date now = new Date();
String formatted = sdf.format(now);

// Java 8 以后：LocalDateTime + DateTimeFormatter —— 线程安全
DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
LocalDateTime now = LocalDateTime.now();
String formatted = now.format(fmt);        // "2024-01-01 12:00:00"

// 日期计算
LocalDateTime tomorrow = now.plusDays(1);
LocalDateTime lastMonth = now.minusMonths(1);

// 比较
boolean isBefore = now.isBefore(deadline);
```

> 项目中实体类的所有时间字段都用 `LocalDateTime`，不再用 `Date`。`JacksonConfiguration.java` 演示了如何全局配置 `LocalDateTime` 的序列化格式。

---

## 2.7 Apache Commons 常用工具

### 字符串操作（StringUtils）

```java
// 判空 —— 同时检查 null、空串、空白字符串
if (StringUtils.isBlank(str)) { ... }         // 检查 null + "" + "   "
if (StringUtils.isNotBlank(str)) { ... }

// 不用工具时的写法：
if (str == null || str.trim().isEmpty()) { ... }   // 容易忘判 null

// 截取
StringUtils.substring("hello world", 0, 5);        // "hello"
StringUtils.left("hello", 3);                       // "hel"
StringUtils.right("hello", 2);                      // "lo"

// 拼接
StringUtils.join(Arrays.asList("a", "b", "c"), ",");  // "a,b,c"

// 补全
StringUtils.leftPad("123", 6, "0");    // "000123"

// 默认值
StringUtils.defaultIfBlank(name, "未知");   // name 为 blank 时返回 "未知"
```

### 集合操作（CollectionUtils）

```java
// 判空
if (CollectionUtils.isEmpty(list)) { ... }
if (CollectionUtils.isNotEmpty(list)) { ... }

// 取交集、并集
CollectionUtils.intersection(listA, listB);    // 交集
CollectionUtils.union(listA, listB);           // 并集

// 判断包含
CollectionUtils.containsAny(list, Set.of(1, 2, 3));   // 是否包含 1、2、3 的任意一个
```

### 对象操作

```java
// 比较两个对象是否相等（自动处理 null）
boolean eq = ObjectUtils.equals(obj1, obj2);

// 取第一个非 null 值
String result = ObjectUtils.firstNonNull(str1, str2, "默认值");
```

### 哈希/加密（DigestUtils / commons-codec）

```java
// MD5
String md5 = DigestUtils.md5Hex("hello");           // "5d41402abc4b2a76b9719d911017c592"

// SHA-256
String sha256 = DigestUtils.sha256Hex("hello");     // 64 位十六进制字符串

// 常用于：密码加密存储、接口签名校验、文件完整性校验
```

> 项目 `pom.xml` 中已引入 `commons-codec` 依赖，直接使用 `DigestUtils` 即可。

---

## 2.8 JSON / Jackson

### 核心用法

```java
// Java 对象 → JSON 字符串
String json = objectMapper.writeValueAsString(user);
// 结果：{"id":1,"name":"张三","createTime":"2024-01-01 12:00:00"}

// JSON 字符串 → Java 对象
User user = objectMapper.readValue(json, User.class);

// 泛型反序列化（如 List<User>）
Type type = objectMapper.getTypeFactory()
    .constructCollectionType(List.class, User.class);
List<User> list = objectMapper.readValue(json, type);
```

### Long 精度丢失 —— 为什么项目中要把 Long 序列化为 String

```js
// JavaScript 中：Number 精度只有 53 位
JSON.parse('{"id": 12345678901234567}').id
// 结果：12345678901234568   ← 精度丢失！末尾 67 变成了 68
```

```java
// 项目中的解决方式：Long → String
builder.serializerByType(Long.class, ToStringSerializer.instance);
// JSON 中变成 {"id": "12345678901234567"}，前端解析无精度损失
```

> 同理，`BigDecimal`（金额）也序列化为 String，避免精度丢失和科学计数法。

### `failOnUnknownProperties(false)`

```java
builder.failOnUnknownProperties(false);
```

前端传了接口未定义的字段时不报错，API 升级时添加新字段不影响旧客户端。
