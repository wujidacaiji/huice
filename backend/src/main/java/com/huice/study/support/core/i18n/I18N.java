package com.huice.study.support.core.i18n;

import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.util.Locale;

/**
 * 国际化（i18n）工具类，通过 MessageSource 读取多语言资源文件。
 */
@Component
public class I18N {
    @Resource
    private MessageSource messageSource;

    private static MessageSource staticMessageSource;

    @PostConstruct // 依赖注入完成后执行：将非静态的 messageSource 赋给静态变量，供静态方法调用
    public void init() {
        staticMessageSource = messageSource;
    }

    public static String getMessage(String code) {
        return getMessage(code, new Object[]{});
    }

    public static String getMessage(String code, Object... args) {
        Locale locale = LocaleContextHolder.getLocale();
        return staticMessageSource.getMessage(code, args, code, locale);
    }

    public static String getMessage(String code, String defaultMessage) {
        return getMessage(code, new Object[]{});
    }

    public static String getMessage(String code, String defaultMessage, Object... args) {
        Locale locale = LocaleContextHolder.getLocale();
        return staticMessageSource.getMessage(code, args, defaultMessage, locale);
    }
}
