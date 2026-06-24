package com.huice.study.support.domain.exception;

import lombok.Getter;

/**
 * 基础业务异常，所有业务异常的基类。
 */
@Getter // 自动生成所有字段的 getter 方法
// BaseException 继承 RuntimeException（运行时异常）而不是 Exception（受检异常）
// 为什么要继承 RuntimeException？有两个关键原因：
//
// 1. 不需要显式声明 throws（不污染方法签名）
//    RuntimeException 是"非受检异常"（unchecked exception），
//    方法上不需要写 throws，调用者也不需要 try-catch
//    而 Exception 是"受检异常"（checked exception），必须处理或声明 throws
//
// 2. Spring @Transactional 事务回滚行为
//    Spring 默认只在 RuntimeException 和 Error 时回滚事务
//    如果继承 Exception，抛出业务异常时事务不会回滚，数据可能不一致！
//    重点记忆：@Transactional 默认只对 RuntimeException 回滚
//    参考：https://docs.spring.io/spring-framework/reference/data-access/transaction/declarative/tx-propagation.html
//    参考：https://docs.oracle.com/javase/tutorial/essential/exceptions/runtime.html
public class BaseException extends RuntimeException {
    private final String code;
    private final String message;
    private final Object[] args;

    public BaseException(String code, String message) {
        this(code, message, null);
    }

    public BaseException(String code, String message, Object[] args) {
        super(message);
        this.code = code;
        this.message = message;
        this.args = args;
    }

    public BaseException(String code, String message, Object[] args, Throwable cause) {
        super(message, cause);
        this.code = code;
        this.message = message;
        this.args = args;
    }
}
