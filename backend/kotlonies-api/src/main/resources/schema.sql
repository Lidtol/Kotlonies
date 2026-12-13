-- Esquema de la base de datos de Kotlonies.
--
-- Spring Boot ejecuta este fichero al arrancar (spring.sql.init.mode=always)
-- y después Hibernate comprueba que las entidades coinciden con las tablas
-- (spring.jpa.hibernate.ddl-auto=validate). Hibernate ya no crea ni modifica
-- tablas: cualquier cambio en el modelo tiene que reflejarse aquí.
--
-- CREATE TABLE IF NOT EXISTS: en una base de datos que ya existe no cambia
-- nada, y en una vacía crea todas las tablas. Los tipos son los mismos que
-- generaba Hibernate con ddl-auto=update, así que las bases de datos creadas
-- antes siguen siendo válidas.

CREATE TABLE IF NOT EXISTS colonies (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    name        VARCHAR(100) NOT NULL,
    description VARCHAR(500),
    location    VARCHAR(200) NOT NULL,
    active      BIT(1)       NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_colonies_name UNIQUE (name)
);

CREATE TABLE IF NOT EXISTS usuarios (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    nombre        VARCHAR(100) NOT NULL,
    email         VARCHAR(200) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    rol           VARCHAR(20)  NOT NULL,
    activo        BIT(1)       NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_usuarios_email UNIQUE (email)
);

CREATE TABLE IF NOT EXISTS cats (
    id           BIGINT        NOT NULL AUTO_INCREMENT,
    name         VARCHAR(100),
    sex          VARCHAR(20),
    birth_date   DATE,
    color        VARCHAR(100),
    status       VARCHAR(30)   NOT NULL,
    neutered     BIT(1),
    identified   BIT(1),
    observations VARCHAR(1000),
    colony_id    BIGINT,
    PRIMARY KEY (id),
    CONSTRAINT fk_cats_colony FOREIGN KEY (colony_id) REFERENCES colonies (id)
);

CREATE TABLE IF NOT EXISTS tareas (
    id          BIGINT        NOT NULL AUTO_INCREMENT,
    titulo      VARCHAR(120)  NOT NULL,
    descripcion VARCHAR(2000),
    tipo        ENUM('ALIMENTACION', 'OTRO', 'REVISION', 'VETERINARIO', 'VISITA') NOT NULL,
    estado      ENUM('COMPLETADA', 'PENDIENTE') NOT NULL,
    fecha_hora  DATETIME(6)   NOT NULL,
    cat_id      BIGINT,
    colony_id   BIGINT,
    PRIMARY KEY (id),
    INDEX idx_tarea_cat (cat_id),
    INDEX idx_tarea_colony (colony_id),
    CONSTRAINT fk_tareas_cat FOREIGN KEY (cat_id) REFERENCES cats (id) ON DELETE SET NULL,
    CONSTRAINT fk_tareas_colony FOREIGN KEY (colony_id) REFERENCES colonies (id) ON DELETE SET NULL
);

CREATE TABLE IF NOT EXISTS incidencias (
    id             BIGINT        NOT NULL AUTO_INCREMENT,
    titulo         VARCHAR(120)  NOT NULL,
    descripcion    VARCHAR(2000) NOT NULL,
    tipo           ENUM('ABANDONO', 'ALIMENTACION', 'OTRO', 'SALUD', 'SEGURIDAD') NOT NULL,
    prioridad      ENUM('ALTA', 'BAJA', 'MEDIA', 'URGENTE') NOT NULL,
    estado         ENUM('ABIERTA', 'CERRADA', 'EN_PROCESO', 'RESUELTA') NOT NULL,
    fecha_creacion DATETIME(6)   NOT NULL,
    cat_id         BIGINT,
    colony_id      BIGINT,
    PRIMARY KEY (id),
    INDEX idx_incidencia_cat (cat_id),
    INDEX idx_incidencia_colony (colony_id),
    INDEX idx_incidencia_estado (estado),
    CONSTRAINT fk_incidencias_cat FOREIGN KEY (cat_id) REFERENCES cats (id) ON DELETE SET NULL,
    CONSTRAINT fk_incidencias_colony FOREIGN KEY (colony_id) REFERENCES colonies (id) ON DELETE SET NULL
);
