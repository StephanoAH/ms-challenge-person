-- HU 9: Mostrar el bootcamp con mayor cantidad de personas
-- Se agrega el correo electrónico único a las personas para incluir nombre y correo
-- en el reporte de inscritos, y se indexa id_bootcamp para agilizar la consulta.

ALTER TABLE persons
    ADD COLUMN email VARCHAR(150) NOT NULL COMMENT 'Correo electrónico único de la persona' AFTER name,
    ADD CONSTRAINT uk_persons_email UNIQUE (email);

ALTER TABLE bootcamp_persons
    ADD INDEX idx_boot_person_bootcamp (id_bootcamp);
