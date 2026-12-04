-- Datos de prueba solo para el perfil dev.
-- Es una migración repetible e idempotente: se puede ejecutar varias veces sin duplicar datos.

INSERT INTO category (name)
VALUES ('Electronics'), ('Books')
    ON CONFLICT (name) DO NOTHING;

INSERT INTO product (name, description, price, stock, active)
VALUES
    ('Smartphone', 'Latest generation mobile phone', 699.99, 50, TRUE),
    ('Java Programming Book', 'Learn Spring Boot from scratch', 45.50, 120, TRUE)
    ON CONFLICT (name) DO NOTHING;

INSERT INTO product_category (product_id, category_id)
SELECT p.id, c.id
FROM product p, category c
WHERE p.name = 'Smartphone' AND c.name = 'Electronics'
    ON CONFLICT DO NOTHING;

INSERT INTO product_category (product_id, category_id)
SELECT p.id, c.id
FROM product p, category c
WHERE p.name = 'Java Programming Book' AND c.name = 'Books'
    ON CONFLICT DO NOTHING;