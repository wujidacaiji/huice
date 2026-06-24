package com.huice.study.infrastructure.config;

import com.huice.study.support.core.tenant.TenantContextHolder;
import com.huice.study.support.core.tenant.TenantContextDetails;
import org.springframework.stereotype.Component;

import javax.servlet.*;
import javax.servlet.http.HttpServletRequest;
import java.io.IOException;

/**
 * 多租户过滤器，从请求头提取租户 ID 并注入上下文。
 */
@Component
// implements Filter：Java Servlet 规范中的过滤器接口
// Filter 生命周期：init() → doFilter()（每次请求）→ destroy()
// 过滤器链（Filter Chain）：多个 Filter 串联执行，顺序由 @Order 或 web.xml 配置决定
// 常见用法：日志打印（记录请求耗时）、鉴权（校验 Token）、读取请求头设置上下文
// 参考：https://docs.oracle.com/javaee/7/api/javax/servlet/Filter.html

// @Component：Spring 注解，将此类标记为 Spring Bean，自动被扫描并注册到 Servlet 容器
// 无需在 web.xml 中手动配置 Filter，Spring Boot 自动装配
public class TenantContextFilter implements Filter {
    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        // ServletRequest 是父接口，HttpServletRequest 是子接口，提供 HTTP 相关方法
        // 强转（cast）：(HttpServletRequest) request，前提是请求是 HTTP 请求
        // 参考：https://docs.oracle.com/javaee/7/api/javax/servlet/http/HttpServletRequest.html
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        // getHeader("X-Tenant-Id")：从 HTTP 请求头中读取自定义头
        // X- 前缀是自定义 HTTP Header 的惯例命名方式
        // 多租户（Multi-Tenancy）：同一个应用为多个客户提供服务，通过租户 ID 隔离数据
        String tenantId = httpRequest.getHeader("X-Tenant-Id");

        // Lombok @Builder 生成的 Builder 模式：用链式调用构造对象
        // TenantContextDetails.builder().tenantId(tenantId).build()
        // 参考 Lombok：https://projectlombok.org/features/Builder
        TenantContextDetails context = TenantContextDetails.builder()
                .tenantId(tenantId)
                .build();

        // doWithContext：将租户信息存入 ThreadLocal，执行完自动清理
        // ThreadLocal：每个线程持有自己独立的变量副本，线程之间互不干扰，
        // 实现"线程内全局变量"。适合传递请求级别的上下文（用户、租户、TraceId）。
        // ⚠ 注意：ThreadLocal 使用后必须 remove() 清理，否则 Web 容器线程池会内存泄漏。
        // 参考：https://docs.oracle.com/javase/8/docs/api/java/lang/ThreadLocal.html
        TenantContextHolder.doWithContext(context, () -> {
            try {
                // chain.doFilter()：继续执行过滤器链中的下一个 Filter，最后到达 Controller
                // 如果不调用 doFilter()，请求会被拦截在此，不会继续处理（可用来做权限校验）
                chain.doFilter(request, response);
            } catch (IOException | ServletException e) {
                // Java 7 多异常捕获语法（Multi-catch）：catch (A | B e)
                // 将受检异常（IOException, ServletException）包装为非受检异常（RuntimeException）
                // 受检异常（Checked Exception）：必须 try-catch 或在方法签名上 throws 声明
                // 非受检异常（Unchecked Exception / RuntimeException）：不需要强制处理
                // 参考：https://docs.oracle.com/javase/tutorial/essential/exceptions/
                throw new RuntimeException(e);
            }
        });
    }
}
