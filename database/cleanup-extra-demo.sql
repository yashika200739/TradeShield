-- Remove only the eight products from the previous expanded demo seed.
-- Demo batches linked to order history are preserved; their products are
-- preserved as well so existing orders remain valid.
USE tradeshield_db;

START TRANSACTION;

DROP TEMPORARY TABLE IF EXISTS cleanup_demo_batch_ids;
DROP TEMPORARY TABLE IF EXISTS cleanup_demo_product_ids;

CREATE TEMPORARY TABLE cleanup_demo_product_ids (
    id INT NOT NULL PRIMARY KEY
);

INSERT INTO cleanup_demo_product_ids (id)
SELECT id
FROM products
WHERE (name = 'Power Bank' AND category = 'Electronics' AND price = 1799.00)
   OR (name = 'A4 Paper Ream' AND category = 'Stationery' AND price = 349.00)
   OR (name = 'Ballpoint Pens Pack' AND category = 'Stationery' AND price = 120.00)
   OR (name = 'Sticky Notes Set' AND category = 'Stationery' AND price = 99.00)
   OR (name = 'Desk Organizer' AND category = 'Office Supplies' AND price = 599.00)
   OR (name = 'Office Chair' AND category = 'Office Supplies' AND price = 7499.00)
   OR (name = 'Monitor Stand' AND category = 'Office Supplies' AND price = 1299.00)
   OR (name = 'Laptop Sleeve' AND category = 'Accessories' AND price = 799.00);

CREATE TEMPORARY TABLE cleanup_demo_batch_ids (
    id INT NOT NULL PRIMARY KEY
);

INSERT INTO cleanup_demo_batch_ids (id)
SELECT b.id
FROM batches AS b
JOIN cleanup_demo_product_ids AS p ON p.id = b.product_id
WHERE b.code IN ('POWER-A', 'PAPER-A', 'PEN-A', 'STICKY-A',
                 'DESK-A', 'CHAIR-A', 'STAND-A', 'SLEEVE-A')
  AND NOT EXISTS (
      SELECT 1 FROM order_items AS oi WHERE oi.batch_id = b.id
  );

-- Both DELETE statements constrain the target table's primary key `id`.
DELETE FROM batches
WHERE id IN (SELECT id FROM cleanup_demo_batch_ids);

DELETE FROM products
WHERE id IN (SELECT id FROM cleanup_demo_product_ids)
  AND NOT EXISTS (
      SELECT 1 FROM batches AS b WHERE b.product_id = products.id
  );

COMMIT;

DROP TEMPORARY TABLE cleanup_demo_batch_ids;
DROP TEMPORARY TABLE cleanup_demo_product_ids;
