CREATE TABLE IF NOT EXISTS user_account_capability (
  user_id BIGINT UNSIGNED NOT NULL,
  capability_status VARCHAR(32) NOT NULL DEFAULT 'NO_KEY',
  chat_enabled TINYINT NOT NULL DEFAULT 0,
  api_key_masked VARCHAR(255) NULL,
  gateway_token_masked VARCHAR(32) NULL,
  llm_model VARCHAR(255) NULL,
  provider_api_key_env VARCHAR(255) NULL,
  provider_api_key_masked VARCHAR(255) NULL,
  config_version INT NULL,
  last_activated_time TIMESTAMP(3) NULL,
  updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (user_id),
  CONSTRAINT fk_user_account_capability_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
