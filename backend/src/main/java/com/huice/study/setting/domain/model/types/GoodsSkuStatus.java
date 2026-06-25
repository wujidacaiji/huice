package com.huice.study.setting.domain.model.types;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(type = "integer", enumAsRef = true) //整形枚举
public enum GoodsSkuStatus {
    ACTIVE(0, "启用"),
    INACTIVE(1, "停用");

    private final int code;
    private final String desc;

    GoodsSkuStatus(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    @JsonCreator
    public static GoodsSkuStatus fromCode(Integer code) {
        if (code == null) return null;
        for (GoodsSkuStatus status : values()) { //将数字转换为状态
            if (status.code == code)
                return status;
        }
        return null;
    }

    // 把枚举序列化为 JSON 时，直接输出数字 0/1，而不是字符串ACTIVE，保证前后段交互都为数字0、1
    @JsonValue
    public int getCode() {
        return code;
    }

    public String getDesc() {
        return desc;
    }
}
