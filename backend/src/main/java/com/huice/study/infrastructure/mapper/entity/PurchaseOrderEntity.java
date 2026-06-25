package com.huice.study.infrastructure.mapper.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.LocalDateTime;

/**
 * 采购单实体，与数据库purchase_order一一对应
 */
@Setter
@Getter
@TableName("purchase_order")

public class PurchaseOrderEntity implements Serializable {
    @TableId(value = "id", type = IdType.ASSIGN_ID) //主键自增

    private Long id;

    // tenant_id
    private String tenantId;

    // order_no
    private String orderNo;

    // purchase_time
    private LocalDateTime purchaseTime;
    private BigDecimal freight;
    private String remark;

    // total_amount
    private BigDecimal totalAmount;

    // create_time
    private LocalDateTime createTime;

    // update_time
    private LocalDateTime updateTime;
}
