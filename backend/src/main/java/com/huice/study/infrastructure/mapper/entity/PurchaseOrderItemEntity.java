package com.huice.study.infrastructure.mapper.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
/**
 * 采购单明细实体，与数据库purchase_order_item一一对应
 */
@Getter
@Setter
@TableName("purchase_order_item")
public class PurchaseOrderItemEntity implements Serializable {
    @TableId(value = "id", type = IdType.ASSIGN_ID)//主键自增

    private Long id;

    // tenant_id
    private String tenantId;

    // purchase_id
    private String purchaseId;

    // sku_id
    private Long skuId;

    // sku_name
    private String skuName;

    // merchant_code
    private String merchantCode;

    //purchase_price
    private BigDecimal purchasePrice;

    // supplier
    private String supplier;

    //quantity
    private Integer quantity;

    // total_amount
    private BigDecimal totalAmount;

    // create_time
    private LocalDateTime createTime;

    // update_time
    private LocalDateTime updateTime;
}
