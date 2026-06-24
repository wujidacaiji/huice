package com.huice.study.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huice.study.infrastructure.mapper.entity.PurchaseOrderEntity;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface PurchaseOrderMapper  extends BaseMapper<PurchaseOrderEntity> {
}
