package com.huice.study.infrastructure.mapper.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huice.study.setting.domain.model.types.GoodsSkuStatus;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.LocalDateTime;

/**
 * 商品sku实体，与数据库goods_sku一一对应
 */
@Getter
@Setter
@TableName("goods_sku")

public class GoodsSkuEntity implements Serializable {
    @TableId(value = "id", type = IdType.ASSIGN_ID) //主键自增

    private Long id;

    // tenant_id
    private String tenantId;
    private String name;

    // merchant_code
    private String merchantCode;
    private GoodsSkuStatus status;

    // purchase_price
    private BigDecimal purchasePrice;
    private String supplier;

    // create_time
    private LocalDateTime createTime;

    // update_time
    private LocalDateTime updateTime;

    // enabled_merchant_code
    private String enabledMerchantCode;

    public void setStatus(GoodsSkuStatus status) {
        this.status  = status;
    }
}
