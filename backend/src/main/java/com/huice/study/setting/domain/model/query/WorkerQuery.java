package com.huice.study.setting.domain.model.query;

import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 仓库查询参数对象，封装分页和筛选条件。
 */
@Getter // 自动生成所有字段的 getter 方法
@Setter // 自动生成所有字段的 setter 方法
public class WorkerQuery implements Serializable {
    private String workerNo;
    private String workerName;
}
