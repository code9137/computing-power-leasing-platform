-- =========================================================
-- 文件名: database_full_init.sql
-- 作用  : 算力-绿电项目数据库一键初始化（迁移一键部署版）
-- 适用  : MySQL 5.7+ / MySQL 8.0+
-- 数据库: lease_rental
-- 注意  : 本脚本会清空并重建核心业务表数据（DROP TABLE IF EXISTS）
-- 更新  : 2026-04-17（用于跨机器迁移部署）
-- 用法  : mysql -uroot -p123456 < demo/sql/database_full_init.sql
-- 登录规则:
--   1) 前端登录输入使用 bytes32（0x + 64hex）
--   2) 数据库中供应商地址保留 EOA（0x + 40hex）
--   3) 后端已做兼容：bytes32 输入可自动匹配库中 40 位地址
-- =========================================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

CREATE DATABASE IF NOT EXISTS `lease_rental`
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_general_ci;

USE `lease_rental`;

-- =========================================================
-- 1. 清理旧表（按依赖顺序）
-- =========================================================
DROP TABLE IF EXISTS `use`;
DROP TABLE IF EXISTS `trade_history`;
DROP TABLE IF EXISTS `green_owner`;
DROP TABLE IF EXISTS `green_power`;
DROP TABLE IF EXISTS `lease`;
DROP TABLE IF EXISTS `user`;

-- =========================================================
-- 2. 用户表
-- type: 1=普通采购方 2=算力供应商 3=电力供应商
-- =========================================================
CREATE TABLE `user` (
  `username`      VARCHAR(64)  NOT NULL,
  `password`      VARCHAR(255) NOT NULL,
  `idCardNumber`  VARCHAR(128) DEFAULT NULL,
  `phoneNumber`   VARCHAR(32)  DEFAULT NULL,
  `type`          INT          NOT NULL DEFAULT 1,
  `money`         INT          NOT NULL DEFAULT 0,
  `carbon_points` INT          NOT NULL DEFAULT 0,
  `last_carbon_award_points` INT NOT NULL DEFAULT 0,
  `last_carbon_award_at` BIGINT DEFAULT NULL,
  `user_address`  VARCHAR(128) DEFAULT NULL,
  `created_at`    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`username`),
  KEY `idx_user_type` (`type`),
  KEY `idx_user_address` (`user_address`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- =========================================================
-- 3. 算力设备表
-- onLine: 0=在线可租 1=租赁中 2=维修/下架
-- =========================================================
CREATE TABLE `lease` (
  `sn`                VARCHAR(128) NOT NULL,
  `green_power`       INT          NOT NULL DEFAULT 0,
  `onLine`            VARCHAR(16)  NOT NULL DEFAULT '0',
  `hash`              VARCHAR(255) DEFAULT NULL,
  `price`             INT          NOT NULL DEFAULT 0,
  `cpu`               VARCHAR(128) DEFAULT NULL,
  `gpu`               VARCHAR(128) DEFAULT NULL,
  `memory`            VARCHAR(64)  DEFAULT NULL,
  `power`             DOUBLE       DEFAULT NULL,
  `temperature`       DOUBLE       DEFAULT NULL,
  `status_detail`     VARCHAR(255) DEFAULT NULL,
  `last_update_hash`  VARCHAR(255) DEFAULT NULL,
  `created_at`        TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`        TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`sn`),
  KEY `idx_lease_online` (`onLine`),
  KEY `idx_lease_price` (`price`),
  KEY `idx_lease_green` (`green_power`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- =========================================================
-- 4. 当前租赁表（表名 use 为关键字，必须加反引号）
-- =========================================================
CREATE TABLE `use` (
  `sn`         VARCHAR(128) NOT NULL,
  `username`   VARCHAR(64)  NOT NULL,
  `time`       BIGINT       NOT NULL,
  `end_time`   BIGINT       NOT NULL,
  `price`      INT          NOT NULL DEFAULT 0,
  `created_at` TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`username`, `sn`),
  KEY `idx_use_sn` (`sn`),
  KEY `idx_use_username` (`username`),
  CONSTRAINT `fk_use_user` FOREIGN KEY (`username`) REFERENCES `user` (`username`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_use_lease` FOREIGN KEY (`sn`) REFERENCES `lease` (`sn`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- =========================================================
-- 5. 历史订单表
-- =========================================================
CREATE TABLE `trade_history` (
  `id`         BIGINT       NOT NULL AUTO_INCREMENT,
  `username`   VARCHAR(64)  NOT NULL,
  `start_time` BIGINT       NOT NULL,
  `end_time`   BIGINT       NOT NULL,
  `lease`      VARCHAR(128) NOT NULL,
  `price`      INT          NOT NULL DEFAULT 0,
  `created_at` TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_trade_history_username` (`username`),
  KEY `idx_trade_history_lease` (`lease`),
  KEY `idx_trade_history_start_time` (`start_time`),
  CONSTRAINT `fk_trade_user` FOREIGN KEY (`username`) REFERENCES `user` (`username`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- =========================================================
-- 6. 绿证详情表
-- =========================================================
CREATE TABLE `green_power` (
  `id`         INT         NOT NULL,
  `type`       VARCHAR(64) NOT NULL,
  `time_start` BIGINT      NOT NULL,
  `time_end`   BIGINT      NOT NULL,
  `power`      BIGINT      NOT NULL,
  `created_at` TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_green_type` (`type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- =========================================================
-- 7. 绿证持有关系表
-- =========================================================
CREATE TABLE `green_owner` (
  `row_id`     BIGINT      NOT NULL AUTO_INCREMENT,
  `username`   VARCHAR(64) NOT NULL,
  `id`         VARCHAR(64) NOT NULL,
  `created_at` TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`row_id`),
  UNIQUE KEY `uk_green_owner_user_cert` (`username`, `id`),
  KEY `idx_green_owner_id` (`id`),
  CONSTRAINT `fk_green_owner_user` FOREIGN KEY (`username`) REFERENCES `user` (`username`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- =========================================================
-- 8. 全量演示数据（覆盖三角色+设备+绿证+当前订单+历史订单）
-- 说明: 下述 password 均为 BCrypt 哈希（当前示例统一使用同一哈希值）
--       重点联调账号已对齐：AAA(算力供应商)、BBB(电力供应商)、CCC(普通用户)
--       普通用户 user_address 为合约用户键（bytes32），不是 EOA 地址
--       AAA/BBB 为供应商地址，存储为 40 位 EOA，登录时可输入其 bytes32 形式
-- =========================================================

INSERT INTO `user`(`username`,`password`,`idCardNumber`,`phoneNumber`,`type`,`money`,`carbon_points`,`user_address`) VALUES
('AAA',             '$2a$10$17z6Jh9v7wOG/sPZuULJr.Br/weppgCPTTT/LFVS1XzpxTtkHDSdC', NULL, '13800000001', 2, 90000, 0, '0xd42569155a46df2d60dae0d8c7a07541ac0c1646'),
('BBB',             '$2a$10$17z6Jh9v7wOG/sPZuULJr.Br/weppgCPTTT/LFVS1XzpxTtkHDSdC', NULL, '13800000002', 3, 88000, 0, '0x38d9e21a553952a5bf9dd46c3f002a65bae94d10'),
('CCC',             '$2a$10$17z6Jh9v7wOG/sPZuULJr.Br/weppgCPTTT/LFVS1XzpxTtkHDSdC', '9d770f8993fbd30f6f9cfaf8f8ce70f7cf946ee23fd6a03cb4830a127d4d1642', '13800000003', 1, 52000, 0, '0x5e378afcce308823b20f880e38d89974e3c476d277066ea467eb516b6d47fdf3'),
('buyer_alpha',     '$2a$10$17z6Jh9v7wOG/sPZuULJr.Br/weppgCPTTT/LFVS1XzpxTtkHDSdC', NULL, '13810000001', 1, 45000, 0, '0x392709356fd9474aac99983e123711129d91b08d64f25fe460519911dcef644b'),
('buyer_beta',      '$2a$10$17z6Jh9v7wOG/sPZuULJr.Br/weppgCPTTT/LFVS1XzpxTtkHDSdC', NULL, '13810000002', 1, 32000, 0, '0xb425a6f8d5d78ca5acb7f7d68e4c2ebf05c29f3ea3f2e8fef6c7fcfe6ef9f5b1'),
('buyer_gamma',     '$2a$10$17z6Jh9v7wOG/sPZuULJr.Br/weppgCPTTT/LFVS1XzpxTtkHDSdC', NULL, '13810000003', 1, 51000, 0, '0xc7d2cbd8d0f251f7867ac29d21e0deeb4316fb03f7bd164d8ea2f88aee5d8b62'),
('provider_demo',   '$2a$10$17z6Jh9v7wOG/sPZuULJr.Br/weppgCPTTT/LFVS1XzpxTtkHDSdC', NULL, '13820000001', 2, 76000, 0, '0x4490764339c6ca87c2c827bdb07f8ef04b6fdbcc'),
('power_demo',      '$2a$10$17z6Jh9v7wOG/sPZuULJr.Br/weppgCPTTT/LFVS1XzpxTtkHDSdC', NULL, '13830000001', 3, 73000, 0, '0xc58b86d6bf38707d39e8b0e2a0b6576a08cc5faa'),
('test_user',       '$2a$10$17z6Jh9v7wOG/sPZuULJr.Br/weppgCPTTT/LFVS1XzpxTtkHDSdC', NULL, '13911110001', 1, 24000, 0, '0x1ff9f95a30bbf5db2fbd376e2774f8f79eeb8aa53eaefcbf1810a0ea9d5f6119'),
('test_id_user',    '$2a$10$17z6Jh9v7wOG/sPZuULJr.Br/weppgCPTTT/LFVS1XzpxTtkHDSdC', '0f9a6a2c3f2cb65a4b67adf47f9836f6929ba3074b7c9f70358ecf4a1d8db8f4', '13911110002', 1, 26000, 0, '0x7d8d357c1ef66b26af37b153a6c90f997d46d6df4bf4c4ca7f1cd5812eb06635');

INSERT INTO `lease`(`sn`,`green_power`,`onLine`,`hash`,`price`,`cpu`,`gpu`,`memory`,`power`,`temperature`,`status_detail`,`last_update_hash`) VALUES
('SN-A1001',1,'1','',399,'EPYC 9654','H800','80GB',2.4,46.2,'RUNNING',''),
('SN-A1002',0,'0','',299,'EPYC 9554','H20','96GB',2.0,29.5,'IDLE',''),
('SN-A1003',1,'1','',459,'Xeon 8480+','A800','80GB',2.6,48.3,'RENTED',''),
('SN-A1004',0,'2','',199,'EPYC 9374F','RTX6000','48GB',1.8,68.8,'MAINTENANCE',''),
('SN-A1005',1,'0','',520,'EPYC 9754','H800','80GB',2.8,31.6,'GREEN_READY',''),
('SN-A1006',0,'1','',249,'Xeon 8468','L40S','48GB',1.9,42.1,'RUNNING',''),
('SN-B2001',1,'1','',699,'EPYC 9754','H800','80GB',2.9,47.1,'RUNNING',''),
('SN-B2002',1,'1','',649,'EPYC 9654','A800','80GB',2.7,45.6,'RUNNING',''),
('SN-B2003',0,'0','',329,'EPYC 9554','H20','96GB',2.1,28.9,'IDLE',''),
('SN-B2004',0,'2','',259,'Xeon 8480+','RTX6000','48GB',1.9,70.4,'MAINTENANCE',''),
('SN-B2005',1,'0','',579,'EPYC 9374F','H800','80GB',2.5,33.2,'GREEN_READY',''),
('SN-B2006',0,'1','',289,'Xeon 8468','L40S','48GB',1.8,41.3,'RUNNING',''),
('SN-B2007',1,'1','',739,'EPYC 9754','H800','94GB',3.1,49.8,'RENTED',''),
('SN-B2008',0,'0','',199,'EPYC 9124','RTX5000','32GB',1.4,30.1,'IDLE',''),
('SN-B2009',1,'1','',489,'Xeon 8458P','A6000','48GB',2.2,44.0,'RUNNING',''),
('SN-B2010',0,'2','',149,'EPYC 9254','RTX4000','24GB',1.1,66.2,'FAULT',''),
('SN-B2011',1,'0','',819,'EPYC 9754','H100','80GB',3.4,35.0,'READY',''),
('SN-B2012',0,'1','',309,'EPYC 9454','L40','48GB',1.9,42.7,'RUNNING','');

INSERT INTO `green_power`(`id`,`type`,`time_start`,`time_end`,`power`) VALUES
(1001,'solar',1744041600000,1775577600000,12000),
(1002,'wind',1744041600000,1775577600000,18000),
(1003,'hydro',1744041600000,1775577600000,22000),
(1004,'biomass',1744041600000,1775577600000,9000),
(2001,'solar',1735689600000,1767225600000,12000),
(2002,'wind',1735689600000,1767225600000,21000),
(2003,'hydro',1735689600000,1767225600000,26000),
(2004,'biomass',1735689600000,1767225600000,9000),
(2005,'solar',1735689600000,1767225600000,15000),
(2006,'wind',1735689600000,1767225600000,18000),
(2007,'hydro',1735689600000,1767225600000,24000),
(2008,'solar',1735689600000,1767225600000,13000),
(2009,'wind',1735689600000,1767225600000,17000),
(2010,'biomass',1735689600000,1767225600000,11000),
(2011,'solar',1735689600000,1767225600000,14000),
(2012,'hydro',1735689600000,1767225600000,28000);

INSERT INTO `green_owner`(`username`,`id`) VALUES
('AAA','1001'),
('AAA','1002'),
('BBB','1003'),
('provider_demo','1004'),
('provider_demo','2001'),
('provider_demo','2002'),
('power_demo','2003'),
('power_demo','2004'),
('buyer_alpha','2005'),
('buyer_alpha','2006'),
('buyer_beta','2007'),
('buyer_beta','2008'),
('buyer_gamma','2009'),
('test_user','2010'),
('test_id_user','2011');

INSERT INTO `use`(`sn`,`username`,`time`,`end_time`,`price`) VALUES
('SN-A1001','test_user',1776000000000,1776086400000,399),
('SN-A1003','test_id_user',1776003600000,1776090000000,459),
('SN-B2001','buyer_alpha',1776100000000,1776186400000,699),
('SN-B2002','buyer_alpha',1776103600000,1776190000000,649),
('SN-B2006','buyer_beta',1776110000000,1776196400000,289),
('SN-B2007','buyer_gamma',1776120000000,1776206400000,739),
('SN-B2009','buyer_gamma',1776123600000,1776210000000,489),
('SN-B2012','buyer_beta',1776130000000,1776216400000,309);

INSERT INTO `trade_history`(`username`,`start_time`,`end_time`,`lease`,`price`) VALUES
('test_user',1775318400000,1775404800000,'SN-A1002',299),
('test_user',1775491200000,1775577600000,'SN-A1006',249),
('test_id_user',1775577600000,1775664000000,'SN-A1005',520),
('test_id_user',1775750400000,1775836800000,'SN-A1001',399),
('buyer_alpha',1774800000000,1774886400000,'SN-B2003',329),
('buyer_alpha',1774886400000,1774972800000,'SN-B2005',579),
('buyer_alpha',1774972800000,1775059200000,'SN-B2006',289),
('buyer_alpha',1775059200000,1775145600000,'SN-B2009',489),
('buyer_beta',1774800000000,1774886400000,'SN-B2008',199),
('buyer_beta',1774886400000,1774972800000,'SN-B2010',149),
('buyer_beta',1774972800000,1775059200000,'SN-B2012',309),
('buyer_beta',1775059200000,1775145600000,'SN-B2004',259),
('buyer_gamma',1774800000000,1774886400000,'SN-B2001',699),
('buyer_gamma',1774886400000,1774972800000,'SN-B2002',649),
('buyer_gamma',1774972800000,1775059200000,'SN-B2007',739),
('buyer_gamma',1775059200000,1775145600000,'SN-B2011',819),
('buyer_gamma',1775145600000,1775232000000,'SN-B2006',289),
('buyer_gamma',1775232000000,1775318400000,'SN-B2009',489);

-- =========================================================
-- 8.1 趋势增强样本（近30天）
-- 说明:
--   为数据看板的 7/30 天订单趋势、收入趋势、碳积分趋势提供稳定样本。
--   使用当前日期动态生成，保证任意日期导入都能形成连续趋势曲线。
-- =========================================================
INSERT INTO `trade_history`(`username`,`start_time`,`end_time`,`lease`,`price`)
SELECT
  CASE MOD(seq.n, 6)
    WHEN 0 THEN 'CCC'
    WHEN 1 THEN 'buyer_alpha'
    WHEN 2 THEN 'buyer_beta'
    WHEN 3 THEN 'buyer_gamma'
    WHEN 4 THEN 'test_user'
    ELSE 'test_id_user'
  END AS username,
  (
    UNIX_TIMESTAMP(
      DATE_SUB(CURDATE(), INTERVAL seq.n DAY)
    ) + (8 + MOD(seq.n, 10)) * 3600
  ) * 1000 AS start_time,
  (
    UNIX_TIMESTAMP(
      DATE_SUB(CURDATE(), INTERVAL seq.n DAY)
    ) + (8 + MOD(seq.n, 10) + 1 + MOD(seq.n, 6)) * 3600
  ) * 1000 AS end_time,
  CASE MOD(seq.n, 8)
    WHEN 0 THEN 'SN-A1001'
    WHEN 1 THEN 'SN-A1002'
    WHEN 2 THEN 'SN-A1003'
    WHEN 3 THEN 'SN-A1005'
    WHEN 4 THEN 'SN-B2001'
    WHEN 5 THEN 'SN-B2002'
    WHEN 6 THEN 'SN-B2006'
    ELSE 'SN-B2009'
  END AS lease,
  (6 + MOD(seq.n, 9)) * (1 + MOD(seq.n, 6)) AS price
FROM (
  SELECT 0 AS n UNION ALL SELECT 1 UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4
  UNION ALL SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9
  UNION ALL SELECT 10 UNION ALL SELECT 11 UNION ALL SELECT 12 UNION ALL SELECT 13 UNION ALL SELECT 14
  UNION ALL SELECT 15 UNION ALL SELECT 16 UNION ALL SELECT 17 UNION ALL SELECT 18 UNION ALL SELECT 19
  UNION ALL SELECT 20 UNION ALL SELECT 21 UNION ALL SELECT 22 UNION ALL SELECT 23 UNION ALL SELECT 24
  UNION ALL SELECT 25 UNION ALL SELECT 26 UNION ALL SELECT 27 UNION ALL SELECT 28 UNION ALL SELECT 29
) seq;

SET FOREIGN_KEY_CHECKS = 1;

-- =========================================================
-- 9. 导入后快速校验
-- =========================================================
SELECT 'done' AS status,
       (SELECT COUNT(*) FROM `user`)          AS user_count,
       (SELECT COUNT(*) FROM `lease`)         AS lease_count,
       (SELECT COUNT(*) FROM `green_power`)   AS cert_count,
       (SELECT COUNT(*) FROM `green_owner`)   AS owner_count,
       (SELECT COUNT(*) FROM `use`)           AS active_order_count,
       (SELECT COUNT(*) FROM `trade_history`) AS history_order_count;

-- 供应商 bytes32 登录参考（前端可直接粘贴）
-- AAA: 0x000000000000000000000000d42569155a46df2d60dae0d8c7a07541ac0c1646
-- BBB: 0x00000000000000000000000038d9e21a553952a5bf9dd46c3f002a65bae94d10
