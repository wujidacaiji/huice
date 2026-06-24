package com.huice.study.infrastructure.mapper.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.LocalDateTime;
@Data
@TableName("purchase_order")

public class PurchaseOrderEntity {
    @TableId(value = "id", type = IdType.ASSIGN_ID) //主键自增

    private BigInteger id;
    private String tenantId; // tenant_id
    private String orderNo; // order_no
    private LocalDateTime purchaseTime; //purchase_time
    private BigDecimal freight;
    private String remark;
    private BigDecimal totalAmount; // total_amount
    private LocalDateTime createTime; // create_time
    private LocalDateTime updateTime; // update_time
}
