ALTER TABLE user_account_capability
  ADD COLUMN chat_model VARCHAR(255) NULL COMMENT '对话模型，空则业务侧可等同 llm_model' AFTER llm_model,
  ADD COLUMN image_model VARCHAR(255) NULL COMMENT '图像理解模型' AFTER chat_model,
  ADD COLUMN image_generation_model VARCHAR(255) NULL COMMENT '文生图/图生图' AFTER image_model,
  ADD COLUMN video_generation_model VARCHAR(255) NULL COMMENT '文生视频/图生视频' AFTER image_generation_model,
  ADD COLUMN provider_api_type VARCHAR(64) NULL COMMENT '如 openai-completions、anthropic-messages' AFTER provider_base_url;
