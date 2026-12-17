-- 登录会话由 Redis 改存 MySQL：微信云托管不提供 Redis，会话是 Redis 的唯一用途。
-- 只存令牌的 SHA-256 摘要，库数据泄露也无法还原可用令牌；到期由查询条件判定失效，过期行在该用户下次登录时清理。

CREATE TABLE user_session (
  id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  token_hash CHAR(64)        NOT NULL COMMENT '会话令牌的 SHA-256 摘要（小写十六进制），不存令牌原文',
  user_id    BIGINT UNSIGNED NOT NULL COMMENT '用户 id',
  expires_at DATETIME(3)     NOT NULL COMMENT '过期时刻，到期后令牌失效',
  created_at DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  updated_at DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_session_token_hash (token_hash),
  KEY idx_user_session_user_id (user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '登录会话';
