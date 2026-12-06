-- ============================================================
-- MKT-POINTS 首版场景规则种子（MKT-POINTS-DSN-CR-001 D-004 / 用户确认数值）
-- Flyway 版本：V1.0.1
-- 说明：
--   1) 规则是获取/消耗的准入条件：未配置或停用一律拒绝，不按缺省值放行（AC-021）；
--   2) 数值为运营初值，通过管理端维护，不在代码硬编码；
--   3) valid_days 为空表示使用全局默认有效期（points.default-valid-days）。
-- ============================================================

INSERT INTO `points_rule` (`rule_code`, `rule_name`, `scene_type`, `scene_value`, `points_value`,
                           `single_limit`, `daily_limit`, `weekly_limit`, `monthly_limit`, `valid_days`,
                           `valid_from`, `valid_to`, `status`, `lock_version`, `create_by`, `create_time`,
                           `modify_by`, `modify_time`)
SELECT 'RULE_COMMUNITY_POST', '社区发帖积分', 'EARN', 'COMMUNITY_POST', 10,
       10, 50, NULL, NULL, NULL,
       NULL, NULL, 'ENABLED', 0, 'system', UTC_TIMESTAMP(3), 'system', UTC_TIMESTAMP(3)
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `points_rule` WHERE `rule_code` = 'RULE_COMMUNITY_POST');

INSERT INTO `points_rule` (`rule_code`, `rule_name`, `scene_type`, `scene_value`, `points_value`,
                           `single_limit`, `daily_limit`, `weekly_limit`, `monthly_limit`, `valid_days`,
                           `valid_from`, `valid_to`, `status`, `lock_version`, `create_by`, `create_time`,
                           `modify_by`, `modify_time`)
SELECT 'RULE_DAILY_CHECK_IN', '每日签到积分', 'EARN', 'DAILY_CHECK_IN', 5,
       5, 5, NULL, NULL, NULL,
       NULL, NULL, 'ENABLED', 0, 'system', UTC_TIMESTAMP(3), 'system', UTC_TIMESTAMP(3)
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `points_rule` WHERE `rule_code` = 'RULE_DAILY_CHECK_IN');

INSERT INTO `points_rule` (`rule_code`, `rule_name`, `scene_type`, `scene_value`, `points_value`,
                           `single_limit`, `daily_limit`, `weekly_limit`, `monthly_limit`, `valid_days`,
                           `valid_from`, `valid_to`, `status`, `lock_version`, `create_by`, `create_time`,
                           `modify_by`, `modify_time`)
SELECT 'RULE_MALL_REDEEM', '积分商城兑换', 'CONSUME', 'MALL_REDEEM', 1,
       999999, NULL, NULL, NULL, NULL,
       NULL, NULL, 'ENABLED', 0, 'system', UTC_TIMESTAMP(3), 'system', UTC_TIMESTAMP(3)
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `points_rule` WHERE `rule_code` = 'RULE_MALL_REDEEM');
