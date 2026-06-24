package com.huice.study.setting.domain.model.entity;

import com.huice.study.setting.domain.model.types.WarehouseStatus;
import com.huice.study.setting.domain.model.types.WarehouseType;
import com.huice.study.support.core.IdGenerator;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 仓库领域实体，包含业务属性和行为（充血模型）。
 */
@Getter // 自动生成所有字段的 getter 方法
@Setter // 自动生成所有字段的 setter 方法
@ToString
public class Warehouse {
    private Long id;
    private String tenantId;
    private String warehouseCode;
    private String warehouseName;
    private WarehouseType warehouseType;
    private String contactName;
    private String contactMobile;
    private String province;
    private String city;
    private String district;
    private String address;
    private WarehouseStatus status;
    private String remark;
    private Integer sort;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    // ★ List<WarehouseWorker>：一个仓库有多个仓管员（1:N 关系）。
    //   领域模型中直接保存关联的子对象列表，而不是只存一个 warehouseId。
    //   这样业务层操作时不用查数据库也能拿到关联数据。
    private List<WarehouseWorker> workers;

    /**
     * 初始化默认值 —— 这是领域模型中的"工厂方法"或"初始化行为"。
     * 为什么不在构造方法里做？因为前端可能传部分字段过来，反序列化后仍需要补全默认值。
     *
     ★ IdGenerator.nextId()：分布式 ID 生成器（常用 Snowflake 算法），
     *   确保不同服务器生成的 ID 不重复。
     *   参考：https://en.wikipedia.org/wiki/Snowflake_ID
     */
    public void initDefaults() {
        if (this.status == null) {
            this.status = WarehouseStatus.ACTIVE;
        }
        if (this.sort == null) {
            this.sort = 0;
        }
        this.setId(IdGenerator.nextId());
        this.setCreateTime(LocalDateTime.now());
        this.setUpdateTime(LocalDateTime.now());
    }

    public String computeChangeMessage(Warehouse old) {
        if (old == null) {
            return "";
        }
        List<String> changes = new ArrayList<>();

        if (!equals(old.getWarehouseCode(), this.getWarehouseCode())) {
            changes.add("仓库编码: " + nullToEmpty(old.getWarehouseCode()) + "→" + nullToEmpty(this.getWarehouseCode()));
        }
        if (!equals(old.getWarehouseName(), this.getWarehouseName())) {
            changes.add("仓库名称: " + nullToEmpty(old.getWarehouseName()) + "→" + nullToEmpty(this.getWarehouseName()));
        }
        if (!equals(old.getWarehouseType(), this.getWarehouseType())) {
            changes.add("仓库类型: " + typeName(old.getWarehouseType()) + "→" + typeName(this.getWarehouseType()));
        }
        if (!equals(old.getStatus(), this.getStatus())) {
            changes.add("状态: " + statusName(old.getStatus()) + "→" + statusName(this.getStatus()));
        }
        if (!equals(old.getContactName(), this.getContactName())) {
            changes.add("联系人: " + nullToEmpty(old.getContactName()) + "→" + nullToEmpty(this.getContactName()));
        }
        if (!equals(old.getContactMobile(), this.getContactMobile())) {
            changes.add("手机号: " + nullToEmpty(old.getContactMobile()) + "→" + nullToEmpty(this.getContactMobile()));
        }
        if (!equals(old.getProvince(), this.getProvince())) {
            changes.add("省: " + nullToEmpty(old.getProvince()) + "→" + nullToEmpty(this.getProvince()));
        }
        if (!equals(old.getCity(), this.getCity())) {
            changes.add("市: " + nullToEmpty(old.getCity()) + "→" + nullToEmpty(this.getCity()));
        }
        if (!equals(old.getDistrict(), this.getDistrict())) {
            changes.add("区: " + nullToEmpty(old.getDistrict()) + "→" + nullToEmpty(this.getDistrict()));
        }
        if (!equals(old.getAddress(), this.getAddress())) {
            changes.add("地址: " + nullToEmpty(old.getAddress()) + "→" + nullToEmpty(this.getAddress()));
        }
        if (!equals(old.getRemark(), this.getRemark())) {
            changes.add("备注: " + nullToEmpty(old.getRemark()) + "→" + nullToEmpty(this.getRemark()));
        }

        return String.join(", ", changes);
    }

    // ★ null-safe equals 工具方法
    //   对比两个对象是否相等。直接调 a.equals(b) 如果 a 为 null 会抛空指针，
    //   所以先判断 null。Java 标准库 Objects.equals(a, b) 做同样的事。
    //   参考：https://docs.oracle.com/javase/8/docs/api/java/util/Objects.html#equals-java.lang.Object-java.lang.Object-
    private boolean equals(Object a, Object b) {
        if (a == null && b == null) return true;
        if (a == null || b == null) return false;
        return a.equals(b);
    }

    // ★ 三目运算符 ? :  —— 如果 s == null 返回空字符串，否则返回 s 本身。
    //   参考：https://docs.oracle.com/javase/tutorial/java/nutsandbolts/op2.html
    private String nullToEmpty(String s) {
        return s == null ? "" : s;
    }

    // ★ 枚举的 getDesc()：用枚举的 description 做用户友好展示
    private String typeName(WarehouseType type) {
        return type != null ? type.getDesc() : "";
    }

    private String statusName(WarehouseStatus status) {
        return status != null ? status.getDesc() : "";
    }
}
