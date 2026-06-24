package com.huice.study.support.utils;

import lombok.SneakyThrows;
import lombok.experimental.UtilityClass;
import org.springframework.aop.framework.Advised;
import org.springframework.aop.framework.AopContext;

/**
 * AOP 工具类，获取当前类的 Spring 代理对象。
 */
@UtilityClass // 工具类：自动将方法设为 static，构造方法设为 private
public class AopUtils {

    // ======== 获取当前 Spring 代理对象 ========
    // @SneakyThrows（Lombok）：将受检异常（checked exception）转换为非受检异常抛出
    // 原理：javac 编译时插入 throws 字节码
    @SneakyThrows // 隐式抛出受检异常，无需 try-catch 或 throws 声明
    @SuppressWarnings("unchecked")
    public <T> T currentProxy(T pThis) {
        // AopContext.currentProxy() 获取当前线程绑定的代理对象
        // 前提：必须在 @EnableAspectJAutoProxy(exposeProxy = true) 开启状态下使用
        // Spring 通过 ThreadLocal 将代理对象绑定到当前线程
        Object proxy = AopContext.currentProxy();

        // ======== 校验代理对象是否属于当前实例 ========
        // isAopProxy() 判断是否 AOP 代理对象
        // Advised 是 Spring AOP 代理的统一接口
        // getTargetSource().getTarget() 获取被代理的真实目标对象
        // 对比 pThis（当前 this 引用）与真实目标对象是否一致
        if (org.springframework.aop.support.AopUtils.isAopProxy(proxy) && proxy instanceof Advised) {
            T unwrapped = (T) ((Advised) proxy).getTargetSource().getTarget();
            if (unwrapped == pThis) {
                return (T) proxy;
            }
        }

        // 找不到代理对象时抛出异常
        // 常见原因：未配置 exposeProxy = true，或该方法未被 AOP 拦截
        throw new IllegalStateException("Spring proxy not found");
    }
}
