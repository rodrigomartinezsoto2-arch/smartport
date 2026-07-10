package es.psc.smartport.service.impl;

import es.psc.smartport.dto.IntervencionResponse;
import es.psc.smartport.dto.MaquinariaDetalleResponse;
import es.psc.smartport.dto.MaquinariaRequest;
import es.psc.smartport.dto.MaquinariaResponse;
import es.psc.smartport.exception.ApiException;
import es.psc.smartport.model.Buque;
import es.psc.smartport.model.Maquinaria;
import es.psc.smartport.repository.BuqueRepository;
import es.psc.smartport.repository.IntervencionRepository;
import es.psc.smartport.repository.MaquinariaRepository;
import es.psc.smartport.service.MaquinariaService;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class MaquinariaServiceImpl implements MaquinariaService {

  private final MaquinariaRepository maquinaria;
  private final BuqueRepository buques;
  private final IntervencionRepository intervenciones;

  public MaquinariaServiceImpl(MaquinariaRepository maquinaria, BuqueRepository buques,
                               IntervencionRepository intervenciones) {
    this.maquinaria = maquinaria;
    this.buques = buques;
    this.intervenciones = intervenciones;
  }

  @Override
  @Transactional(readOnly = true)
  public List<MaquinariaResponse> listar() {
    return maquinaria.findAllByOrderByCodigoAsc().stream().map(MaquinariaResponse::from).toList();
  }

  @Override
  @Transactional(readOnly = true)
  public MaquinariaDetalleResponse obtener(Long id) {
    Maquinaria m = buscar(id);
    List<IntervencionResponse> ints = intervenciones
        .findByMaquinariaIdOrderByFechaDesc(id, PageRequest.of(0, 50)).stream()
        .map(IntervencionResponse::from).toList();
    return MaquinariaDetalleResponse.of(m, ints);
  }

  @Override
  @Transactional
  public MaquinariaResponse crear(MaquinariaRequest req) {
    Maquinaria m = new Maquinaria();
    aplicar(m, req, true);
    return MaquinariaResponse.from(maquinaria.save(m));
  }

  @Override
  @Transactional
  public MaquinariaResponse actualizar(Long id, MaquinariaRequest req) {
    Maquinaria m = buscar(id);
    aplicar(m, req, false);
    return MaquinariaResponse.from(maquinaria.save(m));
  }

  @Override
  @Transactional
  public void eliminar(Long id) {
    if (!maquinaria.existsById(id)) throw ApiException.notFound("Maquinaria no encontrada");
    maquinaria.deleteById(id);
  }

  private void aplicar(Maquinaria m, MaquinariaRequest req, boolean crear) {
    m.setCodigo(req.codigo());
    m.setNombre(req.nombre());
    m.setTipo(req.tipo());
    m.setUbicacion(req.ubicacion());
    m.setFabricante(req.fabricante());
    m.setModelo(req.modelo());
    m.setAnioFab(req.anioFab());
    m.setUltimaRevision(req.ultimaRevision());
    if (req.horometro() != null) m.setHorometro(req.horometro());
    else if (crear) m.setHorometro(0.0);

    if (req.buqueId() != null) {
      Buque b = buques.findById(req.buqueId())
          .orElseThrow(() -> ApiException.badRequest("Buque no encontrado: " + req.buqueId()));
      m.setBuque(b);
    } else {
      m.setBuque(null);
    }
  }

  private Maquinaria buscar(Long id) {
    return maquinaria.findById(id).orElseThrow(() -> ApiException.notFound("Maquinaria no encontrada"));
  }
}
