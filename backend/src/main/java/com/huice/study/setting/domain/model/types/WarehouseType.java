package com.huice.study.setting.domain.model.types;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 仓库类型枚举，定义普通、档口、分销三种类型。
 *
 * 为什么枚举的 code 从 0 开始？
 *   数据库数字类型默认值为 0，如果用 1 开头，新增记录时需要手动设 code，
 *   忘记设的话数据库默认 0 就可能跟某个枚举值冲突。从 0 开始，0 就是一个有效值。
 *
 * @Schema：Swagger/OpenAPI 注解，自动生成 API 文档。
 *   type = "integer" 告诉 Swagger 这个枚举序列化后是整型（code 字段），
 *   而不是默认的字符串（name）。
 *   学习 OpenAPI 3.0：https://swagger.io/docs/specification/about/
 */
@Schema(type = "integer", enumAsRef = true)
public enum WarehouseType {
    // ★ 三个枚举常量 —— 每个都是 WarehouseType 的一个实例
    NORMAL(0, "普通仓库"),
    STALL(1, "档口仓库"),
    DISTRIBUTION(2, "分销仓库");   // ★ 分号结尾！枚举常量声明完后必须加分号

    // ★ final 字段 —— 构造后被 final 修饰，不能重新赋值
    private final int code;        // 数据库存整型，性能好、空间小
    private final String desc;     // 页面展示中文，用户友好

    // ★ 构造方法 —— private（可省略不写），只在 enum 内部使用
    WarehouseType(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    // ★ 静态工厂方法 —— 根据 code 查找对应的枚举常量
    //   参数 Integer 接收 null（MyBatis 查询结果可能为 null）
    @JsonCreator
    public static WarehouseType fromCode(Integer code) {
        if (code == null) return null;               // ★ 防御性编程
        for (WarehouseType type : values()) {        // ★ values() 是编译器生成的
            if (type.code == code) return type;      //   返回所有枚举常量数组
        }
        return null;
    }

    @JsonValue
    public int getCode() {
        return code;
    }

    public String getDesc() {
        return desc;
    }
}
