-- 用户自定义食材：与系统食材同表，owner_user_id 为空的是系统食材（所有用户可见），非空的只有所属用户可见。
-- 自定义食材修改时生成新版本、删除时下架（enabled = FALSE），已记录的餐单仍能按编码找到原来的数据。
ALTER TABLE food
  ADD COLUMN owner_user_id BIGINT UNSIGNED NULL COMMENT '自定义食材的所属用户 id；系统食材为空' AFTER warning,
  ADD KEY idx_food_owner_enabled (owner_user_id, enabled);
