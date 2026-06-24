package com.huice.study.support.domain.model;

import lombok.Getter;
import lombok.Setter;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 分页响应格式，包装分页数据和总记录数。
 */
    @Getter // 自动生成所有字段的 getter 方法
    @Setter // 自动生成所有字段的 setter 方法
public class PagedResult<T> {
    private int code;
    private String msg;
    private PageData<T> data;
    private long timestamp;

    public PagedResult() {
    }

    public PagedResult(List<T> records, long totalCount, long currentPage, long pageSize) {
        this.code = 0;
        this.msg = "success";
        this.timestamp = System.currentTimeMillis();
        this.data = new PageData<>(records, totalCount);
    }

    // of() 和 empty() 是静态工厂方法
    // PagedResult.of(records, totalCount, page, size) → 有数据的分页
    // PagedResult.empty(page, size) → 空分页（搜索无结果时使用）
    // 参考：https://www.baeldung.com/java-constructors-vs-static-factory-methods
    public static <T> PagedResult<T> of(List<T> records, long totalCount, long currentPage, long pageSize) {
        return new PagedResult<>(records, totalCount, currentPage, pageSize);
    }

    public static <T> PagedResult<T> empty(long currentPage, long pageSize) {
        return new PagedResult<>(List.of(), 0, currentPage, pageSize);
    }

@Getter // 自动生成所有字段的 getter 方法
@Setter // 自动生成所有字段的 setter 方法
    // PageData<T> —— 内部类（Inner Class / Nested Class）
    // 内部类是定义在另一个类内部的类，用来封装"只有外部类才用到的数据结构"
    // 这里 PageData 只有 PagedResult 才用，所以直接定义在 PagedResult 内部
    // 好处：代码更内聚，外部不需要知道 PageData 的存在
    // 内部类可以访问外部类的 private 成员（虽然这里没用上）
    // 参考：https://docs.oracle.com/javase/tutorial/java/javaOO/nested.html
    public static class PageData<T> {
        private List<T> data;
        private long totalCount;

        public PageData() {
        }

        public PageData(List<T> data, long totalCount) {
            this.data = data;
            this.totalCount = totalCount;
        }
    }
}
