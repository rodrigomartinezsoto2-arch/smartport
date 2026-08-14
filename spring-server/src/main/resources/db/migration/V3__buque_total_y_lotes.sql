-- V3 — Reorienta el modelo de buque hacia el control de descarga por balance de materia.
--
-- Fuera: dimensiones fisicas del buque (bandera, eslora, manga, calado). No las usaba
-- ninguna regla de negocio; solo se mostraban en la ficha.
--
-- Dentro: lo que hace falta para reconstruir cuanto se ha descargado sin medirlo
-- directamente, segun la identidad
--
--     Descargado(buque) = stock actual de sus lotes + salidas acumuladas de esos lotes
--
--   1. buque.total_ton  — total a descargar (dato de Transcal). Da "pendiente" y "% avance".
--   2. lote             — material concreto traido por un buque concreto. Es la etiqueta
--                         de origen que faltaba: sin ella el stock pierde de que barco vino.
--   3. estancia.lote_id — permite imputar la pesada de cada camion a su lote de origen.
--
-- Pendiente para V4: llevar lote_id a almacen_stock y campa_stock, cuyo UNIQUE actual
-- (ubicacion, material_id) impide fisicamente guardar dos lotes del mismo material en el
-- mismo sitio. Sin ese paso el sumando "stock actual" del balance sigue sin poder calcularse.

-- ── 1. buque: fuera dimensiones, dentro el total a descargar ──

ALTER TABLE buque
  DROP COLUMN IF EXISTS bandera,
  DROP COLUMN IF EXISTS eslora,
  DROP COLUMN IF EXISTS manga,
  DROP COLUMN IF EXISTS calado,
  ADD COLUMN total_ton DOUBLE PRECISION;

COMMENT ON COLUMN buque.total_ton IS
  'Toneladas totales que trae el buque (origen: Transcal). Base de pendiente y % de avance.';

-- ── 2. lote — material de un buque concreto ───────────────────

CREATE TABLE lote (
  id          BIGSERIAL PRIMARY KEY,
  buque_id    BIGINT NOT NULL REFERENCES buque(id) ON DELETE CASCADE,
  material_id BIGINT NOT NULL REFERENCES material(id) ON DELETE RESTRICT,
  total_ton   DOUBLE PRECISION,
  llegada     TIMESTAMPTZ NOT NULL DEFAULT now(),
  CONSTRAINT uq_lote UNIQUE (buque_id, material_id)
);

CREATE INDEX idx_lote_buque    ON lote(buque_id);
CREATE INDEX idx_lote_material ON lote(material_id);

COMMENT ON TABLE lote IS
  'Partida de un material traida por un buque. Un buque con varios materiales tiene varios lotes.';
COMMENT ON COLUMN lote.total_ton IS
  'Toneladas de este material concreto. Desglose de buque.total_ton cuando el buque trae varios.';

-- ── 3. estancia: de que lote salio la carga del camion ────────

ALTER TABLE estancia
  ADD COLUMN lote_id BIGINT REFERENCES lote(id) ON DELETE SET NULL;

CREATE INDEX idx_estancia_lote ON estancia(lote_id);

COMMENT ON COLUMN estancia.lote_id IS
  'Lote del que procede la carga. Nulo en estancias antiguas o sin origen conocido. '
  'Sumar ABS(peso_entrada - peso_salida) por lote da las salidas acumuladas del balance.';
