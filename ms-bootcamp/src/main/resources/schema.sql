CREATE TABLE IF NOT EXISTS bootcamps (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  nombre VARCHAR(50) NOT NULL,
  descripcion VARCHAR(90) NOT NULL,
  fecha_lanzamiento DATE NOT NULL,
  duracion_semanas INT NOT NULL
);

-- capacidad_id no tiene FK porque las capacidades viven en la base de ms-capacidad
CREATE TABLE IF NOT EXISTS bootcamp_capacidad (
  bootcamp_id BIGINT NOT NULL,
  capacidad_id BIGINT NOT NULL,
  PRIMARY KEY (bootcamp_id, capacidad_id),
  CONSTRAINT fk_bootcamp_capacidad_bootcamp FOREIGN KEY (bootcamp_id) REFERENCES bootcamps(id)
);
