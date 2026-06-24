package com.huice.study.setting.domain.model.entity;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.LocalDateTime;

/**
 * 商品sku实体，包含业务属性和行为
 */

@Getter
@Setter
@ToString
public class GoosSku {

    private BigInteger id;
    private String tenantId;
    private String name;
    private String merchantCode;
    private Integer status;
    private BigDecimal purchasePrice;
    private String supplier;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private String enabledMerchantCode;
}
