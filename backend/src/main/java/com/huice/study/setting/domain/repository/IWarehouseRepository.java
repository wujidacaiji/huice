package com.huice.study.setting.domain.repository;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.huice.study.setting.domain.model.entity.Warehouse;
import com.huice.study.setting.domain.model.query.WarehouseQuery;

/**
 * 仓库 Repository 接口，定义仓储契约。
 */
public interface IWarehouseRepository {
    // ★ IPage<Warehouse> — 泛型方法签名
    //   IPage 是 MyBatis Plus 的分页结果接口。
    //   <Warehouse> 表示"这个 IPage 里面装的元素是 Warehouse 类型"。
    //   调用 getRecords() 返回的是 List<Warehouse>，不是 List，不需要强转。
    //   参考（泛型）：https://docs.oracle.com/javase/tutorial/java/generics/
    //   参考（MyBatis Plus）：https://baomidou.com/pages/97710a/
    IPage<Warehouse> findPage(WarehouseQuery query);

    // ★ Long id vs long id：
    //   用 Long（包装类型）—— 如果传入 null 表示"不按 ID 查询"（尽管业务上不合理），
    //   但保持了方法签名的一致性：所有 ID 参数都用 Long。
    Warehouse findById(Long id);

    // ★ 返回值 Long — 返回新创建的记录 ID
    Long save(Warehouse warehouse);

    void update(Warehouse warehouse);
    void deleteById(Long id);
}
