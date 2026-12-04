-- 给已有库增量添加碳积分字段（可重复执行）
USE `lease_rental`;

SET @ddl = (
  SELECT IF(
    EXISTS(
      SELECT 1 FROM information_schema.COLUMNS
      WHERE TABLE_SCHEMA = DATABASE()
        AND TABLE_NAME = 'user'
        AND COLUMN_NAME = 'carbon_points'
    ),
    'SELECT 1',
    'ALTER TABLE `user` ADD COLUMN `carbon_points` INT NOT NULL DEFAULT 0 AFTER `money`'
  )
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = (
  SELECT IF(
    EXISTS(
      SELECT 1 FROM information_schema.COLUMNS
      WHERE TABLE_SCHEMA = DATABASE()
        AND TABLE_NAME = 'user'
        AND COLUMN_NAME = 'last_carbon_award_points'
    ),
    'SELECT 1',
    'ALTER TABLE `user` ADD COLUMN `last_carbon_award_points` INT NOT NULL DEFAULT 0 AFTER `carbon_points`'
  )
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = (
  SELECT IF(
    EXISTS(
      SELECT 1 FROM information_schema.COLUMNS
      WHERE TABLE_SCHEMA = DATABASE()
        AND TABLE_NAME = 'user'
        AND COLUMN_NAME = 'last_carbon_award_at'
    ),
    'SELECT 1',
    'ALTER TABLE `user` ADD COLUMN `last_carbon_award_at` BIGINT NULL AFTER `last_carbon_award_points`'
  )
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
