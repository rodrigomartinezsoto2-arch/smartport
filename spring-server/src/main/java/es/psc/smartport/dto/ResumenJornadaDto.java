package es.psc.smartport.dto;

/**
 * Fila del resumen del dashboard: objetivo vs real de toneladas por jornada.
 * Se construye a partir de descarga_jornada.
 */
public record ResumenJornadaDto(
    Integer jornada,
    Double objetivoTon,
    Double realTon
) {}
