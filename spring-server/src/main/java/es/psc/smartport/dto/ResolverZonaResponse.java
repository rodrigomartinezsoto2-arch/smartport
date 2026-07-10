package es.psc.smartport.dto;

/** Respuesta de POST /api/inspecciones/zonas/{zonaId}/resolver: {zona, resolucion}. */
public record ResolverZonaResponse(
    InspeccionZonaDto zona,
    ResolucionDto resolucion
) {}
