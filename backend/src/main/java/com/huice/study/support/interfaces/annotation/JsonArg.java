package com.huice.study.support.interfaces.annotation;

import org.springframework.web.bind.annotation.ValueConstants;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 自定义注解，从 JSON 请求体中提取指定字段的值。
 */
// @interface —— 声明一个"注解"（Annotation）
// 注解是 Java 5 引入的"元数据"机制，相当于给代码贴标签
// Spring 框架大量使用注解（@Service、@Autowired、@GetMapping 等）
// 参考：https://docs.oracle.com/javase/tutorial/java/annotations/

// @Target(ElementType.PARAMETER) —— 指定此注解可以用在"方法参数"上
// ElementType 枚举定义了注解的目标位置：
//   TYPE（类）、FIELD（字段）、METHOD（方法）、PARAMETER（参数）、CONSTRUCTOR（构造方法）等
// 如果尝试把 @JsonArg 写在类上，编译器会报错
// 参考：https://docs.oracle.com/javase/8/docs/api/java/lang/annotation/ElementType.html
@Target(ElementType.PARAMETER)
// @Retention(RetentionPolicy.RUNTIME) —— 注解保留到"运行时"
// RetentionPolicy 有三个级别：
//   SOURCE：只在源码中保留，编译后丢弃（如 @Override）
//   CLASS：编译时保留在 class 文件中，但 JVM 加载时丢弃
//   RUNTIME：JVM 加载 class 后仍然存在，可以通过反射读取（这是我们需要的）
// 因为我们需要在程序运行时通过"反射"获取 @JsonArg 的 value() 值，所以必须用 RUNTIME
// 参考：https://docs.oracle.com/javase/8/docs/api/java/lang/annotation/RetentionPolicy.html
@Retention(RetentionPolicy.RUNTIME)
public @interface JsonArg {
    String value() default "";

    String defaultValue() default ValueConstants.DEFAULT_NONE;
}
