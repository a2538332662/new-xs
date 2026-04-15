-- Indexes for common access patterns
CREATE INDEX idx_orders_user_created ON orders (user_id, created_at);
CREATE INDEX idx_orders_status_shipping ON orders (status, shipping_status, updated_at);

CREATE INDEX idx_payments_order_user_channel ON payments (order_id, user_id, channel);

-- Lightweight state validation (MySQL 8+ enforces CHECK)
ALTER TABLE orders
  ADD CONSTRAINT chk_orders_status
    CHECK (status IN ('PENDING_PAY','PAID','CANCELLED')),
  ADD CONSTRAINT chk_orders_shipping_status
    CHECK (shipping_status IN ('NONE','PENDING_SHIP','SHIPPED','DELIVERED'));

ALTER TABLE payments
  ADD CONSTRAINT chk_payments_status
    CHECK (status IN ('CREATED','PAID'));
