-- HU 7: Inscribirme en bootcamps
-- Tabla de inscripciones que relaciona personas con bootcamps.
-- Evita inscripciones duplicadas al mismo bootcamp e indexa por persona para
-- validar el límite máximo de 5 bootcamps simultáneos.

CREATE TABLE IF NOT EXISTS bootcamp_persons (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    id_person BIGINT NOT NULL COMMENT 'Identificador de la persona inscrita',
    id_bootcamp BIGINT NOT NULL COMMENT 'Identificador del bootcamp',
    enrolled_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Fecha y hora de inscripción',
    CONSTRAINT uk_bootcamp_person UNIQUE (id_bootcamp, id_person),
    CONSTRAINT fk_boot_person_person
        FOREIGN KEY (id_person) REFERENCES persons (id)
        ON DELETE CASCADE,
    INDEX idx_boot_person_person (id_person)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
