-- V6 — Distingue las manos declaradas a mano de las heredadas de la plantilla.
--
-- Problema que resuelve: mano_jornada es la PLANTILLA del buque (con cuantas palas y
-- gruas se planifica cada franja) y jornada.palas/gruas son las de un turno concreto.
-- Al tocar la plantilla, recalcularObjetivosAbiertos reescribia las manos de todas las
-- jornadas abiertas — incluidas aquellas en las que alguien ya habia corregido a mano lo
-- que de verdad habia en el muelle. Ese ajuste se perdia sin avisar.
--
-- Con esta marca, la plantilla solo manda sobre las jornadas que nadie ha tocado.

ALTER TABLE jornada
  ADD COLUMN manos_fijadas BOOLEAN NOT NULL DEFAULT false;

COMMENT ON COLUMN jornada.manos_fijadas IS
  'true si las manos de esta jornada las declaro una persona (al ajustarlas o al cerrar). '
  'Un cambio de plantilla no las toca; false = heredadas del plan y reescribibles.';

-- Las jornadas ya cerradas llevan las manos con las que se midio su cumplimiento, asi
-- que se marcan: reescribirlas falsearia el cumplimiento ya calculado.
UPDATE jornada SET manos_fijadas = true WHERE estado = 'CERRADA';
