-- V7 — Nota de relevo entre turnos.
--
-- Al cerrar una jornada, quien la termina puede dejar escrito lo que el turno siguiente
-- necesita saber y que ningun numero recoge: una bodega que da problemas, una pala
-- averiada, un cambio de tajo. Hoy eso se transmite de palabra y se pierde.

ALTER TABLE jornada
  ADD COLUMN nota TEXT;

COMMENT ON COLUMN jornada.nota IS
  'Nota de relevo escrita al cerrar la jornada, para el turno siguiente. Texto libre.';
