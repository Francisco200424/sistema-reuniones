-- ====================================================================
-- 1. LIMPIEZA DE TABLAS PREVIAS
-- ====================================================================
DROP TABLE IF EXISTS evaluacion CASCADE;
DROP TABLE IF EXISTS reunion CASCADE;
DROP TABLE IF EXISTS solicitud_reunion CASCADE;
DROP TABLE IF EXISTS disponibilidad CASCADE;
DROP TABLE IF EXISTS asignatura CASCADE;
DROP TABLE IF EXISTS usuario CASCADE;

-- ====================================================================
-- 2. CREACIÓN DE TABLAS
-- ====================================================================

CREATE TABLE usuario (
                         id SERIAL PRIMARY KEY,
                         nombre VARCHAR(100) NOT NULL,
                         correo VARCHAR(100) UNIQUE NOT NULL,
                         password VARCHAR(255) NOT NULL,
                         rol VARCHAR(20) NOT NULL -- 'ADMIN', 'MAESTRO', 'ALUMNO'
);

CREATE TABLE asignatura (
                            id SERIAL PRIMARY KEY,
                            nombre VARCHAR(100) NOT NULL,
                            codigo VARCHAR(20) UNIQUE NOT NULL
);

CREATE TABLE disponibilidad (
                                id SERIAL PRIMARY KEY,
                                maestro_id INT NOT NULL REFERENCES usuario(id) ON DELETE CASCADE,
                                dia_semana VARCHAR(15) NOT NULL, -- 'Lunes', 'Martes', 'Miércoles', 'Jueves', 'Viernes'
                                hora_inicio TIME NOT NULL,
                                hora_fin TIME NOT NULL
);

CREATE TABLE solicitud_reunion (
                                   id SERIAL PRIMARY KEY,
                                   alumno_id INT NOT NULL REFERENCES usuario(id) ON DELETE CASCADE,
                                   maestro_id INT NOT NULL REFERENCES usuario(id) ON DELETE CASCADE,
                                   asignatura_id INT NOT NULL REFERENCES asignatura(id) ON DELETE CASCADE,
                                   fecha_propuesta TIMESTAMP NOT NULL,
                                   motivo TEXT NOT NULL,
                                   estado VARCHAR(20) DEFAULT 'PENDIENTE' -- 'PENDIENTE', 'APROBADA', 'RECHAZADA'
);

CREATE TABLE reunion (
                         id SERIAL PRIMARY KEY,
                         solicitud_id INT NOT NULL UNIQUE REFERENCES solicitud_reunion(id) ON DELETE CASCADE,
                         fecha_hora TIMESTAMP NOT NULL,
                         enlaceoaula VARCHAR(255) NOT NULL,
                         estado VARCHAR(20) DEFAULT 'PROGRAMADA' -- 'PROGRAMADA', 'CONCLUIDA', 'CANCELADA'
);

CREATE TABLE evaluacion (
                            id SERIAL PRIMARY KEY,
                            reunion_id INT NOT NULL UNIQUE REFERENCES reunion(id) ON DELETE CASCADE,
                            evaluador_id INT NOT NULL REFERENCES usuario(id) ON DELETE CASCADE,
                            puntuacion INT NOT NULL CHECK (puntuacion BETWEEN 1 AND 5),
                            comentario TEXT
);

-- ====================================================================
-- 3. INSERCIÓN DE DATOS DE PRUEBA (Contraseña: password123)
-- ====================================================================

INSERT INTO usuario (nombre, correo, password, rol) VALUES
                                                        ('Admin General', 'admin@univ.edu', '$2a$10$X8O6gH/9eorK5vDqM7fWb.rD2EHeH5Ie7g9jbySFlb5E8aGf3p7X.', 'ADMIN'),
                                                        ('Dr. Carlos Maestro', 'carlos@univ.edu', '$2a$10$X8O6gH/9eorK5vDqM7fWb.rD2EHeH5Ie7g9jbySFlb5E8aGf3p7X.', 'MAESTRO'),
                                                        ('Dra. Maria Docente', 'maria@univ.edu', '$2a$10$X8O6gH/9eorK5vDqM7fWb.rD2EHeH5Ie7g9jbySFlb5E8aGf3p7X.', 'MAESTRO'),
                                                        ('Juan Alumno', 'juan@estudiante.edu', '$2a$10$X8O6gH/9eorK5vDqM7fWb.rD2EHeH5Ie7g9jbySFlb5E8aGf3p7X.', 'ALUMNO');

INSERT INTO asignatura (nombre, codigo) VALUES
                                            ('Análisis y Diseño Orientado a Objetos', 'ADOO-101'),
                                            ('Base de Datos II', 'BD2-202'),
                                            ('Programación Web Avanzada', 'PWA-301');

INSERT INTO disponibilidad (maestro_id, dia_semana, hora_inicio, hora_fin) VALUES
                                                                               (2, 'Lunes', '09:00:00', '12:00:00'),
                                                                               (2, 'Miércoles', '14:00:00', '16:00:00');