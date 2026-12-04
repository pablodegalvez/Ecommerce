-- Hardening de esquema: restricciones e índices para consultas reales.

ALTER TABLE product
    ADD CONSTRAINT ck_product_price_non_negative CHECK (price >= 0),
    ADD CONSTRAINT ck_product_stock_non_negative CHECK (stock >= 0);

CREATE INDEX idx_product_active ON product (active);
CREATE INDEX idx_product_active_price ON product (active, price);
CREATE INDEX idx_product_category_category_id ON product_category (category_id);

-- Email único sin distinguir mayúsculas/minúsculas.
CREATE UNIQUE INDEX ux_users_email_lower ON users (LOWER(email));