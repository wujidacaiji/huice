package com.huice.study.infrastructure.config;

import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.TimeZone;

/**
 * Jackson JSON 序列化/反序列化全局配置。
 */
@Configuration
public class JacksonConfiguration {

    // yyyy-MM-dd HH:mm:ss：日期格式模板，y=年 M=月 d=日 HH=24小时制 mm=分 ss=秒
    // 参考 SimpleDateFormat 格式说明：https://docs.oracle.com/javase/8/docs/api/java/text/SimpleDateFormat.html
    private static final String DATETIME_FORMAT = "yyyy-MM-dd HH:mm:ss";
    // DateTimeFormatter：Java 8 新增的线程安全日期格式化工具，替代 SimpleDateFormat
    // SimpleDateFormat 的 format() 方法内部修改 Calendar 状态，多线程共用会数据错乱
    // 参考：https://docs.oracle.com/javase/8/docs/api/java/time/format/DateTimeFormatter.html
    private static final DateTimeFormatter DATETIME_FORMATTER = DateTimeFormatter.ofPattern(DATETIME_FORMAT);

    @Bean
    // Jackson2ObjectMapperBuilderCustomizer：函数式接口（FunctionalInterface），
    // 只有一个抽象方法 customize()，所以可以用 Lambda 表达式 return builder -> { ... }
    // 参考：https://docs.spring.io/spring-boot/docs/current/api/org/springframework/boot/autoconfigure/jackson/Jackson2ObjectMapperBuilderCustomizer.html
    public Jackson2ObjectMapperBuilderCustomizer jackson2ObjectMapperBuilderCustomizer() {
        return builder -> {
            // Long → String：JavaScript 的 Number 是 IEEE 754 双精度浮点（64位），
            // 整数部分只能精确表示 53 位（约 9e15）。而 Java Long 是 64 位整数（最大 9.22e18），
            // 超过 53 位被 JSON 序列化后再给前端解析会精度丢失（如 1234567890123456789 → 1234567890123456800）。
            // ToStringSerializer.instance 是单例模式（Jackson 内部用静态字段持有实例）。
            // 参考 JS Number 精度：https://stackoverflow.com/questions/17320715/
            builder.serializerByType(Long.class, ToStringSerializer.instance);
            builder.serializerByType(Long.TYPE, ToStringSerializer.instance);

            // BigDecimal → String：BigDecimal 用于精确小数计算（金额、利率等），
            // 默认 Jackson 序列化会转成科学计数法（如 1.23E+3），且可能丢失精度。
            // ToStringSerializer 保证 JSON 中也是字符串，前端解析更安全。
            // 参考：https://docs.oracle.com/javase/8/docs/api/java/math/BigDecimal.html
            builder.serializerByType(BigDecimal.class, ToStringSerializer.instance);

            // LocalDateTime：Java 8 时间 API 中的"无时区日期时间"（如 2024-01-01 12:00:00）。
            // 与 LocalDate（仅日期）、LocalTime（仅时间）、ZonedDateTime（带时区）不同。
            // 默认序列化结果为 [2024,1,1,0,0,0] 数组，不直观，这里格式化为字符串。
            // Java 8 之前用 Date/Calendar，线程不安全且 API 设计混乱，官方推荐改用 java.time 包。
            // 参考：https://docs.oracle.com/javase/tutorial/datetime/iso/datetime.html
            builder.serializerByType(LocalDateTime.class, new LocalDateTimeSerializer(DATETIME_FORMATTER));
            builder.deserializerByType(LocalDateTime.class, new LocalDateTimeDeserializer(DATETIME_FORMATTER));

            // java.util.Date：旧版日期类型（Java 1.0 引入），为了兼容遗留代码也设置格式。
            // SimpleDateFormat 不是线程安全的，不能放在 static 字段中共享使用。
            // 但在 builder.dateFormat() 中，Jackson 内部会每次创建新的实例，所以没问题。
            builder.dateFormat(new SimpleDateFormat(DATETIME_FORMAT));
            // GMT+8 = 东八区（北京时间、新加坡时间、台北时间）
            // 参考：https://docs.oracle.com/javase/8/docs/api/java/util/TimeZone.html
            builder.timeZone(TimeZone.getTimeZone("GMT+8"));

            // failOnUnknownProperties(false)：前端多传了接口未定义的字段时，不报错。
            // 这样添加新字段不会导致旧客户端请求失败，利于 API 版本演进。
            // WRITE_DATES_AS_TIMESTAMPS：禁用日期按时间戳数组格式输出，
            // 启用后 LocalDateTime 会输出为 [2024,1,1,0,0,0]。
            builder.failOnUnknownProperties(false);
            builder.featuresToDisable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        };
    }
}
