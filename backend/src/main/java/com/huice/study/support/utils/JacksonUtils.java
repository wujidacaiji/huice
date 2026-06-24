package com.huice.study.support.utils;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import com.fasterxml.jackson.databind.type.CollectionType;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import lombok.Getter;
import lombok.SneakyThrows;
import lombok.experimental.UtilityClass;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;

import java.io.IOException;
import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.ResolverStyle;
import java.time.temporal.ChronoField;
import java.util.List;
import java.util.Map;

/**
 * Jackson JSON 工具类，提供便捷的序列化/反序列化方法。
 */
@UtilityClass // 工具类：自动将方法设为 static，构造方法设为 private
public class JacksonUtils {

    // ======== 全局唯一的 ObjectMapper 实例 ========
    // ObjectMapper 是 Jackson 的核心类，负责 JSON ↔ Java 对象的转换
    // Jackson 的 ObjectMapper 是线程安全的，可以定义为全局单例复用
    // 参考：https://www.baeldung.com/jackson-object-mapper-tutorial
    @Getter // 自动生成 getter 方法
    static ObjectMapper objectMapper;

    // ======== 静态初始化块 ========
    // static {} 在类加载时（首次引用该类时）执行一次
    // 用于初始化全局共享的资源（如 ObjectMapper）
    static {
        Jackson2ObjectMapperBuilder builder = new Jackson2ObjectMapperBuilder();
        setupBuilder(builder);
        objectMapper = builder.build();
    }

    // ======== 自定义 BigDecimal 序列化器 ========
    // 自定义序列化将 BigDecimal 输出为字符串，而非默认的数字
    // 原因：前端 JavaScript 的 Number 类型无法精确表示大数字（超过 2^53）
    // String 序列化可以保留完整精度
    // 同 Long 序列化为字符串（ToStringSerializer）是同样的道理
    static class BigDecimalSerializer extends JsonSerializer<BigDecimal> {
        @Override
        public void serialize(BigDecimal value, JsonGenerator gen, SerializerProvider provider) throws IOException {
            if (value != null) {
                // stripTrailingZeros() 去掉末尾的零：500.00 → 5E+2
                // toPlainString() 不使用科学计数法：5E+2 → 500
                gen.writeString(value.stripTrailingZeros().toPlainString());
            } else {
                gen.writeNull();
            }
        }
    }

    public static void setupBuilder(Jackson2ObjectMapperBuilder builder) {
        DateTimeFormatter dateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

        // ======== DateTimeFormatterBuilder 灵活构建日期解析格式 ========
        // 先匹配 "yyyy-MM-dd"，如果缺少时间部分就用 parseDefaulting 补默认值
        // 这样前端只传日期（如 "2026-05-24"）也能正确解析
        DateTimeFormatter dateToTimeFormatter = new DateTimeFormatterBuilder()
                .appendPattern("yyyy-MM-dd")
                .parseDefaulting(ChronoField.HOUR_OF_DAY, 0)
                .parseDefaulting(ChronoField.MINUTE_OF_HOUR, 0)
                .parseDefaulting(ChronoField.SECOND_OF_MINUTE, 0)
                .parseDefaulting(ChronoField.MILLI_OF_SECOND, 0)
                .toFormatter();

        // ======== appendOptional：支持多种时间格式 ========
        // 按顺序尝试匹配以下格式，只要有一种成功就解析
        // 1. "yyyy-MM-dd HH:mm:ss"
        // 2. ISO 标准格式（如 "2026-05-24T10:30:00"）
        // 3. 仅日期格式（如 "2026-05-24"，时间部分自动补零）
        builder.deserializers(new LocalDateTimeDeserializer(new DateTimeFormatterBuilder()
                .appendOptional(dateTimeFormatter)
                .appendOptional(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
                .appendOptional(dateToTimeFormatter)
                .toFormatter()));

        // ======== 容错解析：支持微秒（6位小数）到纳秒（9位小数） ========
        // uuuu（与 yyyy 的区别：uuuu 支持负年份，兼容性更好）
        // appendFraction(MICRO_OF_SECOND, 1, 9, true) 表示
        // 小数部分至少1位最多9位（即支持微秒到纳秒）
        // ResolverStyle.LENIENT：宽松模式，允许超出范围的值
        DateTimeFormatter safeDateTimeParser = new DateTimeFormatterBuilder()
                .appendPattern("uuuu-MM-dd HH:mm:ss")
                .optionalStart()
                .appendFraction(ChronoField.MICRO_OF_SECOND, 1, 9, true)
                .optionalEnd()
                .toFormatter().withResolverStyle(ResolverStyle.LENIENT);

        builder.deserializers(new LocalDateTimeDeserializer(safeDateTimeParser));

        // ======== 配置序列化器 ========
        // Long/Long.TYPE → 字符串（避免 JS 精度丢失）
        // BigDecimal → 自定义字符串序列化（同上）
        // LocalDateTime → "yyyy-MM-dd HH:mm:ss" 格式
        builder.serializerByType(Long.class, ToStringSerializer.instance)
                .serializerByType(Long.TYPE, ToStringSerializer.instance)
                .serializerByType(BigDecimal.class, new BigDecimalSerializer())
                .serializerByType(LocalDateTime.class, new LocalDateTimeSerializer(DateTimes.FORMAT_DATETIME));

        // JSON 中如果有 Java 对象没有的字段时是否抛异常
        // 设为 false 则忽略未知字段，兼容性更好
        builder.failOnUnknownProperties(false);
    }

    // ======== @SneakyThrows：Lombok 的"偷抛异常"小技巧 ========
    // Jackson 的 writeValueAsString() 声明抛出 IOException（受检异常）
    // 正常情况下必须写 try-catch 或在方法签名上加 throws IOException
    // @SneakyThrows 让 Lombok 在编译时把受检异常当作非受检异常抛出
    // 原理：javac 编译时插入一个"抛出任何异常"的字节码技巧
    @SneakyThrows // 隐式抛出受检异常，无需 try-catch 或 throws 声明
    public static String toString(Object value) {
        return objectMapper.writeValueAsString(value);
    }

    @SneakyThrows // 隐式抛出受检异常，无需 try-catch 或 throws 声明
    public static <T> T parse(String json, Type type) {
        if (StringUtils.isEmpty(json)) {
            return null;
        }
        // Type vs Class<T>：Type 可以表示泛型类型（如 List<String>）
        JavaType javaType = objectMapper.getTypeFactory().constructType(type);
        return objectMapper.readValue(json, javaType);
    }

    @SneakyThrows // 隐式抛出受检异常，无需 try-catch 或 throws 声明
    public static <T> T parse(String json, Class<T> clazz) {
        if (StringUtils.isEmpty(json)) {
            return null;
        }
        return objectMapper.readValue(json, clazz);
    }

    @SneakyThrows // 隐式抛出受检异常，无需 try-catch 或 throws 声明
    public static <T> List<T> parseArray(String json, Class<T> clazz) {
        if (StringUtils.isEmpty(json)) {
            return null;
        }
        // constructCollectionType 构建 List<T> 类型的 JavaType
        CollectionType type = objectMapper.getTypeFactory().constructCollectionType(List.class, clazz);
        return objectMapper.readValue(json, type);
    }

    @SneakyThrows // 隐式抛出受检异常，无需 try-catch 或 throws 声明
    public static <T> T parse(byte[] json, Class<T> clazz) {
        return objectMapper.readValue(json, clazz);
    }

    @SneakyThrows // 隐式抛出受检异常，无需 try-catch 或 throws 声明
    public static <T> T parse(byte[] json, JavaType type) {
        return objectMapper.readValue(json, type);
    }

    @SneakyThrows // 隐式抛出受检异常，无需 try-catch 或 throws 声明
    public static <T> JsonSerializer<Object> findValueSerializer(Class<T> clazz) {
        SerializerProvider serProv = objectMapper.getSerializerProviderInstance();
        return serProv.findValueSerializer(clazz);
    }

    @SneakyThrows // 隐式抛出受检异常，无需 try-catch 或 throws 声明
    public static <T> T convert(Map<String, Object> map, Class<T> clazz) {
        if (map == null) {
            return null;
        }
        // convertValue：将 Map 转换为指定类型（不经过 JSON 字符串序列化）
        return objectMapper.convertValue(map, clazz);
    }
}