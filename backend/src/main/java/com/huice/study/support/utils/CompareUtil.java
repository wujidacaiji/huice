package com.huice.study.support.utils;

/**
 * 比较工具类，安全地比较两个对象（处理 null）。
 */
@SuppressWarnings("unused")
public final class CompareUtil {

    // ======== 泛型方法 <T>：方法级别的泛型 ========
    // <T> 写在方法返回值前面，表示这是一个泛型方法
    // T 是一个"类型参数"，在调用时由编译器自动推断
    // 例如 equals("a", "b") → T = String
    // 例如 equals(1, 2) → T = Integer
    // 学习链接：https://docs.oracle.com/javase/tutorial/java/generics/methods.html
    //
    // null 安全处理：调 equals 之前先检查 null
    // 如果传入 null 直接调 obj.equals() 会抛 NullPointerException
    public static <T> boolean equals(T left, T right) {
        // left == right：引用比较（同一个对象或都为 null）
        if (left == right) {
            return true;
        }
        // 一个为 null 另一个不为 null → 不等
        if (left == null || right == null) {
            return false;
        }
        // 委托给对象自己的 equals 方法（String/Integer 等都有实现）
        return left.equals(right);
    }

    public static <T> boolean notEquals(T left, T right) {
        return !equals(left, right);
    }

    // ======== <T extends Comparable<T>> 泛型约束 ========
    // 表示 T 必须实现 Comparable<T> 接口（即 T 是可比较的）
    // Comparable 是 Java 排序的基础接口，包含 compareTo 方法
    // String、Integer、Long、LocalDateTime 等都实现了 Comparable
    // 如果没有这个约束，就不能调用 a.compareTo(b)
    // 学习链接：https://docs.oracle.com/javase/8/docs/api/java/lang/Comparable.html
    public static <T extends Comparable<T>> boolean lessThan(T a, T b) {
        // 同一引用（或都为 null）→ 不小于
        if (a == b) {
            return false;
        }
        // null 被认为是最小值 → null < 任何值
        if (a == null) {
            return true;
        }
        // b 为 null 而 a 不为 null → a 不小于 null
        if (b == null) {
            return false;
        }
        return a.compareTo(b) < 0;
    }

    public static <T extends Comparable<T>> boolean lessEqual(T a, T b) {
        if (a == b) {
            return true;
        }
        if (a == null) {
            return true;
        }
        if (b == null) {
            return false;
        }
        return a.compareTo(b) <= 0;
    }

    public static <T extends Comparable<T>> boolean greatThan(T a, T b) {
        if (a == b) {
            return false;
        }
        if (a == null) {
            return false;
        }
        if (b == null) {
            return true;
        }
        return a.compareTo(b) > 0;
    }

    public static <T extends Comparable<T>> boolean greatEqual(T a, T b) {
        if (a == b) {
            return true;
        }
        if (a == null) {
            return false;
        }
        if (b == null) {
            return true;
        }
        return a.compareTo(b) >= 0;
    }

    public static boolean isZero(Integer num) {
        return num == null || num == 0;
    }

    public static boolean isZero(Long num) {
        return num == null || num == 0L;
    }

    public static boolean isNotZero(Integer num) {
        return num != null && num != 0;
    }

    public static boolean isNotZero(Long num) {
        return num != null && num != 0L;
    }
}
