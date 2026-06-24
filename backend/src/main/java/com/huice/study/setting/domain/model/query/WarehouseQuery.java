package com.huice.study.setting.domain.model.query;

import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 仓库查询参数对象，封装分页和筛选条件。
 */
@Getter // 自动生成所有字段的 getter 方法
@Setter // 自动生成所有字段的 setter 方法
public class WarehouseQuery implements Serializable {
    // ★ serialVersionUID — 序列化版本号
    //   反序列化时，JVM 用这个 ID 校验字节流与当前类是否兼容。
    //   如果不写，JVM 会根据类结构自动生成，但类结构变了 ID 也会变，导致反序列化失败。
    //   所以最佳实践是：显式写一个 fixed serialVersionUID。
    //   参考：https://docs.oracle.com/javase/8/docs/api/java/io/Serializable.html
    private static final long serialVersionUID = 1L;
    private Long currentPage = 1L;   // ★ Long（包装类型）— 默认 null，如果前端不传就不分页
    private Long pageSize = 10L;     //   10L：L 后缀表示 Long 字面量，不加 L 是 int
    private String warehouseName;    // String 也是引用类型，默认 null 表示不按此条件筛选
    private Integer warehouseType;   // Integer — 用包装类型！如果前端不传则 null，不加入查询条件
    private Integer status;          // ★ 为什么不用 int？int 默认 0，Status 枚举里 0 是"使用中"，
                                     //   会导致语义混淆（"用户没传" vs "传了 status=0" 无法区分）。
                                     //   用 Integer，null 表示"没传"，0 表示"查询使用中"。
    private String contactName;
    private String contactMobile;
}
