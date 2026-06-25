package com.huice.study.setting.domain.service;

import com.huice.study.setting.domain.repository.GoodsSkuRepository;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Service
public class GoodsSkuDomainService {

    @Resource
    private GoodsSkuRepository goodsSkuRepository;

    // 前端未填入商家编码时，系统自动生成商家编码
    public String generateMerchantCode(){
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
        String timeStr = LocalDateTime.now().format(formatter);

        // 格式为SKU+时间戳
        return "SKU" + timeStr;
    }

    // 新增是校验唯一性，允许与已停用的编码重复
    public void checkMerchantCodeUnique(String merchantCode){
        boolean exist = goodsSkuRepository.existsMerchantCode(merchantCode);
        if (exist){
            throw new RuntimeException("该编码已存在！");
        }
    }
}
