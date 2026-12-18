-- Estructura base de personas
-- Tabla principal para almacenar las personas registradas en la plataforma.

CREATE TABLE IF NOT EXISTS persons (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL COMMENT 'Nombre único de la persona',
    description VARCHAR(255) NULL COMMENT 'Descripción o perfil de la persona',
    CONSTRAINT uk_persons_name UNIQUE (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
