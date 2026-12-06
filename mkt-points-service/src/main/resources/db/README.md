# MKT-POINTS 数据库迁移

## 约定
- 版本号：`V<大版本>.<小版本>.<序号>__<snake_case_描述>.sql`，已合入脚本禁止修改（只追加新版本）。
- 时间列：`DATETIME(3)`，按 UTC 墙钟写入（服务端 UTC 时钟）；Java 侧统一 `UtcInstantTypeHandler`。
- 金额列：`BIGINT`，单位「积分」，恒为非负整数；余额非负由账户行锁 + 事务保证。
- 索引：按「过滤列 + 排序列」组织，列表查询必须物理分页（禁止内存分页）。

## 版本
| 版本 | 内容 |
| --- | --- |
| V1.0.0 | 建表：账户、入账明细、流水、消耗分摊、规则、运营操作、Outbox |
| V1.0.1 | 首版场景规则种子（COMMUNITY_POST / DAILY_CHECK_IN / MALL_REDEEM） |
