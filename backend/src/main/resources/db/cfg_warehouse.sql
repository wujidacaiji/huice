-- 仓库信息表
CREATE TABLE IF NOT EXISTS `cfg_warehouse` (
    `id`              BIGINT       NOT NULL COMMENT '主键',
    `tenant_id`       VARCHAR(32)  NOT NULL COMMENT '租户ID',
    `warehouse_code`  VARCHAR(50)  NOT NULL COMMENT '仓库编码',
    `warehouse_name`  VARCHAR(100) NOT NULL COMMENT '仓库名称',
    `warehouse_type`  INT          NOT NULL DEFAULT 0 COMMENT '仓库类型 0:普通仓库 1:档口仓库 2:分销仓库',
    `contact_name`    VARCHAR(50)  DEFAULT NULL COMMENT '联系人',
    `contact_mobile`  VARCHAR(20)  DEFAULT NULL COMMENT '手机号',
    `province`        VARCHAR(50)  DEFAULT NULL COMMENT '省',
    `city`            VARCHAR(50)  DEFAULT NULL COMMENT '市',
    `district`        VARCHAR(50)  DEFAULT NULL COMMENT '区',
    `address`         VARCHAR(200) DEFAULT NULL COMMENT '详细地址',
    `status`          INT          NOT NULL DEFAULT 0 COMMENT '状态 0:使用中 1:停用',
    `remark`          VARCHAR(500) DEFAULT NULL COMMENT '备注',
    `sort`            INT          DEFAULT 0 COMMENT '排序',
    `create_time`     DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`     DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    PRIMARY KEY (`id`),
    KEY `idx_tenant_sort` (`tenant_id`, `sort`),
    UNIQUE KEY `uk_tenant_code` (`tenant_id`, `warehouse_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='仓库信息表';
