package com.huice.study.infrastructure.lock;

/**
 * 分布式锁 Key 常量类，集中管理锁名称。
 */
// 常量类（Constant Class）：
// 集中管理所有分布式锁 Key，避免 Magic String（魔法值）散落在代码各处。
// Magic String 是硬编码在代码中的字符串字面量，难以维护和查找。
// 参考：https://refactoring.guru/zh/replace-magic-number-with-symbolic-constant
//
// 知识点（Java 编码规范）：
//   - public static final：常量修饰符，全类可访问、静态持有、不可修改（引用不可变）
//   - 命名规范：常量名全大写 + 下划线（如 MAX_VALUE, SYSTEM_NAME）
public class WarehouseLockKeys {

    public static final String WAREHOUSE = "WAREHOUSE";

    // private 构造方法：防止外部通过 new WarehouseLockKeys() 创建实例
    // 这样工具类/常量类就只能通过类名.常量名访问，不能实例化
    // 这是一种常见的设计模式：Utility Class / Constants Holder
    private WarehouseLockKeys() {
    }
}