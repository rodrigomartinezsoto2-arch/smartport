package es.psc.smartport.service.impl;

import es.psc.smartport.dto.IntervencionRequest;
import es.psc.smartport.dto.IntervencionResponse;
import es.psc.smartport.exception.ApiException;
import es.psc.smartport.model.Intervencion;
import es.psc.smartport.model.Maquinaria;
import es.psc.smartport.model.Usuario;
import es.psc.smartport.repository.IntervencionRepository;
import es.psc.smartport.repository.MaquinariaRepository;
import es.psc.smartport.repository.UsuarioRepository;
import es.psc.smartport.service.IntervencionService;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;

@Service
public class IntervencionServiceImpl implements IntervencionService {

  private final IntervencionRepository intervenciones;
  private final MaquinariaRepository maquinaria;
  private final UsuarioRepository usuarios;

  public IntervencionServiceImpl(IntervencionRepository intervenciones, MaquinariaRepository maquinaria,
                                 UsuarioRepository usuarios) {
    this.intervenciones = intervenciones;
    this.maquinaria = maquinaria;
    this.usuarios = usuarios;
  }

  @Override
  @Transactional(readOnly = true)
  public List<IntervencionResponse> listar(Long maquinariaId, int limit) {
    var page = PageRequest.of(0, limit > 0 ? limit : 100);
    List<Intervencion> lista = maquinariaId != null
        ? intervenciones.findByMaquinariaIdOrderByFechaDesc(maquinariaId, page)
        : intervenciones.findAllByOrderByFechaDesc(page);
    return lista.stream().map(IntervencionResponse::from).toList();
  }

  @Override
  @Transactional(readOnly = true)
  public IntervencionResponse obtener(Long id) {
    return IntervencionResponse.from(buscar(id));
  }

  @Override
  @Transactional
  public IntervencionResponse crear(IntervencionRequest req, Long usuarioId) {
    Maquinaria m = maquinaria.findById(req.maquinariaId())
        .orElseThrow(() -> ApiException.badRequest("Maquinaria no encontrada: " + req.maquinariaId()));
    Usuario u = usuarios.findById(usuarioId)
        .orElseThrow(() -> ApiException.unauthorized("Usuario no encontrado"));

    Intervencion i = new Intervencion();
    i.setMaquinaria(m);
    i.setUsuario(u);
    i.setTipo(req.tipo());
    i.setDescripcion(req.descripcion());
    i.setHoraInicio(req.horaInicio());
    i.setHoraFin(req.horaFin());
    i.setDuracionMin(req.duracionMin());
    i.setHorasMaq(req.horasMaq());
    i.setFecha(req.fecha() != null ? req.fecha() : OffsetDateTime.now());
    return IntervencionResponse.from(intervenciones.save(i));
  }

  @Override
  @Transactional
  public IntervencionResponse actualizar(Long id, IntervencionRequest req) {
    Intervencion i = buscar(id);
    if (req.maquinariaId() != null && !req.maquinariaId().equals(i.getMaquinaria().getId())) {
      Maquinaria m = maquinaria.findById(req.maquinariaId())
          .orElseThrow(() -> ApiException.badRequest("Maquinaria no encontrada: " + req.maquinariaId()));
      i.setMaquinaria(m);
    }
    i.setTipo(req.tipo());
    i.setDescripcion(req.descripcion());
    i.setHoraInicio(req.horaInicio());
    i.setHoraFin(req.horaFin());
    i.setDuracionMin(req.duracionMin());
    i.setHorasMaq(req.horasMaq());
    if (req.fecha() != null) i.setFecha(req.fecha());
    return IntervencionResponse.from(intervenciones.save(i));
  }

  @Override
  @Transactional
  public void eliminar(Long id) {
    if (!intervenciones.existsById(id)) throw ApiException.notFound("Intervención no encontrada");
    intervenciones.deleteById(id);
  }

  private Intervencion buscar(Long id) {
    return intervenciones.findById(id).orElseThrow(() -> ApiException.notFound("Intervención no encontrada"));
  }
}
