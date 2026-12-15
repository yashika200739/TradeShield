-- Seeds only the seven approved demo products and their demo batches.
-- Safe to rerun: matching product names and batch codes are left untouched.
-- No users, passwords, orders, or other personal data are inserted.
USE tradeshield_db;

START TRANSACTION;

INSERT INTO products (name, category, price)
SELECT seed.name, seed.category, seed.price
FROM (
    SELECT 'Laptop' AS name, 'Electronics' AS category, 45000.00 AS price
    UNION ALL SELECT 'Headphones', 'Electronics', 1500.00
    UNION ALL SELECT 'Notebook', 'Stationery', 80.00
    UNION ALL SELECT 'Wireless Mouse', 'Electronics', 899.00
    UNION ALL SELECT 'Mechanical Keyboard', 'Electronics', 3499.00
    UNION ALL SELECT 'USB-C Hub', 'Electronics', 2499.00
    UNION ALL SELECT 'Webcam', 'Electronics', 2299.00
) AS seed
LEFT JOIN products AS existing ON existing.name = seed.name
WHERE existing.id IS NULL;

INSERT INTO batches (product_id, code, quantity, recalled, expiry_date)
SELECT product_rows.id, seed.code, seed.quantity, seed.recalled, seed.expiry_date
FROM (
    SELECT 'Laptop' AS name, 'LAP-A' AS code, 10 AS quantity, 0 AS recalled, '2030-12-31' AS expiry_date
    UNION ALL SELECT 'Laptop', 'LAP-B', 8, 0, '2030-12-31'
    UNION ALL SELECT 'Headphones', 'HEAD-A', 20, 0, '2030-12-31'
    UNION ALL SELECT 'Notebook', 'NOTE-A', 50, 0, '2030-12-31'
    UNION ALL SELECT 'Wireless Mouse', 'MOUSE-A', 35, 0, '2030-12-31'
    UNION ALL SELECT 'Mechanical Keyboard', 'KEY-A', 20, 0, '2030-12-31'
    UNION ALL SELECT 'USB-C Hub', 'HUB-A', 18, 0, '2030-12-31'
    UNION ALL SELECT 'Webcam', 'WEBCAM-A', 15, 0, '2030-12-31'
) AS seed
JOIN (
    SELECT name, MIN(id) AS id
    FROM products
    GROUP BY name
) AS product_rows ON product_rows.name = seed.name
LEFT JOIN batches AS existing ON existing.code = seed.code
WHERE existing.id IS NULL;

COMMIT;
