# Estimador de jornadas por rendimiento histórico

**Fórmula.** Para un buque con `T` toneladas pendientes, material `M` y `N` manos:
`ritmo(M) = Σ(real_ton) / Σ(manos)` sobre el histórico de `descarga_jornada`⋈`mano_jornada`
(por buque+jornada) de los buques cuyo `tipo_carga = M`; `jornadasEstimadas = ceil(T / (ritmo × N))`;
`objetivoSugerido = T / jornadasEstimadas`. `T = Σ(objetivo_ton) − Σ(real_ton)` del propio buque.

**Casos borde.** Sin histórico del material → se usa el **ritmo global** de todos los materiales
(`base = GLOBAL` en vez de `MATERIAL`). Sin histórico alguno, `N = 0` o `T ≤ 0` → estimación no
disponible (todos los campos `null`, nunca división por cero ni excepción).

**Decisiones.** (1) Es una **media histórica, no ML**. (2) Las manos se agregan por (buque, jornada)
en una subconsulta antes de unir con `descarga_jornada`, para no multiplicar `real_ton` por las
filas PALA/GRUA. (3) Se expone extendiendo el DTO de `GET /api/buques/{id}/resumen` con campos
opcionales (`ritmoPorMano`, `base`, `jornadasEstimadas`, `objetivoSugeridoPorJornada`), compatible
hacia atrás (el endpoint sigue devolviendo el mismo array). (4) El frontend muestra la estimación en
el tooltip de la gráfica "T/jornada por buque".
