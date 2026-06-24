package com.huice.study.support.interfaces.argumentResolver;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.huice.study.support.interfaces.annotation.JsonArg;
import com.jayway.jsonpath.Configuration;
import com.jayway.jsonpath.DocumentContext;
import com.jayway.jsonpath.JsonPath;
import com.jayway.jsonpath.PathNotFoundException;
import com.jayway.jsonpath.TypeRef;
import com.jayway.jsonpath.spi.mapper.JacksonMappingProvider;
import org.apache.commons.io.IOUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.math.NumberUtils;
import org.springframework.core.MethodParameter;
import org.springframework.lang.NonNull;
import org.springframework.web.bind.annotation.ValueConstants;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

import javax.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

/**
 * @JsonArg 注解的参数解析器，从 JSON 请求体中按 JsonPath 提取值。
 */
// JsonArgumentResolver 实现了 HandlerMethodArgumentResolver 接口
// 这是 Spring MVC 提供的"参数解析器"扩展点
// 当 Controller 方法参数上有 @JsonArg 注解时，Spring 会调用这个类来获取参数值
// 工作流程：HTTP 请求到达 → Spring 遍历所有 HandlerMethodArgumentResolver →
// 找到 supportsParameter 返回 true 的解析器 → 调用 resolveArgument 方法
// 参考：https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-arguments.html
public class JsonArgumentResolver implements HandlerMethodArgumentResolver {

    private static final String JSON_BODY_ATTRIBUTE = "JSON_REQUEST_DOC";

    private final Configuration jacksonConfig;

    public JsonArgumentResolver(ObjectMapper objectMapper) {
        this.jacksonConfig = Configuration.builder()
                .mappingProvider(new JacksonMappingProvider(objectMapper))
                .build();
    }

    public static class GenericTypeRef<T> extends TypeRef<T> {
        private final Type type;

        public GenericTypeRef(Type type) {
            this.type = type;
        }

        @Override
        public Type getType() {
            return type;
        }
    }

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.hasParameterAnnotation(JsonArg.class);
    }

    @Override
    public Object resolveArgument(
            MethodParameter parameter, ModelAndViewContainer mavContainer, @NonNull NativeWebRequest webRequest,
            WebDataBinderFactory binderFactory)
            throws Exception {
        DocumentContext documentContext = getRequestBody(webRequest);

        JsonArg jsonArg = parameter.getParameterAnnotation(JsonArg.class);
        String jsonPath = jsonArg.value();
        if (StringUtils.isEmpty(jsonPath)) {
            jsonPath = parameter.getParameterName();
        }

        Class<?> parameterType = parameter.getParameterType();
        try {
            Type genericType = parameter.getGenericParameterType();
            // JsonPath 库——类似 XPath 但用于 JSON
            // 用法：documentContext.read("$.user.name") 提取 JSON 中 user.name 的值
            // JsonPath 表达式示例：
            //   "$.id"               → 根对象的 id 字段
            //   "$.items[0].name"    → items 数组第一个元素的 name
            //   "$..price"           → 递归查找所有 price 字段
            // 参考：https://github.com/json-path/JsonPath
            return documentContext.read(jsonPath, new GenericTypeRef<>(genericType));
        } catch (PathNotFoundException e) {
            if (StringUtils.equals(jsonArg.defaultValue(), ValueConstants.DEFAULT_NONE)) {
                if (parameterType.isPrimitive()) {
                    return defaultValue(parameterType);
                }
                return null;
            }
            return jsonArg.defaultValue();
        }
    }

    // getRequestBody —— 获取并缓存请求体
    // 为什么要缓存？HttpServletRequest.getInputStream() 只能读取一次！
    // 第一次读取后流就关闭了，后续再读会得到空内容。
    // 解决方案：第一次读取后把结果存到 request.setAttribute() 中，
    // 后续直接从 Attribute 获取，不再重复读取流。
    // 这个"缓存"只在这个 HTTP 请求的生命周期内有效（因为存在 request 对象中）。
    private DocumentContext getRequestBody(NativeWebRequest webRequest) throws IOException {
        HttpServletRequest servletRequest = Objects.requireNonNull(
                webRequest.getNativeRequest(HttpServletRequest.class));
        DocumentContext documentContext = (DocumentContext) servletRequest.getAttribute(JSON_BODY_ATTRIBUTE);
        if (documentContext == null) {
            String body = IOUtils.toString(servletRequest.getInputStream(), StandardCharsets.UTF_8);
            if (StringUtils.isEmpty(body)) {
                body = "{}";
            }
            documentContext = JsonPath.using(jacksonConfig).parse(body);
            servletRequest.setAttribute(JSON_BODY_ATTRIBUTE, documentContext);
        }
        return documentContext;
    }

    private <T> Object defaultValue(Class<T> type) {
        if (type == Boolean.TYPE) {
            return Boolean.FALSE;
        }
        if (type == Character.TYPE) {
            return '\u0000';
        }
        if (type == Byte.TYPE) {
            return NumberUtils.BYTE_ZERO;
        }
        if (type == Short.TYPE) {
            return NumberUtils.SHORT_ZERO;
        }
        if (type == Integer.TYPE) {
            return NumberUtils.INTEGER_ZERO;
        }
        if (type == Long.TYPE) {
            return NumberUtils.LONG_ZERO;
        }
        if (type == Float.TYPE) {
            return NumberUtils.FLOAT_ZERO;
        }
        if (type == Double.TYPE) {
            return NumberUtils.DOUBLE_ZERO;
        }
        return null;
    }
}
