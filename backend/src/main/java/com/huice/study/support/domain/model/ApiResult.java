package com.huice.study.support.domain.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

/**
 * 统一 API 响应格式，包装 {code, msg, data, timestamp}。
 */
@Getter // 自动生成所有字段的 getter 方法
@Setter // 自动生成所有字段的 setter 方法
@NoArgsConstructor // 自动生成无参构造方法
@AllArgsConstructor // 自动生成全参构造方法
// ApiResult<T> —— 统一 API 响应格式
// <T> 是 Java 泛型（Generic），表示 data 字段的类型由使用者指定
// 例如：
//   ApiResult<String> res1          → data 是 String 类型
//   ApiResult<UserVO> res2          → data 是 UserVO 类型
//   ApiResult<List<OrderVO>> res3   → data 是 List 类型
// 泛型相当于"类型的占位符"，编译时确定具体类型，保证类型安全
// 参考：https://docs.oracle.com/javase/tutorial/java/generics/
public class ApiResult<T> {
    private int code;
    private String msg;
    private T data;
    private long timestamp;

    // 静态工厂方法（Static Factory Method）—— 替代 new 的语义化方式
    // 好处：方法名能清晰表达意图（ok = 成功，fail = 失败），比 new ApiResult() 更直观
    // ApiResult.ok(data) 一眼看出是"成功的返回"
    // 参考：https://www.baeldung.com/java-constructors-vs-static-factory-methods
    public static <T> ApiResult<T> ok() {
        return new ApiResult<>(0, "success", null, System.currentTimeMillis());
    }

    public static <T> ApiResult<T> ok(T data) {
        return new ApiResult<>(0, "success", data, System.currentTimeMillis());
    }

    public static <T> ApiResult<T> ok(String msg, T data) {
        return new ApiResult<>(0, msg, data, System.currentTimeMillis());
    }

    public static <T> ApiResult<T> fail(int code, String msg) {
        return new ApiResult<>(code, msg, null, System.currentTimeMillis());
    }

    public static <T> ApiResult<T> fail(String msg) {
        return new ApiResult<>(500, msg, null, System.currentTimeMillis());
    }

    public boolean isSuccess() {
        return code == 0;
    }
}
