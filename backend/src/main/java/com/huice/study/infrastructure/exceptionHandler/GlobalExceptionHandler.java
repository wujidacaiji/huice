package com.huice.study.infrastructure.exceptionHandler;

import com.huice.study.support.domain.exception.BaseException;
import com.huice.study.support.domain.model.ApiResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 全局异常处理器，统一捕获异常并返回统一 JSON 格式。
 */
@Slf4j // 自动生成 log 字段（private static final Logger log）
@RestControllerAdvice
// @RestControllerAdvice：Spring 通知（Advice）的组合注解
// = @ControllerAdvice + @ResponseBody（方法返回值自动序列化为 JSON）
//   @ControllerAdvice：全局增强所有 @Controller，可以拦截异常、绑定数据、校验参数等
//   @ResponseBody：将返回值直接写入 HTTP 响应体（不走视图解析器）
// 异常处理优先级：匹配最精确的子类，按方法声明顺序排列
//   子类异常 → 父类异常 → 兜底异常
// 参考：https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-exceptionhandler.html
public class GlobalExceptionHandler {

    // 处理业务异常：@ExceptionHandler 声明处理 BaseException 及其子类
    // BaseException：自定义业务异常，有 code（错误码）和 message（错误描述）
    // 业务异常用 log.warn 级别记录：因为是预期内的错误（如参数校验失败、资源不存在）
    // 参考 SLF4J 日志级别：trace < debug < info < warn < error
    @ExceptionHandler(BaseException.class)
    public ApiResult<Void> handleBaseException(BaseException e) {
        log.warn("Business exception: code={}, message={}", e.getCode(), e.getMessage());
        // ApiResult：统一 API 响应格式，保证前端接收的永远是 {code, msg, data}
        return ApiResult.fail(e.getMessage());
    }

    // 处理运行时异常：如 NullPointerException、IllegalArgumentException、IndexOutOfBoundsException
    // RuntimeException 是 Unchecked Exception（非受检异常），编译器不强制 try-catch
    // 用 log.error 记录堆栈（第三个参数 e 会把异常栈打印到日志）
    @ExceptionHandler(RuntimeException.class)
    public ApiResult<Void> handleRuntimeException(RuntimeException e) {
        log.error("Runtime exception: {}", e.getMessage(), e);
        return ApiResult.fail(500, e.getMessage());
    }

    // 兜底处理：处理所有未被前两个方法匹配的 Exception
    // Exception 是所有受检异常的父类：IOException, SQLException, ParseException 等
    // 给用户回复通用提示"系统异常"，不暴露敏感的内部错误信息
    @ExceptionHandler(Exception.class)
    public ApiResult<Void> handleException(Exception e) {
        log.error("Unexpected exception: {}", e.getMessage(), e);
        return ApiResult.fail(500, "系统异常，请联系管理员");
    }
}
