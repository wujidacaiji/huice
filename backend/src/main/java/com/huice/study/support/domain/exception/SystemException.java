package com.huice.study.support.domain.exception;

/**
 * 系统异常，继承 BaseException，代表可预知的业务错误。
 */
// SystemException 继承 BaseException —— 多层级异常体系的例子
// BaseException（顶层）→ SystemException（具体业务异常）
// 为什么需要多层级？好处：
//  1. GlobalExceptionHandler 可以针对不同层级做不同处理
//     如：BaseException → 返回 {code:业务码, msg:提示}
//         其他 RuntimeException → 返回 {code:500, msg:"服务器繁忙"}
//  2. 可以新增更多子类：如 NotFoundException、DuplicateException、UnauthorizedException
//     每个子类代表一种错误类型，code 不同，前端可以根据 code 执行不同逻辑
public class SystemException extends BaseException {
    public SystemException(String code, String message) {
        super(code, message);
    }

    public SystemException(String code, String message, Throwable cause) {
        super(code, message, null, cause);
    }
}
