package es.psc.smartport.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Registro de entrada de un camión (POST /api/estancias).
 * El material puede indicarse por {@code materialId} o por {@code material}
 * (nombre; se busca/crea en el catálogo).
 */
public record EstanciaRequest(
    @NotBlank(message = "La matrícula es obligatoria") String matricula,
    Long materialId,
    String material,
    String cliente,
    String tipo,
    String acceso,
    String bascula,
    String almacen,
    Double pesoEntrada
) {}
