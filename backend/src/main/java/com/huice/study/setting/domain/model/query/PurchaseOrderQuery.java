package com.huice.study.setting.domain.model.query;

public class PurchaseOrderQuery {
    private static final long serialVersionUID = 1L;
    private Long currentPage = 1L;   // ★ Long（包装类型）— 默认 null，如果前端不传就不分页
    private Long pageSize = 10L;

    // 按采购单号模糊查询
    private String orderNo;

    // 按商品规格名称模糊查询
    private String skuName;

    // 按商家编码模糊查询
    private String merchantCode;

    // 按供应商查询
    private String supplier;

    public Object getCurrentPage() {
        return currentPage;
    }

    public Object getPageSize() {
        return pageSize;
    }
}
