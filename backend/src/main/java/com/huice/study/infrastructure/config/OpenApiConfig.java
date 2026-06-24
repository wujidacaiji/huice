package com.huice.study.infrastructure.config;

import com.huice.study.support.interfaces.annotation.JsonArg;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ArraySchema;
import io.swagger.v3.oas.models.media.BooleanSchema;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.NumberSchema;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.parameters.RequestBody;
import io.swagger.v3.oas.models.servers.Server;
import org.apache.commons.lang3.StringUtils;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.MethodParameter;

import java.util.List;

/**
 * OpenAPI（Swagger）配置，生成 API 文档并支持 @JsonArg 注解描述。
 */
@Configuration
public class OpenApiConfig {

    @Bean
    // OpenAPI = Swagger 3.0 规范的核心入口类
    // Swagger 自动扫描 @RestController，生成 OpenAPI 格式的 JSON，Swagger UI 渲染为网页文档
    // 通过 @Bean 注入的 OpenAPI 实例会自动被 springdoc 库读取
    // 参考：https://swagger.io/docs/specification/about/
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Study Backend API")
                        .description("学习项目后端接口文档")
                        .version("1.0.0"))
                // servers：指定 API 的基础路径。所有接口路径会拼接此前缀
                // List.of()：Java 9 引入的不可变集合工厂方法，返回的 List 不能增删元素
                // 参考：https://docs.oracle.com/javase/9/docs/api/java/util/List.html#of-E...-
                .servers(List.of(new Server().url("/api")));
    }

    @Bean
    // OperationCustomizer：函数式接口，用于在 Swagger 生成 API 文档后，对每个接口做自定义修改
    // 这里解决 @JsonArg 自定义注解在 Swagger 文档中的描述问题
    // Spring 的 OperationCustomizer 会在每个接口生成文档后回调
    public OperationCustomizer jsonArgOperationCustomizer() {
        return (operation, handlerMethod) -> {

            boolean hasJsonArg = false;
            // ObjectSchema：OpenAPI 中的"对象"类型，对应 JSON 中的 {}
            // Schema 是 OpenAPI 规范的核心：描述接口参数/返回值的 JSON 结构
            // 参考：https://swagger.io/docs/specification/data-models/data-types/
            ObjectSchema objectSchema = new ObjectSchema();

            // MethodParameter：Spring MVC 的方法参数封装，包含参数类型、注解等信息
            MethodParameter[] parameters = handlerMethod.getMethodParameters();
            for (MethodParameter param : parameters) {
                // getParameterAnnotation：Java 反射机制，获取参数上的注解
                // 参考：https://docs.oracle.com/javase/tutorial/reflect/annotations/
                JsonArg jsonArg = param.getParameterAnnotation(JsonArg.class);
                if (jsonArg != null) {
                    // value() 是 @JsonArg 注解的属性，指定 JSON 中的字段名
                    // StringUtils.isEmpty：commons-lang3 的工具类，检查 null 或空串
                    // 参考：https://commons.apache.org/proper/commons-lang/apidocs/org/apache/commons/lang3/StringUtils.html
                    String paramName = jsonArg.value();
                    if (StringUtils.isEmpty(paramName)) {
                        // 如果注解没指定 value，就用 Java 方法参数名（编译时需要 -parameters 参数）
                        // getExecutable()：获取 java.lang.reflect.Executable（Method 或 Constructor）
                        paramName = param.getExecutable().getParameters()[0].getName();
                    }

                    // getParameterType()：返回参数的 Class 对象（如 String.class, Integer.class）
                    // Class<?> 中的 ? 是通配符，表示"未知类型"，是 Java 泛型的用法
                    // 参考：https://docs.oracle.com/javase/tutorial/java/generics/wildcards.html
                    Class<?> paramType = param.getParameterType();
                    objectSchema.addProperty(paramName, resolveSchema(paramType));
                    hasJsonArg = true;
                }
            }

            if (hasJsonArg) {
                // 如果接口有 @JsonArg 参数，需要修改 Swagger 生成的 RequestBody 定义
                // operation.getRequestBody() 返回 Swagger 中该 API 的请求体描述
                RequestBody requestBody = operation.getRequestBody();
                if (requestBody == null) {
                    requestBody = new RequestBody();
                }

                // Content 表示请求体可以有多种格式（Content-Type），这里是 application/json
                Content content = requestBody.getContent();
                if (content == null) {
                    content = new Content();
                }

                // MediaType：对应某种格式的具体描述，如 application/json 的 Schema
                // HTTP Content-Type 协商：客户端通过 Accept 头部告诉服务器需要的格式
                // 参考：https://developer.mozilla.org/zh-CN/docs/Web/HTTP/Headers/Content-Type
                MediaType mediaType = content.get("application/json");
                if (mediaType == null) {
                    mediaType = new MediaType();
                }

                mediaType.setSchema(objectSchema);
                content.addMediaType("application/json", mediaType);
                requestBody.setContent(content);
                requestBody.setRequired(true);

                operation.setRequestBody(requestBody);

                // 设置 parameters=null 表示不再显示 Query 参数，避免 Swagger UI 中重复显示
                operation.setParameters(null);
            }

            return operation;
        };
    }

    // 根据 Java 类型映射到 OpenAPI Schema 类型
    // Swagger 文档用这些 Schema 描述接口参数的数据结构和格式
    // 例如：Integer → { type: integer, format: int32 }
    private Schema<?> resolveSchema(Class<?> type) {
        // isAssignableFrom：判断一个类是否是另一个类的父类/接口
        // 这里 CharSequence.class.isAssignableFrom(type) 等价于 type == String 或 StringBuilder 等
        // 参考：https://docs.oracle.com/javase/8/docs/api/java/lang/Class.html#isAssignableFrom-java.lang.Class-
        if (type == String.class || CharSequence.class.isAssignableFrom(type)) {
            return new StringSchema();
        }
        if (type == Boolean.class || type == boolean.class) {
            return new BooleanSchema();
        }
        // int VS Integer：Java 的原始类型（primitive）和包装类型（wrapper）
        // 原始类型：int, long, boolean, double, float, 直接存值，不能为 null
        // 包装类型：Integer, Long, Boolean, Double, Float, 是对象，可以为 null
        // Java 会自动装箱（int→Integer）和拆箱（Integer→int）
        // 参考：https://docs.oracle.com/javase/tutorial/java/data/autoboxing.html
        if (type == Integer.class || type == int.class) {
            return new IntegerSchema().format("int32");
        }
        if (type == Long.class || type == long.class) {
            return new IntegerSchema().format("int64");
        }
        if (type == Double.class || type == double.class || type == Float.class || type == float.class
                || type == Number.class) {
            return new NumberSchema();
        }
        if (type.isArray() || java.util.Collection.class.isAssignableFrom(type)) {
            return new ArraySchema();
        }
        // 默认兜底，都按字符串处理
        return new StringSchema();
    }
}
