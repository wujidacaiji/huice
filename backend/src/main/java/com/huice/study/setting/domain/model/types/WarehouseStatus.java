package com.huice.study.setting.domain.model.types;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 仓库状态枚举，定义使用中和停用两种状态。
 *
 * 枚举（Enum）：Java 5 引入的一种特殊的"类"，用于定义一组固定的常量。
 * 对比用 static final int（如 public static final int ACTIVE = 0）：
 *   ① 类型安全——方法参数声明 WarehouseStatus，不能传个 123 进来
 *   ② 自带行为——枚举可以有字段、方法
 *   ③ 更可读——打印出来是 ACTIVE 而不是 0
 *
 * 学习 Java 枚举：https://docs.oracle.com/javase/tutorial/java/javaOO/enum.html
 */
@Schema(type = "integer", enumAsRef = true) // 明确告诉 OpenAPI 这是一个整型枚举
public enum WarehouseStatus {
    // ★ 枚举常量 —— 每个常量都是 WarehouseStatus 的实例（单例）。
    //   括号里是构造方法参数：(code=0, desc="使用中")
    //   在 Java 中，这些常量在类加载时创建，全局唯一。
    //   用 == 比较即可，不需要 equals()。
    ACTIVE(0, "使用中"),
    INACTIVE(1, "停用");

    // ★ final 字段 —— 构造方法赋值后不可修改，保证 enum 不可变（immutable）。
    //   为什么不可变好？多线程安全，不需要加锁。
    //   参考：https://docs.oracle.com/javase/tutorial/essential/concurrency/immutable.html
    private final int code;
    private final String desc;

    // ★ 枚举构造方法 —— 隐式 private（不能外部调用）。
    //   只在枚举常量声明时调用："ACTIVE(0, "使用中")" 就是在调这个构造方法。
    WarehouseStatus(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    // ★ 工厂方法 —— 根据 code（数据库存的 int）找到对应的枚举常量。
    //   static 方法：属于类本身，不需要实例即可调用。
    //   参数 Integer（包装类型）可接受 null，返回 null 表示"未找到匹配状态"。
    @JsonCreator
    public static WarehouseStatus fromCode(Integer code) {
        if (code == null) return null;               // ★ 防御性编程：null 提前返回
        for (WarehouseStatus status : values()) {    // ★ 增强 for 循环（for-each）
            if (status.code == code) return status;  //   values() 返回所有常量
        }
        return null;                                 // 没有匹配的 code，返回 null
    }

    @JsonValue
    public int getCode() {
        return code;
    }

    public String getDesc() {
        return desc;
    }
}
