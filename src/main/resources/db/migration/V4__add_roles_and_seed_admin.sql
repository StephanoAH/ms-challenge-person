-- Creación de tabla de roles, relación con persons y seed de usuario ADMIN inicial

CREATE TABLE IF NOT EXISTS roles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(50) NOT NULL COMMENT 'Nombre único del rol (ADMIN, USER)',
    CONSTRAINT uk_roles_name UNIQUE (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT IGNORE INTO roles (name) VALUES ('ADMIN'), ('USER');

ALTER TABLE persons
    ADD COLUMN id_role BIGINT NULL COMMENT 'Rol asignado a la persona';

UPDATE persons
SET id_role = (SELECT id FROM roles WHERE name = 'USER')
WHERE id_role IS NULL;

ALTER TABLE persons
    MODIFY COLUMN id_role BIGINT NOT NULL,
    ADD CONSTRAINT fk_persons_role FOREIGN KEY (id_role) REFERENCES roles (id);

INSERT IGNORE INTO persons (name, email, description, id_role)
VALUES (
    'admin',
    'admin@pragma.com',
    'Administrador del sistema',
    (SELECT id FROM roles WHERE name = 'ADMIN')
);
