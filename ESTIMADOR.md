# Estimador de jornadas por rendimiento histórico

Dos cálculos distintos, que conviene no confundir:

1. **Objetivo de una jornada** — cuántas toneladas cabe esperar de *esta* jornada con las
   manos que tiene. Lo resuelve `ObjetivoJornadaService`.
2. **Proyección de fin de descarga** — cuántas jornadas le quedan al buque y en qué fecha
   termina. Lo resuelve `JornadaService` y se sirve en `GET /api/buques/{id}/seguimiento`.

## 1. Objetivo de jornada

```
objetivo = tJornadaBase(material) × factor(manos, manosReferencia)
manos    = palas + grúas
```

`tJornadaBase` sale de la tabla `rendimiento_material`: la media de toneladas reales por
jornada cerrada de ese material, junto con las manos medias con las que se midió
(`palas_referencia`, `gruas_referencia`) y el número de muestras.

**Rendimiento decreciente.** Cada mano adicional aporta un 85 % de la anterior — la segunda
pala no rinde como la primera porque se estorban en la bodega. La capacidad de `n` manos es
la serie geométrica `capacidad(n) = (1 − 0,85ⁿ) / 0,15`, y el factor es
`capacidad(n) / capacidad(referencia)`. Trabajar con las manos de referencia da factor 1 y
deja el objetivo en la base.

**Por qué un solo factor y no uno por tipo de mano.** Lo natural sería multiplicar un factor
de palas por otro de grúas. No funciona con estos datos: las referencias son *medias
históricas*, no requisitos, y una media de "1 grúa" obliga a decidir qué significa trabajar
con 0. Anularlo (factor 0) da 0 T a un buque que está descargando; tratarlo como neutro
(factor 1) hace que poner la primera grúa no cambie nada. Ninguna es aceptable, así que la
cuadrilla se cuenta entera. La contrapartida asumida es que una pala y una grúa cuentan
igual; separarlas exigiría un rendimiento medido por tipo de mano, que hoy no está.

**Casos borde.** Sin histórico del material se presta la media global de los demás y se
marca `estimado = true`, con las propias manos de la jornada como referencia (factores 1),
que es lo único honesto cuando no se sabe con qué manos se midió. Sin histórico alguno,
`ObjetivoCalculoDto.sinDatos(...)`. Sin ninguna mano el objetivo es 0: ahí el cero sí es la
respuesta.

**Aprendizaje.** `recalcularDesdeHistorico()` reescribe `rendimiento_material` a partir de
`JornadaRepository.ritmoPorMaterial()` (jornadas cerradas, con manos y con real > 0). Nunca
pisa una fila con `fuente = MANUAL`: el histórico solo manda sobre lo que él mismo escribió.

## 2. Proyección de fin

Todo lo "descargado" sale de jornadas **cerradas** — no hay medición continua, las toneladas
reales las escribe el operario al cerrar (`jornada.real_t`). De ahí:

```
ritmoRealT        = descargadoT / jornadasCerradas
jornadasRestantes = ceil(pendienteT / ritmoRealT)
```

Sin ninguna jornada cerrada no hay ritmo real y por tanto no hay `finProyectado`, solo el
`finPrevisto` del plan; `notaProyeccion` explica en la UI por qué falta. La desviación en
jornadas entre proyectado y previsto se colorea con `SeguimientoBuqueDto.nivel(...)`:
ADELANTADO (≤0) · AJUSTADO (+1) · RETRASADO (≥+2).

## Qué sustituyó a qué

La primera versión estimaba con `ritmo(M) = Σ(real_ton) / Σ(manos)` sobre
`descarga_jornada ⋈ mano_jornada`, y se exponía extendiendo el DTO de
`GET /api/buques/{id}/resumen`. Se retiró entera:

- `descarga_jornada` se migró a `jornada` en `V5__jornadas_y_rendimiento.sql` y se borró la
  tabla. Era la misma fila sin franja, sin manos y sin cierre; mantener las dos dejaba dos
  verdades para "las toneladas reales de la jornada N".
- El endpoint `/resumen` y su estimador lineal desaparecieron con ella. El único modelo de
  proyección vivo es el de esta página.
- El balance de materia de `V3`/`V4` (lote / stock_lote), que intentaba *reconstruir* lo
  descargado, se eliminó en `V8__eliminar_balance_materia.sql`: la premisa era falsa y las
  tablas nunca llegaron a escribirse.
