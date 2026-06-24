-- 仓库操作日志表
CREATE TABLE IF NOT EXISTS `cfg_warehouse_log` (
    `id`              BIGINT       NOT NULL COMMENT '主键',
    `tenant_id`       VARCHAR(32)  NOT NULL COMMENT '租户ID',
    `warehouse_id`   BIGINT       NOT NULL COMMENT '仓库ID',
    `operator`       VARCHAR(50)  DEFAULT NULL COMMENT '操作人',
    `message`        VARCHAR(500) NOT NULL COMMENT '日志内容',
    `create_time`    DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_tenant_wh_time` (`tenant_id`, `warehouse_id`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='仓库操作日志表';