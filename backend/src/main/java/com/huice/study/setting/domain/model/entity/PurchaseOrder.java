package com.huice.study.setting.domain.model.entity;

import com.huice.study.support.core.IdGenerator;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * 仓采购单领域实体，包含业务属性和行为（充血模型）。
 */
@Getter
@Setter
@ToString
public class PurchaseOrder {
    private Long id;
    private String tenantId;
    private String orderNo;
    private LocalDateTime purchaseTime;
    private BigDecimal freight;
    private String remark;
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
    public String computeChangeMessage(PurchaseOrder oldPurchaseOrder){
        if (oldPurchaseOrder == null){
            return "";
        }
        List<String> changes = new ArrayList<>();

        if (!equals(oldPurchaseOrder.getTenantId(), this.getTenantId())){
            changes.add("租户ID: " + nullToEmpty(oldPurchaseOrder.getTenantId()) + "→" + nullToEmpty(this.getTenantId()));
        }

        if (!equals(oldPurchaseOrder.getOrderNo(), this.getOrderNo())){
            changes.add("采购单号： " + nullToEmpty(oldPurchaseOrder.getOrderNo()) + "→" + nullToEmpty(this.getOrderNo()));
        }

        if (!equals(oldPurchaseOrder.getPurchaseTime(), this.getPurchaseTime())){
            changes.add("采购时间 " + nullToStr(oldPurchaseOrder.getPurchaseTime()) + "→" + nullToStr(this.getPurchaseTime()));
        }

        if (!equals(oldPurchaseOrder.getFreight(), this.getFreight())){
            changes.add("运费 " + nullToEmpty(String.valueOf(oldPurchaseOrder.getFreight()))+ "→" + nullToEmpty(String.valueOf(this.getFreight())));
        }

        if (!equals(oldPurchaseOrder.getRemark(), this.getRemark())){
            changes.add("备注 " + nullToEmpty(oldPurchaseOrder.getRemark()) + "→" + nullToEmpty(this.getRemark()));
        }

        if (!equals(oldPurchaseOrder.getTotalAmount(), this.getTotalAmount())){
            changes.add("整单采购金额 " + nullToEmpty(String.valueOf(oldPurchaseOrder.getTotalAmount())) + "→" + nullToEmpty(String.valueOf(this.getTotalAmount())));
        }

        return String.join(", ", changes);
    }

    private String nullToStr(LocalDateTime purchaseTime) {
        return purchaseTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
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

}
