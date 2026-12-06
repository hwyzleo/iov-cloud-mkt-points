-- ============================================================
-- MKT-POINTS 积分服务建表（MKT-POINTS-DSN-CR-001 D-001）
-- Flyway 版本：V1.0.0
-- 说明：
--   1) 账户身份 = (user_id, points_type)，首版 points_type 固定 POINTS；
--   2) 余额、累计获取、累计消耗只通过事务内派生更新，无直接改余额的 SQL 入口；
--   3) 入账明细 remaining_amount 为 FIFO 可扣数量，expire_at 一经写入不可变；
--   4) 流水不可变（只 INSERT），request_id 参与幂等，command_hash 判定同键不同命令；
--   5) 消耗分摊表记录「原消耗流水 → 入账明细」，撤销按分摊精确回补（AC-013）；
--   6) 时间列 DATETIME(3) 按 UTC 墙钟存储，禁止 NOW()；服务端 UTC 时钟写入；
--   7) Outbox 与流水同事务落库，由中继异步投递（D-007）。
-- ============================================================

SET NAMES utf8mb4;

-- ------------------------------------------------------------
-- 积分账户
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `points_account` (
    `id`             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`        VARCHAR(64)  NOT NULL COMMENT '用户标识',
    `points_type`    VARCHAR(16)  NOT NULL DEFAULT 'POINTS' COMMENT '点数类型（首版固定 POINTS）',
    `balance`        BIGINT       NOT NULL DEFAULT 0 COMMENT '可用余额（>= 0）',
    `total_earned`   BIGINT       NOT NULL DEFAULT 0 COMMENT '累计获取',
    `total_consumed` BIGINT       NOT NULL DEFAULT 0 COMMENT '累计消耗（净消耗，撤销后回冲）',
    `status`         VARCHAR(16)  NOT NULL DEFAULT 'ENABLED' COMMENT '状态：ENABLED/FROZEN',
    `lock_version`   INT          NOT NULL DEFAULT 0 COMMENT '乐观锁版本',
    `create_by`      VARCHAR(64)  DEFAULT NULL COMMENT '创建者',
    `create_time`    DATETIME(3)  NOT NULL COMMENT '创建时间（UTC）',
    `modify_by`      VARCHAR(64)  DEFAULT NULL COMMENT '修改者',
    `modify_time`    DATETIME(3)  NOT NULL COMMENT '修改时间（UTC）',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_points_account_user_type` (`user_id`, `points_type`),
    KEY `idx_points_account_status_time` (`status`, `modify_time`),
    KEY `idx_points_account_balance` (`balance`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='积分账户表';

-- ------------------------------------------------------------
-- 入账明细（滚动有效期 + FIFO）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `points_entry` (
    `id`               BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    `entry_id`         VARCHAR(64) NOT NULL COMMENT '入账明细业务标识',
    `user_id`          VARCHAR(64) NOT NULL COMMENT '用户标识',
    `points_type`      VARCHAR(16) NOT NULL DEFAULT 'POINTS' COMMENT '点数类型',
    `source_type`      VARCHAR(32) NOT NULL COMMENT '入账来源：COMMUNITY_POST/DAILY_CHECK_IN/ADJUST_GRANT/...',
    `amount`           BIGINT      NOT NULL COMMENT '入账数量（> 0）',
    `remaining_amount` BIGINT      NOT NULL COMMENT '剩余可扣数量（>= 0）',
    `expire_at`        DATETIME(3) NOT NULL COMMENT '到期时间（UTC，一经写入不可变）',
    `request_id`       VARCHAR(64) NOT NULL COMMENT '入账幂等键',
    `biz_id`           VARCHAR(64) DEFAULT NULL COMMENT '业务标识',
    `status`           VARCHAR(16) NOT NULL DEFAULT 'ACTIVE' COMMENT '状态：ACTIVE/EXHAUSTED/EXPIRED',
    `create_by`        VARCHAR(64) DEFAULT NULL COMMENT '创建者',
    `create_time`      DATETIME(3) NOT NULL COMMENT '创建时间（UTC）',
    `modify_by`        VARCHAR(64) DEFAULT NULL COMMENT '修改者',
    `modify_time`      DATETIME(3) NOT NULL COMMENT '修改时间（UTC）',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_points_entry_entry_id` (`entry_id`),
    UNIQUE KEY `uk_points_entry_request` (`points_type`, `request_id`),
    KEY `idx_points_entry_fifo` (`user_id`, `points_type`, `expire_at`),
    KEY `idx_points_entry_expire` (`expire_at`, `remaining_amount`),
    KEY `idx_points_entry_biz` (`biz_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='积分入账明细表';

-- ------------------------------------------------------------
-- 积分流水（不可变）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `points_ledger` (
    `id`            BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    `ledger_id`     VARCHAR(64) NOT NULL COMMENT '流水号',
    `user_id`       VARCHAR(64) NOT NULL COMMENT '用户标识',
    `points_type`   VARCHAR(16) NOT NULL DEFAULT 'POINTS' COMMENT '点数类型',
    `direction`     VARCHAR(24) NOT NULL COMMENT '方向：EARN/CONSUME/EXPIRE/ADJUST_GRANT/ADJUST_DEDUCT/CONSUME_REFUND',
    `amount`        BIGINT      NOT NULL COMMENT '变动数量（正数）',
    `balance_after` BIGINT      NOT NULL COMMENT '变动后余额',
    `source_type`   VARCHAR(32) DEFAULT NULL COMMENT '获取场景',
    `consume_type`  VARCHAR(32) DEFAULT NULL COMMENT '消耗场景',
    `biz_id`        VARCHAR(64) DEFAULT NULL COMMENT '业务标识',
    `request_id`    VARCHAR(64) NOT NULL COMMENT '幂等键',
    `ref_ledger_id` VARCHAR(64) DEFAULT NULL COMMENT '原消耗流水号（撤销）',
    `operator`      VARCHAR(64) DEFAULT NULL COMMENT '操作者（人工调整/撤销）',
    `occurred_at`   DATETIME(3) NOT NULL COMMENT '发生时间（UTC）',
    `remark`        VARCHAR(255) DEFAULT NULL COMMENT '备注',
    `command_hash`  VARCHAR(64) NOT NULL COMMENT '幂等命令指纹（同 requestId 不同命令判定）',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_points_ledger_ledger_id` (`ledger_id`),
    UNIQUE KEY `uk_points_ledger_request` (`points_type`, `request_id`),
    KEY `idx_points_ledger_user_time` (`user_id`, `points_type`, `occurred_at`),
    KEY `idx_points_ledger_direction_time` (`direction`, `occurred_at`),
    KEY `idx_points_ledger_period` (`user_id`, `points_type`, `direction`, `occurred_at`),
    KEY `idx_points_ledger_biz` (`biz_id`),
    KEY `idx_points_ledger_ref` (`ref_ledger_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='积分流水表';

-- ------------------------------------------------------------
-- 消耗分摊（原消耗流水 → 入账明细，撤销精确回补）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `points_consume_allocation` (
    `id`          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    `ledger_id`   VARCHAR(64) NOT NULL COMMENT '消耗流水号',
    `entry_id`    VARCHAR(64) NOT NULL COMMENT '被扣减的入账明细',
    `amount`      BIGINT      NOT NULL COMMENT '从该明细扣减的数量',
    `create_time` DATETIME(3) NOT NULL COMMENT '创建时间（UTC）',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_points_allocation` (`ledger_id`, `entry_id`),
    KEY `idx_points_allocation_entry` (`entry_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='积分消耗分摊表';

-- ------------------------------------------------------------
-- 积分规则
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `points_rule` (
    `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `rule_code`     VARCHAR(64)  NOT NULL COMMENT '规则编码（稳定唯一）',
    `rule_name`     VARCHAR(128) NOT NULL COMMENT '规则名称',
    `scene_type`    VARCHAR(16)  NOT NULL COMMENT '场景类型：EARN/CONSUME',
    `scene_value`   VARCHAR(32)  NOT NULL COMMENT '场景值：COMMUNITY_POST/DAILY_CHECK_IN/MALL_REDEEM/...',
    `points_value`  BIGINT       NOT NULL COMMENT '规则积分值（获取默认值/消耗最小单位）',
    `single_limit`  BIGINT       DEFAULT NULL COMMENT '单次上限（NULL 表示不限）',
    `daily_limit`   BIGINT       DEFAULT NULL COMMENT '日上限（NULL 表示不限）',
    `weekly_limit`  BIGINT       DEFAULT NULL COMMENT '周上限（NULL 表示不限）',
    `monthly_limit` BIGINT       DEFAULT NULL COMMENT '月上限（NULL 表示不限）',
    `valid_days`    INT          DEFAULT NULL COMMENT '入账有效期（天，NULL 用全局默认）',
    `valid_from`    DATETIME(3)  DEFAULT NULL COMMENT '规则生效时间（UTC，NULL 立即）',
    `valid_to`      DATETIME(3)  DEFAULT NULL COMMENT '规则失效时间（UTC，NULL 永久）',
    `status`        VARCHAR(16)  NOT NULL DEFAULT 'DISABLED' COMMENT '状态：ENABLED/DISABLED',
    `lock_version`  INT          NOT NULL DEFAULT 0 COMMENT '乐观锁版本',
    `create_by`     VARCHAR(64)  DEFAULT NULL COMMENT '创建者',
    `create_time`   DATETIME(3)  NOT NULL COMMENT '创建时间（UTC）',
    `modify_by`     VARCHAR(64)  DEFAULT NULL COMMENT '修改者',
    `modify_time`   DATETIME(3)  NOT NULL COMMENT '修改时间（UTC）',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_points_rule_code` (`rule_code`),
    KEY `idx_points_rule_scene` (`scene_type`, `scene_value`, `status`, `valid_from`, `valid_to`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='积分规则表';

-- ------------------------------------------------------------
-- 运营操作留痕（D-006）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `points_operation` (
    `id`           BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    `operation_id` VARCHAR(64) NOT NULL COMMENT '操作业务标识',
    `action`       VARCHAR(32) NOT NULL COMMENT '动作：ADJUST_GRANT/ADJUST_DEDUCT/FREEZE/UNFREEZE/RULE_CREATE/RULE_UPDATE/RULE_STATUS/EXPIRE_RUN',
    `object_type`  VARCHAR(32) NOT NULL COMMENT '对象类型：ACCOUNT/ENTRY/LEDGER/RULE',
    `object_id`    VARCHAR(64) NOT NULL COMMENT '对象标识',
    `operator`     VARCHAR(64) NOT NULL COMMENT '操作者',
    `operated_at`  DATETIME(3) NOT NULL COMMENT '操作时间（UTC）',
    `result`       VARCHAR(16) NOT NULL COMMENT '结果：SUCCESS/FAILED',
    `request_id`   VARCHAR(64) DEFAULT NULL COMMENT '请求幂等键',
    `trace_id`     VARCHAR(64) DEFAULT NULL COMMENT '链路追踪 ID',
    `remark`       VARCHAR(255) DEFAULT NULL COMMENT '备注（原因）',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_points_operation_id` (`operation_id`),
    KEY `idx_points_operation_time` (`operated_at`),
    KEY `idx_points_operation_object` (`object_type`, `object_id`),
    KEY `idx_points_operation_operator` (`operator`, `operated_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='积分运营操作记录表';

-- ------------------------------------------------------------
-- 事务性事件发件箱（D-007：流水落库必有事件）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `points_outbox` (
    `id`              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `event_id`        VARCHAR(64)  NOT NULL COMMENT '事件唯一 ID',
    `event_type`      VARCHAR(32)  NOT NULL COMMENT '事件类型',
    `aggregate_type`  VARCHAR(32)  NOT NULL COMMENT '聚合类型：ACCOUNT',
    `aggregate_id`    VARCHAR(128) NOT NULL COMMENT '聚合 ID（userId:pointsType）',
    `topic`           VARCHAR(128) NOT NULL COMMENT '目标 Topic',
    `message_key`     VARCHAR(128) NOT NULL COMMENT 'Kafka Key（userId:pointsType）',
    `payload`         TEXT         NOT NULL COMMENT '不可变 JSON 载荷',
    `publish_state`   VARCHAR(32)  NOT NULL COMMENT '发布状态：PENDING/FAILED_RETRYABLE/PUBLISHED/DEAD',
    `retry_count`     INT          NOT NULL DEFAULT 0 COMMENT '已重试次数',
    `next_retry_time` DATETIME(3)  DEFAULT NULL COMMENT '下次重试时间（UTC）',
    `published_at`    DATETIME(3)  DEFAULT NULL COMMENT 'Broker 确认时间（UTC）',
    `last_error`      VARCHAR(2000) DEFAULT NULL COMMENT '脱敏的最后错误',
    `create_time`     DATETIME(3)  NOT NULL COMMENT '创建时间（UTC）',
    `modify_time`     DATETIME(3)  NOT NULL COMMENT '修改时间（UTC）',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_points_outbox_event_id` (`event_id`),
    KEY `idx_points_outbox_scan` (`publish_state`, `next_retry_time`),
    KEY `idx_points_outbox_aggregate` (`aggregate_type`, `aggregate_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='积分事务性事件发件箱';
