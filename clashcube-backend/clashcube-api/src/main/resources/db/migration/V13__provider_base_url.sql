ALTER TABLE user_account_capability
  ADD COLUMN provider_base_url VARCHAR(512) NULL COMMENT 'OpenAI 兼容 API 根路径，如 Moonshot' AFTER llm_model;
