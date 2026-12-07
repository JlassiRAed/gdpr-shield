-- Fictitious data, in clear as a legacy application left it.
INSERT INTO customer (id, email) SELECT 1, 'jane@example.com' WHERE NOT EXISTS (SELECT 1 FROM customer WHERE id = 1);
INSERT INTO customer (id, email) SELECT 2, 'john@example.com' WHERE NOT EXISTS (SELECT 1 FROM customer WHERE id = 2);
