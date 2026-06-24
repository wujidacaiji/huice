-- 仓库作业人员表
CREATE TABLE IF NOT EXISTS `cfg_warehouse_worker` (
    `id`              BIGINT       NOT NULL COMMENT '主键',
    `warehouse_id`   BIGINT       NOT NULL COMMENT '仓库ID',
    `worker_no`       VARCHAR(50)  NOT NULL COMMENT '工号',
    `worker_name`     VARCHAR(100) NOT NULL COMMENT '姓名',
    `age`             INT          DEFAULT NULL COMMENT '年龄',
    `hire_date`       DATE         DEFAULT NULL COMMENT '入职日期',
    `base_salary`     DECIMAL(10,2) DEFAULT 0.00 COMMENT '基本工资',
    `performance_salary` DECIMAL(10,2) DEFAULT 0.00 COMMENT '绩效工资',
    `create_time`     DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`     DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    PRIMARY KEY (`id`),
    KEY `idx_warehouse_id` (`warehouse_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='仓库作业人员表';