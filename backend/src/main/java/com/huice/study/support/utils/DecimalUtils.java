package com.huice.study.support.utils;

import lombok.experimental.UtilityClass;

import java.math.BigDecimal;

/**
 * 高精度计算工具类，处理 BigDecimal 的常见运算。
 */
@UtilityClass // 工具类：自动将方法设为 static，构造方法设为 private
public class DecimalUtils {
    // ======== BigDecimal 必须用字符串构造！ ========
    // 错误：new BigDecimal(0.1) → 0.1000000000000000055511151231257827021181583404541015625
    // 正确：new BigDecimal("0.1") → 0.1（精确的十进制表示）
    // 因为 double 0.1 本身就有二进制浮点数精度误差，传给 BigDecimal 时误差已经存在
    // 所以 BigDecimal 必须用字符串构造以确保精确
    // 学习链接：https://www.baeldung.com/java-bigdecimal-basics
    public BigDecimal fromString(String str, BigDecimal defaultValue) {
        try {
            return new BigDecimal(str);
        } catch (Throwable e) {
            return defaultValue;
        }
    }

    public BigDecimal fromString(String str) {
        return fromString(str, BigDecimal.ZERO);
    }

    public BigDecimal max(BigDecimal a, BigDecimal b) {
        if (a == null) a = BigDecimal.ZERO;
        if (b == null) b = BigDecimal.ZERO;

        if (a.compareTo(b) >= 0) {
            return a;
        }

        return b;
    }

    public BigDecimal min(BigDecimal a, BigDecimal b) {
        if (a == null) a = BigDecimal.ZERO;
        if (b == null) b = BigDecimal.ZERO;

        if (a.compareTo(b) > 0) {
            return b;
        }

        return a;
    }

    public boolean between(BigDecimal v, BigDecimal a, BigDecimal b) {
        if (a == null) a = BigDecimal.ZERO;
        if (b == null) b = BigDecimal.ZERO;

        return v.compareTo(a) >= 0 && v.compareTo(b) <= 0;
    }
}
