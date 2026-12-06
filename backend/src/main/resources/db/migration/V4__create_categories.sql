CREATE TABLE categories (
    id   BIGINT      NOT NULL AUTO_INCREMENT,
    name VARCHAR(50) NOT NULL,
    type VARCHAR(10) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_categories_name_type UNIQUE (name, type),
    CONSTRAINT ck_categories_type CHECK (type IN ('INCOME', 'EXPENSE'))
);

-- Default categories (spec 005). There is no screen to manage them.
INSERT INTO categories (name, type) VALUES
    ('Salario', 'INCOME'),
    ('Negocios', 'INCOME'),
    ('Otros ingresos', 'INCOME'),
    ('Alimentación', 'EXPENSE'),
    ('Transporte', 'EXPENSE'),
    ('Vivienda', 'EXPENSE'),
    ('Servicios', 'EXPENSE'),
    ('Entretenimiento', 'EXPENSE'),
    ('Salud', 'EXPENSE'),
    ('Otros gastos', 'EXPENSE');
