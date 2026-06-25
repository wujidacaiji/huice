package com.huice.study.setting.domain.repository;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.huice.study.setting.domain.model.entity.GoodsSku;
import com.huice.study.setting.domain.model.query.GoodsSkuQuery;

public interface GoodsSkuRepository {

    // 按照id删除
    void deleteById(Long id);

    // 修改更新
    void update(GoodsSku goodsSku);

    /**
     * 模糊分页查询，按照单品名称和商家编码搜索
     */
    IPage<GoodsSku> findPage(GoodsSkuQuery query);

    //返回新建的数据id
    Long save(GoodsSku goodsSku);

    GoodsSku findById(Long id);

    boolean existsMerchantCode(String merchantCode);
}
