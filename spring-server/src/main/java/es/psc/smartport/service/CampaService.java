package es.psc.smartport.service;

import es.psc.smartport.dto.CampaRequest;
import es.psc.smartport.dto.CampaResponse;
import es.psc.smartport.dto.CampaStockDto;
import es.psc.smartport.dto.StockRequest;

import java.util.List;

public interface CampaService {

  List<CampaResponse> listar();

  CampaResponse obtener(Long id);

  CampaResponse crear(CampaRequest req);

  CampaResponse actualizar(Long id, CampaRequest req);

  void eliminar(Long id);

  CampaStockDto guardarStock(Long campaId, StockRequest req);

  CampaStockDto actualizarStock(Long stockId, StockRequest req);
}
