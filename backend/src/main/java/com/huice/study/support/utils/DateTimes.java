package com.huice.study.support.utils;

import lombok.experimental.UtilityClass;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * 日期时间工具类，常用日期格式和校验方法。
 */
@SuppressWarnings("unused")
@UtilityClass // 工具类：自动将方法设为 static，构造方法设为 private
public class DateTimes {
    // ======== DateTimeFormatter（线程安全）vs SimpleDateFormat（线程不安全） ========
    // DateTimeFormatter 是不可变（immutable）且线程安全的
    // 可以安全地定义为 static final 常量被多个线程共享使用
    // "yyyy-MM-dd HH:mm:ss" 模式说明：
    //   yyyy = 四位年份（如 2026）
    //   MM   = 两位月份（01-12）
    //   dd   = 两位日期（01-31）
    //   HH   = 24小时制小时（00-23）
    //   mm   = 分钟（00-59）
    //   ss   = 秒（00-59）
    // 学习链接：https://www.baeldung.com/java-datetimeformatter
    public static final DateTimeFormatter FORMAT_DATETIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    public static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ISO_LOCAL_DATE;
    public static final DateTimeFormatter FORMAT_TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    // ======== "空时间"标记值 ========
    // 因为数据库字段通常定义为 NOT NULL，LocalDateTime 不能用 null 表示"无"
    // 所以用 year=0 这种特殊值标记"这个时间字段没有有意义的值"
    // 可以避免业务代码中到处写 != null 的判断
    public static final LocalDateTime NULL_DATETIME = LocalDateTime.of(0, 1, 1, 0, 0, 0);
    public static final LocalDate NULL_LOCALDATE = LocalDate.of(0, 1, 1);
    public static final LocalTime NULL_LOCALTIME = LocalTime.of(0, 1, 0);

    public boolean isInvalid(LocalDateTime localDateTime) {
        return localDateTime.getYear() == 0;
    }

    public boolean isInvalid(LocalDate localDate) {
        return localDate.getYear() == 0;
    }

    public boolean isInvalid(LocalTime localTime) {
        return localTime == NULL_LOCALTIME;
    }
}
