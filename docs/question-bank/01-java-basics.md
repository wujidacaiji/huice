# Java 基础

1. Java 中哪些类型分配在栈上，哪些分配在堆上？为什么原生类型不需要 GC？

   **答案：** 原生类型在栈上，方法结束自动释放。对象在堆上，无人引用后 GC 回收。原生类型不经过堆，无需 GC。

2. 项目中 Jackson 配置将 Long 序列化为 String，这是为什么？如果不这样做前端会有什么问题？

   **答案：** JS 的 Number 只有 53 位精度，存不下 64 位 Long。不做处理前端 JSON.parse 会精度丢失，所以序列化为 String。

3. String 为什么是不可变的？String s = "a"; s = s + "b"; 发生了什么？

   **答案：** String 类没有提供修改内部 char[] 的方法，所有"修改"操作都返回新对象。s = s + "b" 创建了 "ab" 的新 String 对象，原 "a" 仍存在。

4. 判断两个字符串是否相等用 == 还是 equals()？为什么？

   **答案：** 用 equals()。== 比较引用地址，equals() 比较内容。String 重写了 equals。

5. Integer a = 100; Integer b = 100; a == b 的结果是什么？换成 128 呢？为什么？

   **答案：** 100 时 true（-128~127 走缓存，同一对象）；128 时 false（超出缓存范围，不同对象）。判断相等用 equals()。

6. BigDecimal 做金额计算时，构造参数用 String 还是 double？为什么？

   **答案：** 用 String。new BigDecimal(0.1) 因为 double 本身不精确，得到 0.10000000000000000555。

7. 项目中 IDistributedObjectLock 为什么要设计成接口？如果不使用接口会有什么问题？

   **答案：** 面向接口编程，替换实现（如 Redis 换 ZooKeeper）时调用方不用改代码。没有接口则高层直接依赖具体实现，耦合紧密难以替换。

8. 项目中为什么所有自定义异常都继承 RuntimeException？这跟 @Transactional 有什么关系？

   **答案：** Spring @Transactional 默认只对 RuntimeException 回滚，对 checked exception 不回滚。继承 RuntimeException 确保业务异常触发事务回滚。如果非要继承 Exception，需加 rollbackFor = Exception.class。

9. try-with-resources 解决了什么问题？项目中哪里用到了这一特性？

   **答案：** 自动关闭实现了 AutoCloseable 的资源，避免 finally 中手动 close 遗漏。项目中 ISingleObjectLocker 继承 AutoCloseable，分布式锁可以用 try-with-resources 自动释放。

10.LocalDateTime 和 Date 有什么区别？项目中为什么用 LocalDateTime？

    **答案：** Date 可变、线程不安全、API 混乱（如 getYear() 返回 1900 偏移量）。LocalDateTime 不可变、线程安全、API 清晰（如 plusDays、isBefore），Java 8 后推荐使用。

11.Java 8 Stream 相比传统 for 循环有什么优势？

    **答案：** 声明式编程——表达"要什么"而不是"怎么遍历"。链式调用（filter → map → collect）代码即文档。parallelStream 能轻松利用多核。

12.在循环中拼接大量字符串，为什么推荐用 StringBuilder 而不是直接用 +？

    **答案：** 循环中用 + 拼接，每次迭代都创建新的 String 对象（String 不可变），大量对象触发频繁 GC。StringBuilder 在内部缓冲区追加，整个循环只用一个对象，不重复分配内存。

13.StringUtils.isBlank() 比手写 str == null || str.trim().isEmpty() 好在哪里？

    **答案：** isBlank 同时检查 null、空串和空白字符串，一行解决且不会漏判 null（手写容易忘）。

14.重写 equals 通常也要重写 hashCode，这是为什么？不重写会有什么问题？

    **答案：** HashMap/HashSet 先通过 hashCode 定位桶，再用 equals 比较。两个 equals 为 true 的对象如果没有相同 hashCode，会落在不同桶中，HashMap.get() 找不到。规则：equals 相等的对象 hashCode 必须相等，反过来不要求。

15.HashMap、TreeMap、LinkedHashMap 有什么区别？

    **答案：** HashMap 无序，O(1) 增删查。TreeMap 按 key 自然顺序或 Comparator 排序（红黑树）。LinkedHashMap 维护插入顺序或访问顺序（双向链表）。日常查询最多用 HashMap，需要排序用 TreeMap，需要保持插入顺序用 LinkedHashMap。

16.HashMap 和 TreeMap 有什么区别？怎么选择？

    **答案：** HashMap 基于哈希表，O(1) 增删查，无序。TreeMap 基于红黑树，O(log n)，按键自然顺序或 Comparator 排序。只看增删查性能用 HashMap，需要按 key 排序用 TreeMap。

17.Java 泛型的类型擦除是什么意思？项目中 ApiResult<T> 在运行时还能知道 T 的具体类型吗？

    **答案：** 泛型只在编译期有效，编译后类型参数被擦除为 Object 或上界（类型擦除）。ApiResult<WarehouseVO> 运行时 T 会被擦除，不存在 T 的具体类型信息。所以不能通过泛型参数做运行时类型判断（如 instanceof T 会编译报错）。

18.Optional 是做什么的？用它替代直接返回 null 有什么好处？

    **答案：** Optional 包装可能为 null 的值，强制调用方处理"值不存在"的情况，减少显式的 if null 判空。通常用 Optional.ofNullable(user).map(User::getAddress).orElse("默认值") 链式处理。

19.项目中枚举（WarehouseStatus、WarehouseType）相比用 public static final int 常量有什么优势？从枚举的本质角度说。

    **答案：** 枚举本质上是不可变的 class（final class），每个枚举值是单例对象，可以带字段和方法。类型安全——方法参数声明 WarehouseStatus 类型，传 int 编译期报错。而 int 常量只是数字，可以传任意值，无类型约束。

20.protected 修饰符表示什么访问级别？

    **答案：** protected 修饰的成员在同包下可访问，在不同包下只有子类可以访问。

21.static 关键字有哪些用法？项目中 IdGenerator.register() 调用的方式是什么？

    **答案：** static 修饰：①变量——所有实例共享一份（类变量）②方法——通过类名直接调用，不需要实例，只用 ClassName.method() 即可 ③代码块——类加载时执行一次 ④内部类——不持有外部类引用。常量用 public static final 声明。IdGenerator 全部是静态方法，全局唯一入口，调用方无需创建实例。

22.final 和 static final 分别有什么用途？项目中雪花算法的字段用 final 修饰是为了什么？

    **答案：** final 修饰：①变量——值不可变（基本类型值不变，引用类型不能指向新对象）②方法——不能被子类重写 ③类——不能被继承。static final 组合表示类级常量（如 public static final int MAX_COUNT = 100），编译期常量会被内联。雪花算法中的 final 字段确保对象构造后不会改变，不可变对象天然线程安全。

23.@Override 注解有什么用？不写它编译器会报错吗？

    **答案：** @Override 检查方法是否真的重写了父类或接口方法，写错方法名或签名时编译报错（提前发现问题）。不写也不会报错，只是失去了编译期检查。

