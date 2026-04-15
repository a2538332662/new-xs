INSERT INTO skus (sku_code, name, color, storage, price_cents, currency, active)
VALUES
  ('clashcube-spacegray-512', 'ClashCube', 'spacegray', '512', 249900, 'CNY', 1),
  ('clashcube-silver-512',    'ClashCube', 'silver',    '512', 249900, 'CNY', 1),
  ('clashcube-spacegray-1tb', 'ClashCube', 'spacegray', '1tb', 329900, 'CNY', 1),
  ('clashcube-silver-1tb',    'ClashCube', 'silver',    '1tb', 329900, 'CNY', 1)
ON DUPLICATE KEY UPDATE
  name = VALUES(name),
  color = VALUES(color),
  storage = VALUES(storage),
  price_cents = VALUES(price_cents),
  currency = VALUES(currency),
  active = VALUES(active);

