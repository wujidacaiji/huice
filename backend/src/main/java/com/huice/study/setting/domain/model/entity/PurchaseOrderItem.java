package com.huice.study.setting.domain.model.entity;

import com.huice.study.support.core.IdGenerator;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.apache.commons.lang3.ArrayUtils.nullToEmpty;

/**
 * 采购单明细领域实体，包含业务属性和行为
 */

@Getter
@Setter
@ToString
public class PurchaseOrderItem {
    private Long id;
    private String tenantId;
    private String purchaseId;
    private Long skuId;
    private String skuName;
    private String merchantCode;
    private BigDecimal purchasePrice;
    private String supplier;
    private Integer quantity;
    private BigDecimal totalAmount;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    /**
     * 初始化默认值，新增对象时自动补齐主键、时间与默认状态
     */
    public void initDefaults(){
        this.setId((IdGenerator.nextId()));
        this.setCreateTime(LocalDateTime.now());
        this.setUpdateTime(LocalDateTime.now());
    }

    /**
     * 对比新旧采购单字段，生成修改日志
     */
    public String computeChangeMessage(PurchaseOrderItem old){
        if (old == null){
            return "";
        }
        List<String> changes = new ArrayList<>();

        if (!equals(old.getTenantId(), this.getTenantId())){
            changes.add("租户ID: " + nullToEmpty(old.getTenantId()) + "→" + nullToEmpty(this.getTenantId()));
        }

        if (!equals(old.getPurchaseId(), this.getPurchaseId())){
            changes.add("采购单ID：" + nullToEmpty(old.getPurchaseId()) + "→" + nullToEmpty(this.getPurchaseId()));
        }

        if (!equals(old.getSkuId(), this.getSkuId())){
            changes.add("单品ID：" + nullToEmpty(String.valueOf(old.getSkuId())) + "→" + nullToEmpty(String.valueOf(this.getSkuId())));
        }

        if (!equals(old.getSkuName(), this.getSkuName())){
            changes.add("单品名称快照：" + nullToEmpty(old.getSkuName()) + "→" + nullToEmpty(this.getSkuName()));
        }

        if (!equals(old.getMerchantCode(), this.getMerchantCode())){
            changes.add("商家编码快照：" + nullToEmpty(old.getMerchantCode()) + "→" + nullToEmpty(this.getMerchantCode()));
        }

        if (!equals(old.getPurchasePrice(), this.getPurchasePrice())){
            changes.add("采购价：" + nullToStr(old.getPurchasePrice()) + "→" + nullToStr(this.getPurchasePrice()));
        }

        if (!equals(old.getSupplier(), this.getSupplier())){
            changes.add("供应商：" + nullToEmpty(old.getSupplier()) + "→" + nullToEmpty(this.getSupplier()));
        }

        if (!equals(old.getQuantity(), this.getQuantity())){
            changes.add("采购数量：" + nullToEmpty(String.valueOf(old.getQuantity())) + "→" + nullToEmpty(String.valueOf(this.getQuantity())));
        }

        if (!equals(old.getTotalAmount(), this.getTotalAmount())) {
            changes.add("采购总金额：" + nullToEmpty(String.valueOf(old.getTotalAmount())) + "→" + nullToEmpty(String.valueOf(this.getTotalAmount())));
        }
        return String.join(", ", changes);
    }

    private boolean equals(Object a, Object b) {
        if (a == null && b == null) return true;
        if (a == null || b == null) return false;
        return a.equals(b);
    }

    // 如果 s == null 返回空字符串，否则返回 s 本身。
    private String nullToEmpty(String s) {
        return s == null ? "" : s;
    }

    private String nullToStr(BigDecimal num) {return num == null ? "" : num.toPlainString();}
}
