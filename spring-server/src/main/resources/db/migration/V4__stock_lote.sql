-- V4 — Desglose de existencias por lote, para cerrar el balance de materia.
--
-- Decision de diseno: en vez de meter lote_id dentro de almacen_stock / campa_stock,
-- el desglose vive en una tabla aparte. El motivo es concreto: AlarmWorker recorre las
-- filas de stock y genera una alarma por fila (clave STK-A-<id>). Si un material se
-- partiera en tres lotes, un material por debajo del minimo pasaria a generar tres
-- alarmas en vez de una. Manteniendolo separado, almacen_stock / campa_stock siguen
-- siendo el agregado por material y ni el worker ni los servicios de stock cambian.
--
-- Contrapartida asumida: la cantidad queda en dos sitios (agregado y desglose), asi que
-- pueden divergir si se escribe en uno y no en el otro. La unificacion (que el desglose
-- por lote sea la unica verdad y el agregado una vista) queda como trabajo futuro.
--
-- Unidades: se usa la misma convencion que ya aplica EstanciaServiceImpl, que suma
-- ABS(peso_entrada - peso_salida) directamente sobre stock.cantidad sin convertir.

CREATE TABLE stock_lote (
  id         BIGSERIAL PRIMARY KEY,
  lote_id    BIGINT NOT NULL REFERENCES lote(id) ON DELETE CASCADE,
  almacen_id BIGINT REFERENCES almacen(id) ON DELETE CASCADE,
  campa_id   BIGINT REFERENCES campa(id)   ON DELETE CASCADE,
  cantidad   DOUBLE PRECISION NOT NULL DEFAULT 0,

  -- Una fila apunta a un almacen o a una campa, nunca a los dos ni a ninguno.
  CONSTRAINT ck_stock_lote_ubicacion
    CHECK ((almacen_id IS NOT NULL) <> (campa_id IS NOT NULL))
);

-- Una sola fila por (lote, ubicacion). Indices parciales porque la columna que no
-- aplica va a NULL y un UNIQUE normal tratara cada NULL como distinto.
CREATE UNIQUE INDEX uq_stock_lote_almacen
  ON stock_lote (lote_id, almacen_id) WHERE almacen_id IS NOT NULL;
CREATE UNIQUE INDEX uq_stock_lote_campa
  ON stock_lote (lote_id, campa_id)   WHERE campa_id IS NOT NULL;

CREATE INDEX idx_stock_lote_lote    ON stock_lote(lote_id);
CREATE INDEX idx_stock_lote_almacen ON stock_lote(almacen_id);
CREATE INDEX idx_stock_lote_campa   ON stock_lote(campa_id);

COMMENT ON TABLE stock_lote IS
  'Existencias de un lote en una ubicacion concreta. Sumando por lote se obtiene el '
  'termino "stock actual" del balance: descargado = stock actual + salidas acumuladas.';
