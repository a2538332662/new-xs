ALTER TABLE orders
  ADD COLUMN shipping_status VARCHAR(32) NOT NULL DEFAULT 'NONE',
  ADD COLUMN carrier VARCHAR(64) NULL,
  ADD COLUMN tracking_no VARCHAR(128) NULL,
  ADD COLUMN shipped_at TIMESTAMP(3) NULL,
  ADD COLUMN delivered_at TIMESTAMP(3) NULL;

UPDATE orders SET shipping_status = 'PENDING_SHIP' WHERE status = 'PAID' AND shipping_status = 'NONE';
