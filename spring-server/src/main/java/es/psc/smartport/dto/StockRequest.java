package es.psc.smartport.dto;

/**
 * Alta/actualización de una línea de stock (almacén o campa).
 *
 * El material se puede indicar por {@code materialId} o por {@code material}
 * (nombre; si no existe en el catálogo se crea). {@code minimo} solo aplica a
 * almacenes. {@code unidad} solo se usa al crear un material nuevo por nombre.
 */
public record StockRequest(
    Long materialId,
    String material,
    Double cantidad,
    Double minimo,
    String unidad
) {}
