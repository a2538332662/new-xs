ALTER TABLE orders
  ADD COLUMN user_id BIGINT UNSIGNED NULL AFTER id,
  ADD KEY idx_orders_user_id (user_id),
  ADD CONSTRAINT fk_orders_user FOREIGN KEY (user_id) REFERENCES users(id);

ALTER TABLE payments
  ADD COLUMN user_id BIGINT UNSIGNED NULL AFTER id,
  ADD KEY idx_payments_user_id (user_id),
  ADD CONSTRAINT fk_payments_user FOREIGN KEY (user_id) REFERENCES users(id);

