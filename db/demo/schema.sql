-- MySQL 8：只用于首次创建演示库。库已存在时请停止，不要覆盖已有数据。
CREATE DATABASE fin_demo CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE fin_demo;

CREATE TABLE `t_category` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `user_id` bigint unsigned NOT NULL DEFAULT '1',
  `name` varchar(32) NOT NULL,
  `type` varchar(16) NOT NULL COMMENT 'INCOME/EXPENSE',
  `parent_id` bigint unsigned NOT NULL DEFAULT '0',
  `sort` int NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_type_name` (`user_id`,`type`,`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='分类';

CREATE TABLE `t_category_rule` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `user_id` bigint unsigned NOT NULL DEFAULT '1',
  `keyword` varchar(64) NOT NULL,
  `category_id` bigint unsigned NOT NULL,
  `priority` int NOT NULL DEFAULT '100',
  `enabled` tinyint NOT NULL DEFAULT '1',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_keyword` (`user_id`,`keyword`),
  KEY `idx_category` (`category_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='关键词分类规则';

CREATE TABLE `t_import_batch` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `user_id` bigint unsigned NOT NULL DEFAULT '1',
  `file_name` varchar(255) NOT NULL,
  `file_md5` char(32) NOT NULL DEFAULT '' COMMENT '文件指纹，防同一文件重复导',
  `total` int NOT NULL DEFAULT '0',
  `success` int NOT NULL DEFAULT '0',
  `duplicate` int NOT NULL DEFAULT '0',
  `failed` int NOT NULL DEFAULT '0',
  `status` varchar(16) NOT NULL DEFAULT 'RUNNING' COMMENT 'RUNNING/SUCCESS/PARTIAL/FAILED',
  `start_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `end_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_user_time` (`user_id`,`start_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='导入批次';

CREATE TABLE `t_import_error` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `batch_id` bigint unsigned NOT NULL,
  `row_no` int NOT NULL COMMENT 'Excel 行号（从 1 开始，给用户看）',
  `reason` varchar(255) NOT NULL,
  `raw_data` text,
  PRIMARY KEY (`id`),
  KEY `idx_batch` (`batch_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='导入失败行';

CREATE TABLE `t_bill` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `user_id` bigint unsigned NOT NULL DEFAULT '1',
  `txn_time` datetime NOT NULL COMMENT '交易时间（UTC+8）',
  `txn_type` varchar(16) NOT NULL COMMENT 'INCOME/EXPENSE/TRANSFER',
  `amount` decimal(12,2) NOT NULL COMMENT '金额，恒为正数',
  `category_id` bigint unsigned NOT NULL DEFAULT '0' COMMENT '0=未分类',
  `merchant` varchar(128) NOT NULL DEFAULT '' COMMENT '交易对方',
  `product` varchar(512) NOT NULL DEFAULT '' COMMENT '商品说明',
  `payment_method` varchar(64) NOT NULL DEFAULT '' COMMENT '支付方式',
  `status` varchar(32) NOT NULL DEFAULT '' COMMENT '当前状态',
  `txn_no` varchar(64) NOT NULL COMMENT '交易单号（去重键）',
  `mch_no` varchar(64) NOT NULL DEFAULT '' COMMENT '商户单号',
  `from_account` varchar(64) DEFAULT NULL COMMENT '转账源账户',
  `to_account` varchar(64) DEFAULT NULL COMMENT '转账目标账户',
  `category_source` varchar(16) NOT NULL DEFAULT 'NONE' COMMENT 'RULE/MODEL/MANUAL/NONE',
  `batch_id` bigint unsigned DEFAULT NULL COMMENT '导入批次',
  `remark` varchar(255) NOT NULL DEFAULT '',
  `deleted` tinyint NOT NULL DEFAULT '0',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_txn` (`user_id`,`txn_no`),
  KEY `idx_user_time` (`user_id`,`txn_time`),
  KEY `idx_user_type_time` (`user_id`,`txn_type`,`txn_time`),
  KEY `idx_user_cat_time` (`user_id`,`category_id`,`txn_time`),
  KEY `idx_user_merchant` (`user_id`,`merchant`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='账单流水';

CREATE TABLE `t_agent_trace` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `trace_id` char(36) NOT NULL,
  `session_id` varchar(64) NOT NULL,
  `step_no` int NOT NULL,
  `tool_name` varchar(64) NOT NULL DEFAULT '',
  `tool_args` json DEFAULT NULL,
  `result_rows` int NOT NULL DEFAULT '0',
  `elapsed_ms` int NOT NULL DEFAULT '0',
  `prompt_tokens` int NOT NULL DEFAULT '0',
  `completion_tokens` int NOT NULL DEFAULT '0',
  `success` tinyint NOT NULL DEFAULT '1',
  `error_msg` varchar(512) DEFAULT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_trace` (`trace_id`),
  KEY `idx_session_time` (`session_id`,`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Agent 每步调用追踪';
