package com.huice.study.setting.interfaces.web.vo;

import com.huice.study.setting.domain.model.entity.Warehouse;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 仓库视图对象（VO），给前端展示的数据格式。
 */
@Getter // 自动生成所有字段的 getter 方法
@Setter // 自动生成所有字段的 setter 方法
// VO（View Object / 视图对象）：专门用于"展示"的数据类，不包含业务逻辑
// 为什么需要 VO？—— 直接暴露领域对象（Warehouse）给前端有 3 个问题：
//   1) 可能暴露敏感字段 2) 枚举类型前端无法直接解析 3) 展示格式可能与领域模型不同
// VO 充当"防腐层"，隔离领域模型和前端展示格式
public class WarehouseVO {
    private Long id;
    private String warehouseCode;
    private String warehouseName;
    private Integer warehouseType;  // ★ Integer（包装类型）而非 int：数据库字段可能为 null
    private String contactName;
    private String contactMobile;
    private String province;
    private String city;
    private String district;
    private String address;
    private Integer status;         // ★ 领域层用枚举 WarehouseStatus，VO 用 Integer 给前端
    private String remark;
    private Integer sort;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private List<WarehouseWorkerVO> workers;  // ★ VO 组合：WarehouseVO 包含 WarehouseWorkerVO 列表

    // 静态工厂方法 of() —— 替代构造方法创建对象
    // 优点：1) 方法名有含义（of/from/valueOf） 2) 每次调用可返回相同对象（单例）
    // 3) 可返回子类型 4) 参数名更清晰
    // 学习静态工厂方法模式：https://www.baeldung.com/java-static-factory-method
    public static WarehouseVO of(Warehouse warehouse) {
        WarehouseVO vo = new WarehouseVO();
        vo.setId(warehouse.getId());
        vo.setWarehouseCode(warehouse.getWarehouseCode());
        vo.setWarehouseName(warehouse.getWarehouseName());
        // 枚举 → int code：数据库/领域层用枚举（类型安全），前端要 int（便于序列化和跨语言处理）
        // .getCode() 返回枚举对应的 int 值（如 WarehouseType.OWN.getCode() → 1）
        // 三目运算符 null 检查：warehouse.getWarehouseType() != null 才取 .code()，否则 null
        vo.setWarehouseType(warehouse.getWarehouseType() != null ? warehouse.getWarehouseType().getCode() : null);
        vo.setContactName(warehouse.getContactName());
        vo.setContactMobile(warehouse.getContactMobile());
        vo.setProvince(warehouse.getProvince());
        vo.setCity(warehouse.getCity());
        vo.setDistrict(warehouse.getDistrict());
        vo.setAddress(warehouse.getAddress());
        // 状态枚举 → int：WarehouseStatus 枚举（如 ENABLED=1, DISABLED=2）转成 int 给前端
        // 前端只需要知道 1=启用, 2=停用，不需要知道 Java 枚举的包名和类结构
        vo.setStatus(warehouse.getStatus() != null ? warehouse.getStatus().getCode() : null);
        vo.setRemark(warehouse.getRemark());
        vo.setSort(warehouse.getSort());
        vo.setCreateTime(warehouse.getCreateTime());
        vo.setUpdateTime(warehouse.getUpdateTime());
        if (warehouse.getWorkers() != null && !warehouse.getWorkers().isEmpty()) {
            vo.setWorkers(WarehouseWorkerVO.ofList(warehouse.getWorkers()));
        }
        return vo;
    }
}
