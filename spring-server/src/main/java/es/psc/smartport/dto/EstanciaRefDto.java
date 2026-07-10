package es.psc.smartport.dto;

import es.psc.smartport.model.Estancia;

/** Referencia ligera a una estancia para anidar en alarmas ({matricula, material, cliente}). */
public record EstanciaRefDto(Long id, String matricula, String material, String cliente) {
  public static EstanciaRefDto from(Estancia e) {
    if (e == null) return null;
    return new EstanciaRefDto(
        e.getId(),
        e.getMatricula(),
        e.getMaterial() != null ? e.getMaterial().getNombre() : null,
        e.getCliente());
  }
}
