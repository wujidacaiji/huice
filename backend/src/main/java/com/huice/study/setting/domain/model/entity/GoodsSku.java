package com.huice.study.setting.domain.model.entity;

import com.huice.study.setting.domain.model.types.GoodsSkuStatus;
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
 * 商品sku领域实体，包含业务属性和行为
 */

@Getter
@Setter
@ToString
public class GoodsSku {
    private Long id;
    private String tenantId;
    private String name;
    private String merchantCode;
    private GoodsSkuStatus status;
    private BigDecimal purchasePrice;
    private String supplier;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private String enabledMerchantCode;

    /**
     * 初始化默认值，新增对象时自动补齐主键、时间与默认状态
     */
    public void initDefaults() {
        if (this.status == null) {
            // 0：启用，1：停用
            this.status = GoodsSkuStatus.ACTIVE;
        }
        this.setId(IdGenerator.nextId());
        this.setCreateTime(LocalDateTime.now());
        this.setUpdateTime(LocalDateTime.now());
    }

    /**
     * 对比新旧商品sku字段，生成修改日志
     */
    public String computeChangeMessage(GoodsSku oldGoodSku){
        if (oldGoodSku == null) {
            return "";
        }
        List<String> changes = new ArrayList<>();

        if (!equals(oldGoodSku.getTenantId(), this.getTenantId())) {
            changes.add("租户ID: " + nullToEmpty(oldGoodSku.getTenantId()) + "→" + nullToEmpty(this.getTenantId()));
        }

        if (!equals(oldGoodSku.getName(), this.getName())) {
            changes.add("商品名称: " + nullToEmpty(oldGoodSku.getName()) + "→" + nullToEmpty(this.getName()));
        }

        if (!equals(oldGoodSku.getMerchantCode(), this.getMerchantCode())) {
            changes.add("商家商品编码/SKU编码: " + nullToEmpty(oldGoodSku.getMerchantCode()) + "→" + nullToEmpty(this.getMerchantCode()));
        }

        if (!equals(oldGoodSku.getStatus(), this.getStatus())) {
            changes.add("状态: " + statusName(oldGoodSku.getStatus()) + "→" + statusName(this.getStatus()));
        }

        if (!equals(oldGoodSku.getPurchasePrice(), this.getPurchasePrice())) {
            changes.add("采购价 " + nullToStr(oldGoodSku.getPurchasePrice()) + "→" + nullToStr(this.getPurchasePrice()));
        }

        if (!equals(oldGoodSku.getSupplier(), this.getSupplier())) {
            changes.add("供应商 " + nullToEmpty(oldGoodSku.getSupplier()) + "→" + nullToEmpty(this.getSupplier()));
        }

        if (!equals(oldGoodSku.getEnabledMerchantCode(), this.getEnabledMerchantCode())) {
            changes.add("可用商家编码 " + nullToEmpty(oldGoodSku.getEnabledMerchantCode()) + "→" + nullToEmpty(this.getEnabledMerchantCode()));
        }
        return String.join(", ", changes);
    }

    //  BigDecimal空值处理
    private String nullToStr(BigDecimal num) {return num == null ? "" : num.toPlainString();}

    // 对比两个对象是否相等
    private boolean equals(Object a, Object b) {
        if (a == null && b == null) return true;
        if (a == null || b == null) return false;
        return a.equals(b);
    }

    // 三目运算符 ? :  —— 如果 s == null 返回空字符串，否则返回 s 本身。
    private String nullToEmpty(String s) {
        return s == null ? "" : s;
    }

    //三目运算符，如果状态不为null则返回状态本身的汉字状态，否则返回空字符串
    private String statusName(GoodsSkuStatus status) {
        return status != null ? status.getDesc() : "";
    }
}
