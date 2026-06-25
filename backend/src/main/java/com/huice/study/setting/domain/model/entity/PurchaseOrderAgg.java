package com.huice.study.setting.domain.model.entity;

import java.util.List;

public class PurchaseOrderAgg {

    // 聚合根：订单表头
    private PurchaseOrder mainOrder;
    // 聚合内部的子集合：所有明细行
    private List<PurchaseOrderItem> itemList;

    // 只有getter、setter，没有任何数据库操作代码
    public PurchaseOrder getMainOrder() {
        return mainOrder;
    }
    public void setMainOrder(PurchaseOrder mainOrder) {
        this.mainOrder = mainOrder;
    }
    public List<PurchaseOrderItem> getItemList() {return itemList;}
    public void setItemList(List<PurchaseOrderItem> itemList) {
        this.itemList = itemList;
    }
}
