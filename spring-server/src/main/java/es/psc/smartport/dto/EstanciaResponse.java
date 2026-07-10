package es.psc.smartport.dto;

import es.psc.smartport.model.Estancia;
import es.psc.smartport.model.EstadoCamion;
import es.psc.smartport.model.TipoCamion;

import java.time.OffsetDateTime;
import java.util.List;

public record EstanciaResponse(
    Long id,
    String matricula,
    Long materialId,
    String material,
    String cliente,
    TipoCamion tipo,
    String acceso,
    String bascula,
    String almacen,
    Double pesoEntrada,
    Double pesoSalida,
    EstadoCamion estado,
    OffsetDateTime entradaEn,
    OffsetDateTime salidaEn,
    List<AlarmaDto> alarmas
) {
  public static EstanciaResponse from(Estancia e, List<AlarmaDto> alarmas) {
    return new EstanciaResponse(
        e.getId(), e.getMatricula(),
        e.getMaterial() != null ? e.getMaterial().getId() : null,
        e.getMaterial() != null ? e.getMaterial().getNombre() : null,
        e.getCliente(), e.getTipo(), e.getAcceso(), e.getBascula(), e.getAlmacen(),
        e.getPesoEntrada(), e.getPesoSalida(), e.getEstado(),
        e.getEntradaEn(), e.getSalidaEn(), alarmas);
  }
}
