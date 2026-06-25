package com.huice.study.setting.domain.model.query;

public class GoodsSkuQuery {
    private static final long serialVersionUID = 1L;
    private Long currentPage = 1L;   // ★ Long（包装类型）— 默认 null，如果前端不传就不分页
    private Long pageSize = 10L;

    // 按商品名称模糊搜索
    private String name;

    // 按商家编码模糊搜索
    private String merchantCode;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getMerchantCode() {
        return merchantCode;
    }

    public void setMerchantCode(String merchantCode) {
        this.merchantCode = merchantCode;
    }

    public Long getCurrentPage() {
        return currentPage;
    }

    public void setCurrentPage(Long currentPage) {
        this.currentPage = currentPage;
    }

    public Long getPageSize() {
        return pageSize;
    }

    public void setPageSize(Long pageSize) {
        this.pageSize = pageSize;
    }
}
