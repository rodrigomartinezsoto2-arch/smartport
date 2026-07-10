package es.psc.smartport.service;

import es.psc.smartport.dto.AlmacenRequest;
import es.psc.smartport.dto.AlmacenResponse;
import es.psc.smartport.dto.AlmacenStockDto;
import es.psc.smartport.dto.StockRequest;

import java.util.List;

public interface AlmacenService {

  List<AlmacenResponse> listar();

  AlmacenResponse obtener(Long id);

  AlmacenResponse crear(AlmacenRequest req);

  AlmacenResponse actualizar(Long id, AlmacenRequest req);

  void eliminar(Long id);

  /** Alta o actualización (upsert por material) de una línea de stock del almacén. */
  AlmacenStockDto guardarStock(Long almacenId, StockRequest req);

  AlmacenStockDto actualizarStock(Long stockId, StockRequest req);
}
