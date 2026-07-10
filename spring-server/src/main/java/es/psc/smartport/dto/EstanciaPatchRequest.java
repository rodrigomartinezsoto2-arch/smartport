package es.psc.smartport.dto;

/**
 * Actualización parcial de una estancia (PATCH /api/estancias/{id}).
 * Todos los campos son opcionales: solo se aplica lo que llega (null = sin cambio).
 * {@code salidaEn} admite el literal "now" para registrar la salida al instante
 * (igual que el backend Node) o una fecha ISO-8601.
 */
public record EstanciaPatchRequest(
    String estado,
    String tipo,
    Long materialId,
    String material,
    String cliente,
    String acceso,
    String bascula,
    String almacen,
    Double pesoEntrada,
    Double pesoSalida,
    String salidaEn
) {}
