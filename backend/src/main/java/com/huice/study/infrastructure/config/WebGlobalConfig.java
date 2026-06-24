package com.huice.study.infrastructure.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.huice.study.support.interfaces.argumentResolver.JsonArgumentResolver;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import javax.annotation.Resource;
import java.util.List;

/**
 * Web 全局配置，注册自定义参数解析器以支持 @JsonArg 注解。
 */
@Configuration
// implements WebMvcConfigurer：实现此接口可以自定义 Spring MVC 的行为，
// 而不需要继承 WebMvcConfigurerAdapter（已废弃）或使用 XML 配置。
// 可自定义：拦截器（Interceptor）、参数解析器（ArgumentResolver）、
// 跨域（CORS）、静态资源映射、消息转换器（MessageConverter）等。
// 参考：https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-config.html
public class WebGlobalConfig implements WebMvcConfigurer {
    @Resource
    // @Resource（javax.annotation）：Java 标准注解，按字段名称（objectMapper）注入 Bean。
    // 与 @Autowired（Spring 注解）区别：@Resource 按名称，@Autowired 按类型。
    // ObjectMapper：Jackson 的核心类，提供 readValue()（JSON→Java 对象）和 writeValueAsString（Java→JSON）。
    // 参考：https://www.baeldung.com/jackson-object-mapper-tutorial
    ObjectMapper objectMapper;

    @Override
    // addArgumentResolvers：Spring MVC 扩展点，注册自定义参数解析器。
    // HandlerMethodArgumentResolver 接口：判断是否支持某个参数（supportsParameter()），
    // 以及从请求中解析出参数值（resolveArgument()）。
    // 参考：https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-config/custom-argument-resolvers.html
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> argumentResolvers) {
        // JsonArgumentResolver 处理 @JsonArg 注解，从请求体 JSON 中提取指定字段
        // 例如 @JsonArg("name") String name 会从 {"name": "张三"} 中提取 "张三"
        argumentResolvers.add(new JsonArgumentResolver(objectMapper));
    }
}
