package com.huice.study.support.core;

import lombok.experimental.UtilityClass;

import java.util.function.Supplier;

/**
 * ID 生成器门面，统一获取 ID 的入口，底层使用雪花算法。
 */
// @UtilityClass —— Lombok 提供的工具类注解
// 作用：自动把所有方法变成 static，自动生成 private 构造方法，防止别人 new IdGenerator()
// 因为工具类（只有静态方法、不需要实例）应该禁止实例化，@UtilityClass 帮你强制做到
// 参考：https://projectlombok.org/features/experimental/UtilityClass
@UtilityClass // 工具类：自动将方法设为 static，构造方法设为 private
// IdGenerator —— ID 生成器门面（Facade Pattern，即"门面模式"）
// 门面模式的核心思想：把复杂的底层实现（如雪花算法、号段模式）藏起来，
// 只暴露一个简单的 nextId() 方法给外部调用。
// 上层代码完全不需要知道 ID 是怎么生成的，这就是"封装"。
// 参考：https://refactoring.guru/design-patterns/facade
public class IdGenerator {
    // Supplier<Long> —— Java 8 的函数式接口
    // Supplier 意思是"供应商"，不接受参数，只返回一个值（这里是 Long 类型的 ID）
    // 函数式接口 = 只有一个抽象方法的接口，可以用 Lambda 表达式实现
    // 这里用 Supplier<Long> 持有 ID 生成策略，nextId() 调用 supplier.get() 获取 ID
    // 实现了"策略模式"：通过 register() 注入不同的实现（雪花算法 / 数据库号段 / UUID 等）
    // 参考：https://docs.oracle.com/javase/8/docs/api/java/util/function/Supplier.html
    private Supplier<Long> idSupplier;

    public void register(Supplier<Long> supplier) {
        if (idSupplier == null) {
            idSupplier = supplier;
        } else {
            throw new IllegalStateException("IdGenerator already registered");
        }
    }

    public long nextId() {
        if (idSupplier == null) {
            throw new IllegalStateException("IdGenerator not registered");
        }
        return idSupplier.get();
    }
}
