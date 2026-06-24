package com.huice.study.setting.interfaces.web.vo;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 仓库日志视图对象（VO）。
 */
@Getter // 自动生成所有字段的 getter 方法
@Setter // 自动生成所有字段的 setter 方法
// WarehouseLogVO：日志的视图对象，与 WarehouseLog（领域对象）字段相同
// 为什么领域对象和 VO 字段一样还要分开？
//   1) 领域对象属于"内部"，VO 属于"外部契约"——接口的返回格式应该独立于内部实现
//   2) 未来 VO 可能需要额外字段（如操作人中文名、格式化后的时间字符串）
//   3) 领域对象的修改不应自动影响 API 返回格式
// 学习 DDD 分层架构：https://martinfowler.com/bliki/AnemicDomainModel.html
public class WarehouseLogVO {
    private Long id;
    private Long warehouseId;
    private String operator;
    private String message;
    private LocalDateTime createTime;
}
