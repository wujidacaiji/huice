package com.huice.study.setting.repository;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huice.study.infrastructure.mapper.GoodsSkuMapper;
import com.huice.study.infrastructure.mapper.entity.GoodsSkuEntity;
import com.huice.study.setting.domain.model.entity.GoodsSku;
import com.huice.study.setting.domain.model.query.GoodsSkuQuery;
import com.huice.study.support.core.tenant.TenantContextHolder;
import org.springframework.stereotype.Repository;
import javax.annotation.Resource;
import com.huice.study.setting.domain.repository.GoodsSkuRepository;

@Repository
public class GoodsSkuRepositoryImpl implements GoodsSkuRepository {
    @Resource
    private GoodsSkuMapper goodsSkuMapper;

    @Override
    public void deleteById(Long id) {
        String tenantId = TenantContextHolder.ensureTenantId();
        goodsSkuMapper.deleteByIdAndTenantId(id, tenantId);
    }

    @Override
    public void update(GoodsSku goodsSku) {
        String tenantId = TenantContextHolder.ensureTenantId();
        GoodsSkuEntity po = domainToPo(goodsSku);
        goodsSkuMapper.updateByIdAndTenantId(po, tenantId);
    }

    @Override
    public IPage<GoodsSku> findPage(GoodsSkuQuery query) {

        // 获取当前登录租户ID
        String tenantId = TenantContextHolder.ensureTenantId();
        Page<GoodsSkuEntity> page = new Page<>(query.getCurrentPage(), query.getPageSize());
        IPage<GoodsSkuEntity> poPage = goodsSkuMapper.selectGoodsPage(page, query,tenantId);

        // 自动批量把PO转为Domain业务对象
        return poPage.convert(this::poToDomain);
    }

    @Override
    public Long save(GoodsSku goodsSku) {
        //String tenantId = TenantContextHolder.ensureTenantId();
        GoodsSkuEntity po = domainToPo(goodsSku);
        goodsSkuMapper.insert(po);
        goodsSku.setId(po.getId());
        return po.getId();
    }

    @Override
    public GoodsSku findById(Long id) {
        String tenantId = TenantContextHolder.ensureTenantId();
        GoodsSkuEntity po = goodsSkuMapper.selectByIdAndTenantId(id, tenantId);
        if (po == null)
            return null;
        return poToDomain(po);
    }

    @Override
    public boolean existsMerchantCode(String merchantCode) {

        String tenantId = TenantContextHolder.ensureTenantId();
        Long count = goodsSkuMapper.countMerchantCode(merchantCode);

        return count>0;
    }

    // 数据库PO对象转变为业务domin对象
    private GoodsSku poToDomain(GoodsSkuEntity po) {

        GoodsSku domain = new GoodsSku();
        domain.setId(po.getId());
        domain.setName(po.getName());
        domain.setTenantId(po.getTenantId());
        domain.setMerchantCode(po.getMerchantCode());
        domain.setStatus(po.getStatus());
        domain.setPurchasePrice((po.getPurchasePrice()));
        domain.setSupplier(po.getSupplier());
        domain.setCreateTime(po.getCreateTime());
        domain.setUpdateTime(po.getUpdateTime());
        domain.setEnabledMerchantCode(po.getEnabledMerchantCode());

        return domain;
    }

    // 业务domain对象转变为数据库PO对象
    private GoodsSkuEntity domainToPo(GoodsSku domain) {

        GoodsSkuEntity po = new GoodsSkuEntity();
        po.setId(domain.getId());
        po.setName(domain.getName());
        po.setTenantId(domain.getTenantId());
        po.setMerchantCode((domain.getMerchantCode()));
        po.setStatus((domain.getStatus()));
        po.setPurchasePrice(domain.getPurchasePrice());
        po.setSupplier(domain.getSupplier());
        po.setCreateTime(domain.getCreateTime());
        po.setUpdateTime((domain.getUpdateTime()));
        po.setEnabledMerchantCode(domain.getEnabledMerchantCode());

        return po;
    }
}
