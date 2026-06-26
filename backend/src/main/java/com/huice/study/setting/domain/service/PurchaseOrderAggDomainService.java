package com.huice.study.setting.domain.service;

import com.huice.study.setting.domain.model.entity.PurchaseOrderAgg;
import com.huice.study.setting.domain.model.entity.PurchaseOrderItem;
import com.huice.study.setting.domain.repository.PurchaseOrderRepository;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class PurchaseOrderAggDomainService {

    @Resource
    private PurchaseOrderRepository purchaseOrderRepository;

     //前端如果没有输入采购单单号，则由系统自动生成
    private static final AtomicInteger SEQ = new AtomicInteger(1);

    public String generateOrderNo() {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMdd");
        String date = LocalDateTime.now().format(formatter);
        int num = SEQ.getAndIncrement() % 10000;
        return String.format("PO%s%04d", date, num);
    }

    // 校验采购单号唯一性
    public void checkOrderNoUnique(String orderNo){
        boolean exists = purchaseOrderRepository.isExistsOrderNo(orderNo);
        if (exists) {
            throw new RuntimeException("采购单号已存在，请重新填写！");
        }
    }

    public void caculateAmout(PurchaseOrderAgg purchaseOrderAgg){
        BigDecimal total = BigDecimal.ZERO;
        for (PurchaseOrderItem item:purchaseOrderAgg.getItemList()) {

            // 公式：采购价 * 数量 = 单行金额
            BigDecimal lineAmount = item.getPurchasePrice()
                    .multiply(new BigDecimal(item.getQuantity()))
                    .setScale(2, RoundingMode.HALF_UP);
            item.setTotalAmount(lineAmount);

            // 累加整单总额
            total = total.add(lineAmount);
        }

        // 回填到主单整单总金额
        purchaseOrderAgg.getMainOrder().setTotalAmount(total);
    }
}
