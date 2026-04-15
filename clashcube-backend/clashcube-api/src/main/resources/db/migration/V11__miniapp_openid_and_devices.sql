-- 小程序：按 openId 建号（email/password 可空）；用户设备绑定表
ALTER TABLE users
  MODIFY COLUMN email VARCHAR(255) NULL,
  MODIFY COLUMN password_hash VARCHAR(100) NULL;

ALTER TABLE users
  ADD COLUMN openid VARCHAR(128) NULL,
  ADD COLUMN nickname VARCHAR(255) NULL,
  ADD COLUMN avatar_url VARCHAR(512) NULL;

CREATE UNIQUE INDEX uk_users_openid ON users (openid);

CREATE TABLE IF NOT EXISTS user_devices (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  user_id BIGINT UNSIGNED NOT NULL,
  device_uuid VARCHAR(128) NOT NULL,
  device_name VARCHAR(255) NULL,
  status VARCHAR(32) NOT NULL DEFAULT 'OFFLINE',
  activated TINYINT NOT NULL DEFAULT 0,
  last_online_time TIMESTAMP(3) NULL,
  last_offline_time TIMESTAMP(3) NULL,
  daemon_version VARCHAR(64) NULL,
  created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_device (user_id, device_uuid),
  CONSTRAINT fk_user_devices_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
