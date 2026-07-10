package es.psc.smartport.service.impl;

import es.psc.smartport.dto.InspeccionRequest;
import es.psc.smartport.dto.InspeccionResponse;
import es.psc.smartport.dto.InspeccionZonaDto;
import es.psc.smartport.dto.InspeccionZonaRequest;
import es.psc.smartport.dto.ResolucionDto;
import es.psc.smartport.dto.ResolucionRequest;
import es.psc.smartport.dto.ResolverZonaResponse;
import es.psc.smartport.exception.ApiException;
import es.psc.smartport.model.Buque;
import es.psc.smartport.model.EstadoDano;
import es.psc.smartport.model.Inspeccion;
import es.psc.smartport.model.InspeccionZona;
import es.psc.smartport.model.Maquinaria;
import es.psc.smartport.model.Resolucion;
import es.psc.smartport.model.SeveridadDano;
import es.psc.smartport.model.Usuario;
import es.psc.smartport.repository.BuqueRepository;
import es.psc.smartport.repository.InspeccionRepository;
import es.psc.smartport.repository.InspeccionZonaRepository;
import es.psc.smartport.repository.MaquinariaRepository;
import es.psc.smartport.repository.ResolucionRepository;
import es.psc.smartport.repository.UsuarioRepository;
import es.psc.smartport.service.InspeccionService;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class InspeccionServiceImpl implements InspeccionService {

  private final InspeccionRepository inspecciones;
  private final InspeccionZonaRepository zonas;
  private final ResolucionRepository resoluciones;
  private final BuqueRepository buques;
  private final UsuarioRepository usuarios;
  private final MaquinariaRepository maquinaria;

  public InspeccionServiceImpl(InspeccionRepository inspecciones, InspeccionZonaRepository zonas,
                               ResolucionRepository resoluciones, BuqueRepository buques,
                               UsuarioRepository usuarios, MaquinariaRepository maquinaria) {
    this.inspecciones = inspecciones;
    this.zonas = zonas;
    this.resoluciones = resoluciones;
    this.buques = buques;
    this.usuarios = usuarios;
    this.maquinaria = maquinaria;
  }

  @Override
  @Transactional(readOnly = true)
  public List<InspeccionResponse> listar(Long buqueId, int limit) {
    var page = PageRequest.of(0, limit > 0 ? limit : 50);
    List<Inspeccion> lista = buqueId != null
        ? inspecciones.findByBuqueIdOrderByFechaDesc(buqueId, page)
        : inspecciones.findAllByOrderByFechaDesc(page);
    return lista.stream().map(InspeccionResponse::from).toList();
  }

  @Override
  @Transactional(readOnly = true)
  public InspeccionResponse obtener(Long id) {
    return InspeccionResponse.from(buscar(id));
  }

  @Override
  @Transactional
  public InspeccionResponse crear(InspeccionRequest req, Long usuarioId) {
    Buque b = buques.findById(req.buqueId())
        .orElseThrow(() -> ApiException.badRequest("Buque no encontrado: " + req.buqueId()));
    Usuario u = usuarios.findById(usuarioId)
        .orElseThrow(() -> ApiException.unauthorized("Usuario no encontrado"));

    Inspeccion insp = new Inspeccion();
    insp.setBuque(b);
    insp.setUsuario(u);
    insp.setTitulo(req.titulo());
    insp.setFecha(OffsetDateTime.now());

    if (req.zonas() != null) {
      for (InspeccionZonaRequest z : req.zonas()) {
        InspeccionZona zona = construirZona(z);
        zona.setInspeccion(insp);
        insp.getZonas().add(zona);
      }
    }
    return InspeccionResponse.from(inspecciones.save(insp));
  }

  @Override
  @Transactional
  public InspeccionZonaDto agregarZona(Long inspeccionId, InspeccionZonaRequest req) {
    Inspeccion insp = buscar(inspeccionId);
    InspeccionZona zona = construirZona(req);
    zona.setInspeccion(insp);
    return InspeccionZonaDto.from(zonas.save(zona));
  }

  @Override
  @Transactional
  public ResolverZonaResponse resolverZona(Long zonaId, ResolucionRequest req, Long usuarioId) {
    InspeccionZona zona = zonas.findById(zonaId)
        .orElseThrow(() -> ApiException.notFound("Zona de inspección no encontrada"));
    zona.setEstado(EstadoDano.RESUELTO);

    Resolucion res = resoluciones.findByZonaId(zonaId).orElseGet(Resolucion::new);
    res.setZona(zona);
    res.setTecnico(req.tecnico());
    res.setFecha(req.fecha() != null ? req.fecha() : OffsetDateTime.now());
    res.setNotas(req.notas());
    if (usuarioId != null) {
      usuarios.findById(usuarioId).ifPresent(res::setUsuario);
    }
    Resolucion guardada = resoluciones.save(res);
    zona.setResolucion(guardada);
    zonas.save(zona);

    return new ResolverZonaResponse(InspeccionZonaDto.from(zona), ResolucionDto.from(guardada));
  }

  @Override
  @Transactional
  public void eliminar(Long id) {
    if (!inspecciones.existsById(id)) throw ApiException.notFound("Inspección no encontrada");
    inspecciones.deleteById(id);
  }

  // ── helpers ────────────────────────────────────────────────

  private InspeccionZona construirZona(InspeccionZonaRequest req) {
    InspeccionZona zona = new InspeccionZona();
    zona.setZona(req.zona());
    zona.setPartes(req.partes() != null ? new ArrayList<>(req.partes()) : new ArrayList<>());
    zona.setSeveridad(parseSeveridad(req.severidad()));
    zona.setEstado(EstadoDano.ABIERTO);
    zona.setHora(req.hora());
    zona.setNotas(req.notas());
    if (req.maquinariaId() != null) {
      Maquinaria m = maquinaria.findById(req.maquinariaId())
          .orElseThrow(() -> ApiException.badRequest("Maquinaria no encontrada: " + req.maquinariaId()));
      zona.setMaquinaria(m);
    }
    return zona;
  }

  private SeveridadDano parseSeveridad(String severidad) {
    if (severidad == null || severidad.isBlank()) {
      throw ApiException.badRequest("La severidad de la zona es obligatoria");
    }
    try {
      return SeveridadDano.valueOf(severidad.trim().toUpperCase());
    } catch (IllegalArgumentException e) {
      throw ApiException.badRequest("Severidad no válida: " + severidad);
    }
  }

  private Inspeccion buscar(Long id) {
    return inspecciones.findById(id).orElseThrow(() -> ApiException.notFound("Inspección no encontrada"));
  }
}
