-- ============================================================
-- SmartPort — esquema inicial
-- ============================================================

-- ── Enums ─────────────────────────────────────────────────────

CREATE TYPE rol AS ENUM ('OPERARIO', 'SUPERVISOR', 'ADMIN');
CREATE TYPE estado_buque AS ENUM ('OPERATIVO', 'MANTENIMIENTO', 'INACTIVO');
CREATE TYPE tipo_mano AS ENUM ('PALA', 'GRUA');
CREATE TYPE severidad_dano AS ENUM ('LEVE', 'MODERADO', 'GRAVE');
CREATE TYPE estado_dano AS ENUM ('ABIERTO', 'RESUELTO');
CREATE TYPE tipo_camion AS ENUM ('GRANELES', 'CISTERNA', 'PORTACONTENEDOR');
CREATE TYPE estado_camion AS ENUM (
  'ENTRANDO', 'EN_CURSO', 'BASCULANDO', 'CARGANDO',
  'ESPERANDO_PALA', 'EN_ESPERA', 'FINALIZADO', 'REVISAR'
);
CREATE TYPE severidad_alarma AS ENUM ('BAJA', 'MEDIA', 'ALTA', 'CRITICA');
CREATE TYPE tipo_alarma AS ENUM ('CAMION_TIEMPO', 'MAQUINARIA', 'STOCK_MINIMO', 'SISTEMA');

-- ── Función auxiliar: equivalente a @UpdateTimestamp / Prisma @updatedAt ──

CREATE FUNCTION set_actualizada_en() RETURNS TRIGGER AS $$
BEGIN
  NEW.actualizada_en = now();
  RETURN NEW;
END;
$$ LANGUAGE plpgsql;

-- ── 1. usuario ────────────────────────────────────────────────

CREATE TABLE usuario (
  id            BIGSERIAL PRIMARY KEY,
  email         VARCHAR(255) NOT NULL UNIQUE,
  nombre        VARCHAR(255) NOT NULL,
  password_hash VARCHAR(255) NOT NULL,
  rol           rol NOT NULL DEFAULT 'OPERARIO',
  activo        BOOLEAN NOT NULL DEFAULT TRUE,
  creado_en     TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- ── 2. buque ──────────────────────────────────────────────────

CREATE TABLE buque (
  id               BIGSERIAL PRIMARY KEY,
  nombre           VARCHAR(255) NOT NULL,
  imo              VARCHAR(20) UNIQUE,
  bandera          VARCHAR(100),
  eslora           DOUBLE PRECISION,
  manga            DOUBLE PRECISION,
  calado           DOUBLE PRECISION,
  tipo_carga       VARCHAR(255),
  estado           estado_buque NOT NULL DEFAULT 'OPERATIVO',
  jornadas_diarias INTEGER NOT NULL DEFAULT 4,
  eta_inicio       TIMESTAMPTZ,
  eta_fin          TIMESTAMPTZ,
  muelle           VARCHAR(50),
  creado_en        TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- ── 3. descarga_jornada — avance real vs objetivo por jornada ──

CREATE TABLE descarga_jornada (
  id           BIGSERIAL PRIMARY KEY,
  buque_id     BIGINT NOT NULL REFERENCES buque(id) ON DELETE CASCADE,
  jornada      INTEGER NOT NULL,
  fecha        DATE NOT NULL,
  objetivo_ton DOUBLE PRECISION,
  real_ton     DOUBLE PRECISION,
  CONSTRAINT uq_descarga_jornada UNIQUE (buque_id, fecha, jornada)
);
CREATE INDEX idx_descarga_jornada_buque ON descarga_jornada(buque_id);

-- ── 4. mano_jornada ───────────────────────────────────────────

CREATE TABLE mano_jornada (
  id       BIGSERIAL PRIMARY KEY,
  buque_id BIGINT NOT NULL REFERENCES buque(id) ON DELETE CASCADE,
  jornada  INTEGER NOT NULL,
  tipo     tipo_mano NOT NULL,
  cantidad INTEGER NOT NULL DEFAULT 0,
  fecha    TIMESTAMPTZ NOT NULL DEFAULT now(),
  CONSTRAINT uq_mano_jornada UNIQUE (buque_id, jornada, tipo)
);
CREATE INDEX idx_mano_jornada_buque ON mano_jornada(buque_id);

-- ── 5. material — catálogo único, referenciado por stocks y estancias ──

CREATE TABLE material (
  id           BIGSERIAL PRIMARY KEY,
  nombre       VARCHAR(255) NOT NULL UNIQUE,
  unidad       VARCHAR(20) NOT NULL DEFAULT 'ud',
  stock_minimo DOUBLE PRECISION,
  creado_en    TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- ── 6. almacen ────────────────────────────────────────────────

CREATE TABLE almacen (
  id        BIGSERIAL PRIMARY KEY,
  nombre    VARCHAR(255) NOT NULL,
  tipo      VARCHAR(100) NOT NULL,
  ubicacion VARCHAR(255),
  creado_en TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- ── 7. almacen_stock ──────────────────────────────────────────

CREATE TABLE almacen_stock (
  id          BIGSERIAL PRIMARY KEY,
  almacen_id  BIGINT NOT NULL REFERENCES almacen(id) ON DELETE CASCADE,
  material_id BIGINT NOT NULL REFERENCES material(id) ON DELETE RESTRICT,
  cantidad    DOUBLE PRECISION NOT NULL DEFAULT 0,
  minimo      DOUBLE PRECISION,
  CONSTRAINT uq_almacen_stock UNIQUE (almacen_id, material_id)
);
CREATE INDEX idx_almacen_stock_almacen  ON almacen_stock(almacen_id);
CREATE INDEX idx_almacen_stock_material ON almacen_stock(material_id);

-- ── 8. campa ──────────────────────────────────────────────────

CREATE TABLE campa (
  id        BIGSERIAL PRIMARY KEY,
  nombre    VARCHAR(255) NOT NULL,
  zona      VARCHAR(100),
  capacidad INTEGER,
  creado_en TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- ── 9. campa_stock ────────────────────────────────────────────

CREATE TABLE campa_stock (
  id          BIGSERIAL PRIMARY KEY,
  campa_id    BIGINT NOT NULL REFERENCES campa(id) ON DELETE CASCADE,
  material_id BIGINT NOT NULL REFERENCES material(id) ON DELETE RESTRICT,
  cantidad    DOUBLE PRECISION NOT NULL DEFAULT 0,
  CONSTRAINT uq_campa_stock UNIQUE (campa_id, material_id)
);
CREATE INDEX idx_campa_stock_campa    ON campa_stock(campa_id);
CREATE INDEX idx_campa_stock_material ON campa_stock(material_id);

-- ── 10. estancia — paso de un camión por la terminal ─────────

CREATE TABLE estancia (
  id           BIGSERIAL PRIMARY KEY,
  matricula    VARCHAR(20) NOT NULL,
  material_id  BIGINT REFERENCES material(id) ON DELETE SET NULL,
  cliente      VARCHAR(255),
  tipo         tipo_camion NOT NULL DEFAULT 'GRANELES',
  acceso       VARCHAR(50),
  bascula      VARCHAR(50),
  almacen      VARCHAR(255),
  peso_entrada DOUBLE PRECISION,
  peso_salida  DOUBLE PRECISION,
  estado       estado_camion NOT NULL DEFAULT 'ENTRANDO',
  entrada_en   TIMESTAMPTZ NOT NULL DEFAULT now(),
  salida_en    TIMESTAMPTZ
);
CREATE INDEX idx_estancia_material ON estancia(material_id);
CREATE INDEX idx_estancia_estado   ON estancia(estado);

-- ── 11. maquinaria ────────────────────────────────────────────

CREATE TABLE maquinaria (
  id              BIGSERIAL PRIMARY KEY,
  buque_id        BIGINT REFERENCES buque(id) ON DELETE SET NULL,
  codigo          VARCHAR(50) NOT NULL UNIQUE,
  nombre          VARCHAR(255) NOT NULL,
  tipo            VARCHAR(100) NOT NULL,
  ubicacion       VARCHAR(255),
  fabricante      VARCHAR(255),
  modelo          VARCHAR(255),
  anio_fab        INTEGER,
  horometro       DOUBLE PRECISION NOT NULL DEFAULT 0,
  ultima_revision TIMESTAMPTZ,
  creado_en       TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_maquinaria_buque ON maquinaria(buque_id);

-- ── 12. intervencion ──────────────────────────────────────────

CREATE TABLE intervencion (
  id            BIGSERIAL PRIMARY KEY,
  maquinaria_id BIGINT NOT NULL REFERENCES maquinaria(id) ON DELETE RESTRICT,
  usuario_id    BIGINT NOT NULL REFERENCES usuario(id) ON DELETE RESTRICT,
  tipo          VARCHAR(50) NOT NULL,
  descripcion   TEXT,
  hora_inicio   VARCHAR(5),
  hora_fin      VARCHAR(5),
  duracion_min  INTEGER,
  horas_maq     DOUBLE PRECISION,
  fecha         TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_intervencion_maquinaria ON intervencion(maquinaria_id);
CREATE INDEX idx_intervencion_usuario    ON intervencion(usuario_id);

-- ── 13. inspeccion ────────────────────────────────────────────

CREATE TABLE inspeccion (
  id         BIGSERIAL PRIMARY KEY,
  buque_id   BIGINT NOT NULL REFERENCES buque(id) ON DELETE RESTRICT,
  usuario_id BIGINT NOT NULL REFERENCES usuario(id) ON DELETE RESTRICT,
  titulo     VARCHAR(255),
  fecha      TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_inspeccion_buque   ON inspeccion(buque_id);
CREATE INDEX idx_inspeccion_usuario ON inspeccion(usuario_id);

-- ── 14. inspeccion_zona ───────────────────────────────────────

CREATE TABLE inspeccion_zona (
  id            BIGSERIAL PRIMARY KEY,
  inspeccion_id BIGINT NOT NULL REFERENCES inspeccion(id) ON DELETE CASCADE,
  maquinaria_id BIGINT REFERENCES maquinaria(id) ON DELETE SET NULL,
  zona          VARCHAR(255) NOT NULL,
  partes        TEXT[] NOT NULL DEFAULT '{}',
  severidad     severidad_dano NOT NULL,
  estado        estado_dano NOT NULL DEFAULT 'ABIERTO',
  hora          VARCHAR(5),
  notas         TEXT
);
CREATE INDEX idx_inspeccion_zona_inspeccion ON inspeccion_zona(inspeccion_id);
CREATE INDEX idx_inspeccion_zona_maquinaria ON inspeccion_zona(maquinaria_id);

-- ── 15. resolucion — 1:1 con inspeccion_zona ──────────────────

CREATE TABLE resolucion (
  id         BIGSERIAL PRIMARY KEY,
  zona_id    BIGINT NOT NULL UNIQUE REFERENCES inspeccion_zona(id) ON DELETE CASCADE,
  usuario_id BIGINT REFERENCES usuario(id) ON DELETE SET NULL,
  tecnico    VARCHAR(255) NOT NULL,
  fecha      TIMESTAMPTZ NOT NULL,
  notas      TEXT
);
CREATE INDEX idx_resolucion_usuario ON resolucion(usuario_id);

-- ── 16. alarma ────────────────────────────────────────────────

CREATE TABLE alarma (
  id             BIGSERIAL PRIMARY KEY,
  clave          VARCHAR(100) UNIQUE,
  tipo           tipo_alarma NOT NULL,
  severidad      severidad_alarma NOT NULL,
  titulo         VARCHAR(255) NOT NULL,
  descripcion    TEXT,
  origen         VARCHAR(100),
  estancia_id    BIGINT REFERENCES estancia(id) ON DELETE SET NULL,
  maquinaria_id  BIGINT REFERENCES maquinaria(id) ON DELETE SET NULL,
  reconocida     BOOLEAN NOT NULL DEFAULT FALSE,
  resuelta       BOOLEAN NOT NULL DEFAULT FALSE,
  creado_en      TIMESTAMPTZ NOT NULL DEFAULT now(),
  actualizada_en TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_alarma_estancia   ON alarma(estancia_id);
CREATE INDEX idx_alarma_maquinaria ON alarma(maquinaria_id);
CREATE INDEX idx_alarma_resuelta   ON alarma(resuelta);

CREATE TRIGGER trg_alarma_actualizada_en
  BEFORE UPDATE ON alarma
  FOR EACH ROW
  EXECUTE FUNCTION set_actualizada_en();
