package es.psc.smartport.dto;

/** Conteo de alarmas activas por severidad, para los badges del dashboard. */
public record AlarmaResumenDto(
    long BAJA,
    long MEDIA,
    long ALTA,
    long CRITICA,
    long total
) {}
