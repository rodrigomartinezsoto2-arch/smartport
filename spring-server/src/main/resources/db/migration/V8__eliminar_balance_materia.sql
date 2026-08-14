-- V8 — Elimina el balance de materia (lote / stock_lote).
--
-- V3 y V4 montaron un subsistema para RECONSTRUIR cuanto se habia descargado de un buque
-- sin medirlo, con la identidad:
--
--     descargado = stock actual de sus lotes + salidas acumuladas de esos lotes
--
-- La premisa era falsa. Las toneladas descargadas no hay que reconstruirlas: las escribe
-- el operario al cerrar cada jornada (jornada.real_t), y no existe ninguna otra forma de
-- conocerlas. El balance no aportaba un dato que faltara, duplicaba uno que ya se tiene.
--
-- Ademas nunca llego a funcionar: nada en la aplicacion escribio jamas una fila en `lote`
-- ni en `stock_lote`, ni asigno `estancia.lote_id`, asi que GET /api/buques/{id}/balance
-- devolvia ceros por construccion. Se comprobo antes de borrar: las tres estaban vacias.
--
-- Lo que SI sobrevive es el calculo de material sin retirar en muelle, que no es esto:
-- resta las salidas de bascula sobre las toneladas de los partes de jornada. Se apoya en
-- el dato que escribe el operario, que es el bueno (ver OperacionesServiceImpl.muelle()).
--
-- V3 y V4 no se tocan: una migracion aplicada no se edita nunca.

ALTER TABLE estancia DROP COLUMN lote_id;

DROP TABLE stock_lote;
DROP TABLE lote;
