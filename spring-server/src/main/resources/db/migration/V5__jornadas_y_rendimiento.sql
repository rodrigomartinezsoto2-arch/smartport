-- V5 — Seguimiento por jornada con cierre manual.
--
-- Cambio de enfoque: NO existe medicion en tiempo real de las toneladas descargadas
-- del buque. El dato real solo se conoce al cerrar la jornada, tecleado por una
-- persona. Todo lo que se muestre durante el turno es objetivo o proyeccion, nunca
-- avance medido.
--
-- De ahi las tres piezas:
--   1. rendimiento_material — cuanto rinde una jornada tipo de cada material, con las
--      manos de referencia con las que se midio. Es la base del objetivo.
--   2. jornada              — la jornada concreta de un buque: que manos lleva, que
--                             objetivo le toca, y (solo al cerrarla) cuanto se hizo.
--   3. buque.fin_previsto / fin_proyectado — la fecha de fin planificada al atracar y
--      la recalculada con el ritmo real segun se van cerrando jornadas.
--
-- `jornada` SUSTITUYE a `descarga_jornada`: era la misma fila (buque+fecha+objetivo+
-- real) sin franja, sin manos y sin cierre. Mantener las dos dejaria dos verdades
-- para "las toneladas reales de la jornada N", asi que se migran las filas y se borra.
-- `mano_jornada` se queda, pero cambia de papel: pasa a ser la PLANTILLA de manos por
-- franja del buque, y cada jornada concreta guarda las que realmente se usaron.

-- ── 1. Tipos ──────────────────────────────────────────────────

-- Las cuatro franjas de 6 h. Con 3 jornadas/dia se usan las tres primeras (06:00–00:00);
-- con 4, tambien MADRUGADA, que cae ya en el dia natural siguiente al de `jornada.fecha`.
CREATE TYPE franja_horaria AS ENUM ('MANANA', 'TARDE', 'NOCHE', 'MADRUGADA');

-- PLANIFICADA: aun no empezada · EN_CURSO: su franja es la de ahora ·
-- CERRADA: alguien ha introducido las toneladas reales. Solo CERRADA aporta ritmo real.
CREATE TYPE estado_jornada AS ENUM ('PLANIFICADA', 'EN_CURSO', 'CERRADA');

-- ── 2. rendimiento_material — base del objetivo ───────────────

CREATE TABLE rendimiento_material (
  id                BIGSERIAL PRIMARY KEY,
  material          VARCHAR(255) NOT NULL UNIQUE,
  t_jornada_base    DOUBLE PRECISION NOT NULL,
  gruas_referencia  INTEGER NOT NULL DEFAULT 0,
  palas_referencia  INTEGER NOT NULL DEFAULT 0,
  n_muestras        INTEGER NOT NULL DEFAULT 0,
  fuente            VARCHAR(20) NOT NULL DEFAULT 'HISTORICO',
  actualizado_en    TIMESTAMPTZ NOT NULL DEFAULT now(),
  CONSTRAINT ck_rend_material_base CHECK (t_jornada_base > 0)
);

COMMENT ON TABLE rendimiento_material IS
  'Rendimiento tipico de una jornada por material. Base del objetivo, escalada despues '
  'por las manos reales de la jornada frente a las de referencia.';
COMMENT ON COLUMN rendimiento_material.t_jornada_base IS
  'Toneladas medias de una jornada de este material trabajada con las manos de referencia.';
COMMENT ON COLUMN rendimiento_material.gruas_referencia IS
  'Gruas con las que se obtuvo t_jornada_base. 0 = el material no usa gruas y la '
  'dimension no escala el objetivo.';
COMMENT ON COLUMN rendimiento_material.palas_referencia IS
  'Palas con las que se obtuvo t_jornada_base. 0 = el material no usa palas.';
COMMENT ON COLUMN rendimiento_material.n_muestras IS
  'Jornadas historicas promediadas. Pocas muestras = base poco fiable.';
COMMENT ON COLUMN rendimiento_material.fuente IS
  'HISTORICO (calculado de jornadas cerradas) o MANUAL (introducido a mano).';

-- Poblado con la media historica por material.
--
-- "Buque cerrado" se traduce aqui como "jornada con toneladas reales anotadas": es el
-- unico historico que existe realmente en la BD. Filtrar por buque.estado dejaria la
-- tabla vacia (todos los buques de demo estan OPERATIVO) y el objetivo no tendria base.
--
-- Las manos se agregan primero por (buque, jornada) para no multiplicar real_ton al
-- unir con las dos filas PALA/GRUA de mano_jornada.
INSERT INTO rendimiento_material (material, t_jornada_base, gruas_referencia, palas_referencia, n_muestras, fuente)
SELECT b.tipo_carga,
       AVG(dj.real_ton),
       GREATEST(ROUND(AVG(COALESCE(m.gruas, 0)))::INTEGER, 0),
       GREATEST(ROUND(AVG(COALESCE(m.palas, 0)))::INTEGER, 0),
       COUNT(*)::INTEGER,
       'HISTORICO'
FROM descarga_jornada dj
JOIN buque b ON b.id = dj.buque_id
LEFT JOIN (
  SELECT buque_id,
         jornada,
         SUM(CASE WHEN tipo = 'PALA' THEN cantidad ELSE 0 END) AS palas,
         SUM(CASE WHEN tipo = 'GRUA' THEN cantidad ELSE 0 END) AS gruas
  FROM mano_jornada
  GROUP BY buque_id, jornada
) m ON m.buque_id = dj.buque_id AND m.jornada = dj.jornada
WHERE dj.real_ton > 0
  AND b.tipo_carga IS NOT NULL
GROUP BY b.tipo_carga
HAVING AVG(dj.real_ton) > 0
ON CONFLICT (material) DO NOTHING;

-- ── 3. buque: inicio de descarga y las dos fechas de fin ──────

ALTER TABLE buque
  ADD COLUMN fecha_inicio_descarga TIMESTAMPTZ,
  ADD COLUMN fin_previsto          TIMESTAMPTZ,
  ADD COLUMN fin_proyectado        TIMESTAMPTZ;

COMMENT ON COLUMN buque.fecha_inicio_descarga IS
  'Momento en que arranca la descarga. Origen del calendario de jornadas.';
COMMENT ON COLUMN buque.fin_previsto IS
  'Fin planificado, FIJADO al dar de alta el buque a partir del objetivo por jornada. '
  'No se recalcula: es la referencia contra la que se mide la desviacion.';
COMMENT ON COLUMN buque.fin_proyectado IS
  'Fin recalculado con el ritmo real cada vez que se cierra una jornada. NULL mientras '
  'no haya ninguna cerrada, porque sin jornadas cerradas no hay ritmo real que proyectar.';

-- jornadas_diarias ya existia y es exactamente el "jornadas_dia (3 o 4)" del enfoque
-- nuevo, asi que se reutiliza en vez de duplicar columna. Solo faltaba acotarla: hasta
-- ahora admitia cualquier entero y el calendario de franjas solo sabe planificar 3 o 4.
UPDATE buque SET jornadas_diarias = 4 WHERE jornadas_diarias NOT IN (3, 4);

ALTER TABLE buque
  ADD CONSTRAINT ck_buque_jornadas_diarias CHECK (jornadas_diarias IN (3, 4));

-- ── 4. jornada — la jornada concreta de un buque ──────────────

CREATE TABLE jornada (
  id              BIGSERIAL PRIMARY KEY,
  buque_id        BIGINT NOT NULL REFERENCES buque(id) ON DELETE CASCADE,
  numero          INTEGER NOT NULL,
  fecha           DATE NOT NULL,
  franja_horaria  franja_horaria NOT NULL,
  palas           INTEGER NOT NULL DEFAULT 0,
  gruas           INTEGER NOT NULL DEFAULT 0,
  objetivo_t      DOUBLE PRECISION,
  real_t          DOUBLE PRECISION,
  estado          estado_jornada NOT NULL DEFAULT 'PLANIFICADA',
  cerrada_por     BIGINT REFERENCES usuario(id) ON DELETE SET NULL,
  cerrada_en      TIMESTAMPTZ,

  -- El numero es el ordinal de la jornada dentro de la descarga del buque (1, 2, 3...),
  -- no el indice de la franja dentro del dia: con 4 jornadas/dia la 5a es el dia siguiente.
  CONSTRAINT uq_jornada_numero UNIQUE (buque_id, numero),
  -- Una sola jornada por buque en una franja concreta de un dia concreto.
  CONSTRAINT uq_jornada_franja UNIQUE (buque_id, fecha, franja_horaria),
  CONSTRAINT ck_jornada_numero  CHECK (numero > 0),
  CONSTRAINT ck_jornada_manos   CHECK (palas >= 0 AND gruas >= 0),
  -- Cerrada exige el dato real; abierta no puede tenerlo. Es la invariante que sostiene
  -- todo el enfoque: el real solo aparece en el cierre.
  CONSTRAINT ck_jornada_cierre  CHECK (
    (estado = 'CERRADA' AND real_t IS NOT NULL AND cerrada_en IS NOT NULL)
    OR (estado <> 'CERRADA' AND real_t IS NULL)
  )
);

CREATE INDEX idx_jornada_buque  ON jornada(buque_id);
CREATE INDEX idx_jornada_estado ON jornada(estado);
CREATE INDEX idx_jornada_fecha  ON jornada(fecha);

COMMENT ON TABLE jornada IS
  'Jornada de descarga de un buque. objetivo_t se calcula al planificarla; real_t solo '
  'existe cuando alguien cierra la jornada introduciendo las toneladas.';
COMMENT ON COLUMN jornada.numero IS
  'Ordinal de la jornada dentro de la descarga del buque (1..N), no el indice de franja.';
COMMENT ON COLUMN jornada.objetivo_t IS
  't_jornada_base(material) escalado por las manos de esta jornada frente a las de referencia.';
COMMENT ON COLUMN jornada.real_t IS
  'Toneladas reales, introducidas a mano al cerrar. NULL mientras la jornada no se cierra.';

-- ── 5. Migracion de descarga_jornada -> jornada ───────────────
--
-- Cada fila antigua era (buque, fecha, jornada 1..4). El indice de jornada se traduce a
-- franja y el numero se reconstruye ordenando por fecha y franja. Las manos salen de la
-- plantilla mano_jornada de esa misma jornada; si no habia, quedan a 0.
INSERT INTO jornada (buque_id, numero, fecha, franja_horaria, palas, gruas, objetivo_t, real_t, estado, cerrada_en)
SELECT d.buque_id,
       ROW_NUMBER() OVER (PARTITION BY d.buque_id ORDER BY d.fecha, d.jornada)::INTEGER,
       d.fecha,
       (ARRAY['MANANA', 'TARDE', 'NOCHE', 'MADRUGADA'])[LEAST(GREATEST(d.jornada, 1), 4)]::franja_horaria,
       COALESCE(m.palas, 0),
       COALESCE(m.gruas, 0),
       d.objetivo_ton,
       CASE WHEN d.real_ton > 0 THEN d.real_ton END,
       CASE WHEN d.real_ton > 0 THEN 'CERRADA' ELSE 'PLANIFICADA' END::estado_jornada,
       CASE WHEN d.real_ton > 0 THEN d.fecha::TIMESTAMPTZ END
FROM descarga_jornada d
LEFT JOIN (
  SELECT buque_id,
         jornada,
         SUM(CASE WHEN tipo = 'PALA' THEN cantidad ELSE 0 END) AS palas,
         SUM(CASE WHEN tipo = 'GRUA' THEN cantidad ELSE 0 END) AS gruas
  FROM mano_jornada
  GROUP BY buque_id, jornada
) m ON m.buque_id = d.buque_id AND m.jornada = d.jornada;

DROP TABLE descarga_jornada;

COMMENT ON TABLE mano_jornada IS
  'Plantilla de manos por franja de un buque: con cuantas palas y gruas se planifica cada '
  'jornada. Las realmente usadas en una jornada concreta viven en jornada.palas/gruas.';
