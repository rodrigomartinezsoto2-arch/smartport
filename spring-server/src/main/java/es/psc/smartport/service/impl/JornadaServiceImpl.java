package es.psc.smartport.service.impl;

import es.psc.smartport.dto.AuthUser;
import es.psc.smartport.dto.CierreJornadaRequest;
import es.psc.smartport.dto.FinDescargaDto;
import es.psc.smartport.dto.JornadaDto;
import es.psc.smartport.dto.ManosJornadaRequest;
import es.psc.smartport.dto.ObjetivoCalculoDto;
import es.psc.smartport.dto.SeguimientoBuqueDto;
import es.psc.smartport.exception.ApiException;
import es.psc.smartport.model.Buque;
import es.psc.smartport.model.EstadoJornada;
import es.psc.smartport.model.FranjaHoraria;
import es.psc.smartport.model.Jornada;
import es.psc.smartport.model.ManoJornada;
import es.psc.smartport.model.TipoMano;
import es.psc.smartport.repository.BuqueRepository;
import es.psc.smartport.repository.JornadaRepository;
import es.psc.smartport.repository.ManoJornadaRepository;
import es.psc.smartport.repository.UsuarioRepository;
import es.psc.smartport.service.CalendarioJornadas;
import es.psc.smartport.service.JornadaService;
import es.psc.smartport.service.ObjetivoJornadaService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Seguimiento por jornada bajo el enfoque de cierre manual.
 *
 * <p>La regla que gobierna todo el servicio: <b>durante el turno no existe ningún dato
 * real</b>. Solo hay objetivo. Las toneladas aparecen cuando una persona cierra la
 * jornada, y solo entonces cambian el acumulado, el ritmo y el fin proyectado.
 *
 * <p>Consecuencia práctica: la "jornada activa" que devuelve {@link #seguimiento} puede
 * no estar todavía en la base de datos. Se calcula en memoria (id nulo) con el objetivo
 * que le tocaría, y solo se persiste cuando alguien la cierra. Así una consulta nunca
 * escribe y la tabla no se llena de jornadas planificadas que quizá no se trabajen.
 */
@Service
public class JornadaServiceImpl implements JornadaService {

  private final JornadaRepository jornadas;
  private final BuqueRepository buques;
  private final ManoJornadaRepository manos;
  private final UsuarioRepository usuarios;
  private final ObjetivoJornadaService objetivos;

  public JornadaServiceImpl(JornadaRepository jornadas, BuqueRepository buques,
                            ManoJornadaRepository manos, UsuarioRepository usuarios,
                            ObjetivoJornadaService objetivos) {
    this.jornadas = jornadas;
    this.buques = buques;
    this.manos = manos;
    this.usuarios = usuarios;
    this.objetivos = objetivos;
  }

  // ── Consulta ────────────────────────────────────────────────────────────────

  @Override
  @Transactional(readOnly = true)
  public List<JornadaDto> listar(Long buqueId) {
    exigirBuque(buqueId);
    return jornadas.findByBuqueIdOrderByNumeroAsc(buqueId).stream()
        .map(JornadaDto::from)
        .toList();
  }

  @Override
  @Transactional(readOnly = true)
  public SeguimientoBuqueDto seguimiento(Long buqueId) {
    Buque b = exigirBuque(buqueId);
    int jornadasDia = jornadasDia(b);

    List<Jornada> todas = jornadas.findByBuqueIdOrderByNumeroAsc(buqueId);
    double descargado = jornadas.realAcumulado(buqueId);
    long cerradas = jornadas.contarCerradas(buqueId);

    Double total = b.getTotalTon();
    boolean hayTotal = total != null && total > 0;
    Double pendiente = hayTotal ? Math.max(0, total - descargado) : null;
    // Sin capar a 100: descargar de más frente al manifiesto es información, no un error
    // de cálculo que haya que esconder.
    Double avancePct = hayTotal ? redondear(descargado / total * 100) : null;
    boolean sobrecumplimiento = avancePct != null && avancePct > 100;

    Double ritmo = cerradas > 0 ? redondear(descargado / cerradas) : null;
    JornadaDto activa = jornadaActiva(b, jornadasDia, todas);
    Integer restantes = jornadasRestantes(todas, activa, pendiente, ritmo);

    LocalDateTime inicio = inicioDescarga(b);
    FinDescargaDto previsto = previsto(b, inicio, jornadasDia);
    FinDescargaDto proyectado = proyectar(b, inicio, jornadasDia, cerradas, restantes);

    Integer desviacion = null;
    String nivel = null;
    if (previsto != null && proyectado != null) {
      desviacion = proyectado.jornadasTotales() - previsto.jornadasTotales();
      nivel = SeguimientoBuqueDto.nivel(desviacion);
    }

    String nota = null;
    if (cerradas == 0) {
      nota = "Pendiente de la primera jornada: sin jornadas cerradas no hay ritmo real que proyectar.";
    } else if (proyectado == null && previsto == null) {
      nota = "Sin total declarado para el buque, no se puede proyectar el fin de la descarga.";
    }

    // Relevo de la última jornada cerrada, para que el turno en curso lo tenga delante.
    String relevo = todas.stream()
        .filter(j -> j.estaCerrada() && j.getNota() != null && !j.getNota().isBlank())
        .reduce((primera, ultima) -> ultima)
        .map(Jornada::getNota)
        .orElse(null);

    return new SeguimientoBuqueDto(
        b.getId(), b.getNombre(), b.getTipoCarga(), total, jornadasDia,
        b.getFechaInicioDescarga(),
        redondear(descargado), pendiente, avancePct, sobrecumplimiento,
        cerradas, ritmo, restantes,
        previsto, proyectado, desviacion, nivel, nota, relevo,
        activa,
        todas.stream().map(JornadaDto::from).toList());
  }

  /**
   * Jornadas que faltan para terminar.
   *
   * <p>No se usa el ritmo real a secas, porque entonces cambiar las manos no movería la
   * estimación: se descargaría igual de rápido con dos palas que con cuatro, que es
   * justo lo contrario de lo que pasa en el muelle. Lo que se proyecta es el
   * <b>objetivo de la jornada actual</b> — que sí depende de las manos asignadas —
   * corregido por lo bien o mal que se viene cumpliendo:
   *
   * <pre>
   *   cumplimiento medio = Σ real / Σ objetivo   (de las jornadas ya cerradas)
   *   ritmo esperado     = objetivo actual × cumplimiento medio
   *   restantes          = ceil(pendiente / ritmo esperado)
   * </pre>
   *
   * <p>Sin jornadas cerradas el cumplimiento es 1 y queda el objetivo puro. Si no hay
   * objetivo calculable se cae al ritmo real, y si tampoco lo hay, no hay estimación.
   */
  private Integer jornadasRestantes(List<Jornada> todas, JornadaDto activa,
                                    Double pendiente, Double ritmoReal) {
    if (pendiente == null) return null;
    if (pendiente <= 0) return 0;

    double sumReal = 0, sumObjetivo = 0;
    for (Jornada j : todas) {
      if (!j.estaCerrada() || j.getObjetivoT() == null || j.getObjetivoT() <= 0) continue;
      sumReal += j.getRealT() != null ? j.getRealT() : 0;
      sumObjetivo += j.getObjetivoT();
    }
    double cumplimiento = sumObjetivo > 0 ? sumReal / sumObjetivo : 1.0;

    Double objetivoActual = activa != null ? activa.objetivoT() : null;
    double ritmoEsperado = objetivoActual != null && objetivoActual > 0
        ? objetivoActual * cumplimiento
        : (ritmoReal != null ? ritmoReal : 0);

    if (ritmoEsperado <= 0) return null;
    return (int) Math.ceil(pendiente / ritmoEsperado);
  }

  // ── Cierre ──────────────────────────────────────────────────────────────────

  @Override
  @Transactional
  public JornadaDto cerrar(Long buqueId, CierreJornadaRequest req, AuthUser usuario) {
    Buque b = exigirBuque(buqueId);
    int jornadasDia = jornadasDia(b);

    FranjaHoraria franja = franjaPedida(req, jornadasDia);
    LocalDate fecha = req.fecha() != null ? req.fecha() : fechaOperativa(ahora(), franja);

    // Si la jornada no estaba materializada (el caso normal: solo existía como jornada
    // activa calculada al vuelo), hereda las manos de la plantilla. Sin esto se cerraría
    // con 0 palas y 0 grúas, y el objetivo contra el que se mide el cumplimiento saldría 0.
    Jornada j = jornadas.findByBuqueIdAndFechaAndFranjaHoraria(buqueId, fecha, franja)
        .orElseGet(() -> {
          Jornada nueva = nueva(b, fecha, franja, jornadas.maxNumero(buqueId) + 1);
          int[] plantilla = manosSlot(buqueId, franja.indice() + 1, jornadasDia);
          nueva.setPalas(plantilla[0]);
          nueva.setGruas(plantilla[1]);
          return nueva;
        });

    // Las manos pueden variar de una jornada a otra, así que el cierre permite corregir
    // las que realmente hubo frente a las que se habían planificado.
    boolean manosCorregidas = req.palas() != null || req.gruas() != null;
    if (req.palas() != null) j.setPalas(Math.max(0, req.palas()));
    if (req.gruas() != null) j.setGruas(Math.max(0, req.gruas()));
    // Al cerrar, las manos son un dato declarado sobre lo que pasó, no una previsión.
    if (manosCorregidas) j.setManosFijadas(true);

    // El objetivo se congela con las manos con las que se cerró: es contra ese número
    // contra el que se mide el cumplimiento, y recalcularlo después lo falsearía. Pero si
    // el trabajador corrige las manos en el propio cierre, hay que rehacerlo: medir un
    // turno de 3 palas contra el objetivo de 2 daría un cumplimiento inventado.
    ObjetivoCalculoDto calculo = objetivos.calcular(b.getTipoCarga(), j.getPalas(), j.getGruas());
    if (j.getObjetivoT() == null || manosCorregidas) j.setObjetivoT(calculo.objetivoT());

    j.setRealT(req.realT());
    j.setEstado(EstadoJornada.CERRADA);
    j.setCerradaEn(OffsetDateTime.now());
    if (req.nota() != null) {
      String nota = req.nota().trim();
      j.setNota(nota.isEmpty() ? null : nota);
    }
    if (usuario != null) {
      usuarios.findById(usuario.id()).ifPresent(j::setCerradaPor);
    }
    // saveAndFlush y no save: el recálculo del histórico de más abajo agrega con una
    // consulta nativa, que no ve lo que siga pendiente en el contexto de persistencia.
    // Sin el flush, la jornada que se acaba de cerrar no contaría para su propio material.
    Jornada guardada = jornadas.saveAndFlush(j);

    // El cierre es lo único que mueve el ritmo real, así que es aquí donde se refresca
    // el fin proyectado que queda persistido en el buque.
    refrescarFinProyectado(b);

    // Esta jornada ya es histórico: entra en la media de rendimiento de su material y
    // mejora los objetivos de las siguientes. Sin esto, `rendimiento_material` se quedaba
    // congelado con lo que sembró la migración y el sistema nunca aprendía nada de lo que
    // iba pasando en el muelle.
    //
    // No afecta a lo ya cerrado: el objetivo contra el que se midió el cumplimiento queda
    // guardado en cada fila. Solo se mueven las estimaciones futuras.
    objetivos.recalcularDesdeHistorico();

    return JornadaDto.from(guardada, calculo);
  }

  // ── Plan y objetivos ────────────────────────────────────────────────────────

  @Override
  @Transactional
  public void asegurarPlan(Buque b) {
    boolean cambia = false;

    if (b.getFechaInicioDescarga() == null) {
      // El ETA de atraque si se conoce; si no, ahora. Es el origen del calendario.
      b.setFechaInicioDescarga(b.getEtaInicio() != null ? b.getEtaInicio() : OffsetDateTime.now());
      cambia = true;
    }

    // El fin previsto se fija UNA vez, en cuanto hay con qué calcularlo. El buque se crea
    // antes de que el front asigne las manos, así que "al dar de alta" en la práctica es
    // "la primera vez que existen material, total y manos".
    if (b.getFinPrevisto() == null && b.getTotalTon() != null && b.getTotalTon() > 0) {
      int[] plantilla = manosPlantilla(b.getId(), jornadasDia(b));
      ObjetivoCalculoDto calculo = objetivos.calcular(b.getTipoCarga(), plantilla[0], plantilla[1]);
      Double objetivo = calculo.objetivoT();
      if (objetivo != null && objetivo > 0) {
        int necesarias = (int) Math.ceil(b.getTotalTon() / objetivo);
        CalendarioJornadas.Posicion fin =
            CalendarioJornadas.fin(inicioDescarga(b), jornadasDia(b), necesarias);
        if (fin != null) {
          b.setFinPrevisto(aOffset(fin.fin()));
          cambia = true;
        }
      }
    }

    if (cambia) buques.save(b);
  }

  @Override
  @Transactional
  public void recalcularObjetivosAbiertos(Long buqueId) {
    Buque b = buques.findById(buqueId).orElse(null);
    if (b == null) return;
    int jornadasDia = jornadasDia(b);

    for (Jornada j : jornadas.findByBuqueIdOrderByNumeroAsc(buqueId)) {
      if (j.estaCerrada()) continue; // lo ya cerrado no se toca

      if (!j.isManosFijadas()) {
        // Solo heredan del plan las jornadas que nadie ha tocado. Si alguien declaró las
        // manos de un turno concreto, ese dato vale más que la plantilla y se respeta.
        int[] plantilla = manosSlot(buqueId, j.getFranjaHoraria().indice() + 1, jornadasDia);
        j.setPalas(plantilla[0]);
        j.setGruas(plantilla[1]);
      }
      // El objetivo se rehace siempre con las manos que tenga la jornada: si cambió el
      // rendimiento del material, también cambia el objetivo de las jornadas fijadas.
      j.setObjetivoT(objetivos.calcular(b.getTipoCarga(), j.getPalas(), j.getGruas()).objetivoT());
      jornadas.save(j);
    }
    asegurarPlan(b);
  }

  @Override
  @Transactional
  public JornadaDto fijarManos(Long buqueId, ManosJornadaRequest req) {
    Buque b = exigirBuque(buqueId);
    FranjaHoraria franja = parsearFranja(req.franja());
    LocalDate fecha = req.fecha() != null ? req.fecha() : fechaOperativa(ahora(), franja);

    Jornada j = jornadas.findByBuqueIdAndFechaAndFranjaHoraria(buqueId, fecha, franja)
        .orElseGet(() -> nueva(b, fecha, franja, jornadas.maxNumero(buqueId) + 1));

    if (j.estaCerrada()) {
      throw ApiException.conflict(
          "La jornada ya está cerrada: sus manos son las que midieron el cumplimiento y no se pueden cambiar.");
    }

    if (req.palas() != null) j.setPalas(Math.max(0, req.palas()));
    if (req.gruas() != null) j.setGruas(Math.max(0, req.gruas()));
    j.setManosFijadas(true);

    ObjetivoCalculoDto calculo = objetivos.calcular(b.getTipoCarga(), j.getPalas(), j.getGruas());
    j.setObjetivoT(calculo.objetivoT());
    return JornadaDto.from(jornadas.save(j), calculo);
  }

  // ── Internos ────────────────────────────────────────────────────────────────

  /** Jornada que corre ahora mismo, persistida o calculada al vuelo. null si no hay. */
  private JornadaDto jornadaActiva(Buque b, int jornadasDia, List<Jornada> todas) {
    LocalDateTime ahora = ahora();
    FranjaHoraria franja = FranjaHoraria.de(ahora.toLocalTime());
    if (franja.indice() >= jornadasDia) {
      return null; // franja fuera del turno del buque (madrugada trabajando 3 jornadas/día)
    }
    LocalDate fecha = fechaOperativa(ahora, franja);

    Jornada existente = todas.stream()
        .filter(j -> j.getFecha().equals(fecha) && j.getFranjaHoraria() == franja)
        .findFirst()
        .orElse(null);

    if (existente != null) {
      ObjetivoCalculoDto calculo =
          objetivos.calcular(b.getTipoCarga(), existente.getPalas(), existente.getGruas());
      JornadaDto dto = JornadaDto.from(existente, calculo);
      if (existente.estaCerrada()) return dto;
      // Marcar EN_CURSO es cosa de la vista, no un cambio que deba persistirse: la
      // entidad está gestionada y tocarla aquí ensuciaría la sesión de una consulta.
      return new JornadaDto(dto.id(), dto.numero(), dto.fecha(), dto.franja(), dto.rango(),
          dto.inicio(), dto.fin(), dto.palas(), dto.gruas(), dto.manosFijadas(),
          dto.objetivoT() != null ? dto.objetivoT() : calculo.objetivoT(),
          null, EstadoJornada.EN_CURSO.name(), null, null, null, null, calculo);
    }

    // Todavía no existe en la BD: se calcula al vuelo con la plantilla de manos. Solo se
    // materializa cuando alguien la cierre, así una consulta nunca escribe.
    int[] plantilla = manosSlot(b.getId(), franja.indice() + 1, jornadasDia);
    ObjetivoCalculoDto calculo = objetivos.calcular(b.getTipoCarga(), plantilla[0], plantilla[1]);
    return new JornadaDto(
        null, jornadas.maxNumero(b.getId()) + 1, fecha, franja.name(), franja.rango(),
        franja.inicioEn(fecha), franja.finEn(fecha), plantilla[0], plantilla[1], false,
        calculo.objetivoT(), null, EstadoJornada.EN_CURSO.name(), null, null, null, null, calculo);
  }

  /** Reconstruye el plan original a partir del fin previsto, que es lo único guardado. */
  private FinDescargaDto previsto(Buque b, LocalDateTime inicio, int jornadasDia) {
    if (b.getFinPrevisto() == null) return null;
    LocalDateTime fin = aLocal(b.getFinPrevisto());
    int totales = CalendarioJornadas.contar(inicio, jornadasDia, fin);
    if (totales <= 0) return null;
    return FinDescargaDto.de(CalendarioJornadas.avanzar(
        CalendarioJornadas.primera(inicio, jornadasDia), totales, jornadasDia), totales);
  }

  /**
   * Fin proyectado con el ritmo real. Se cuenta desde la jornada que corre ahora, no
   * desde el inicio de la descarga: las jornadas ya cerradas son pasado.
   */
  private FinDescargaDto proyectar(Buque b, LocalDateTime inicio, int jornadasDia,
                                   long cerradas, Integer restantes) {
    if (cerradas == 0 || restantes == null) return null;

    if (restantes == 0) {
      // Ya está todo descargado: el fin es el de la última jornada cerrada.
      List<Jornada> hechas = jornadas.findByBuqueIdAndEstadoOrderByNumeroAsc(b.getId(), EstadoJornada.CERRADA);
      if (hechas.isEmpty()) return null;
      Jornada ultima = hechas.get(hechas.size() - 1);
      return new FinDescargaDto(ultima.fin(), ultima.getFecha(),
          ultima.getFranjaHoraria().name(), ultima.getFranjaHoraria().rango(),
          ultima.getNumero(), (int) cerradas);
    }

    CalendarioJornadas.Posicion desde = CalendarioJornadas.primera(ahora(), jornadasDia);
    CalendarioJornadas.Posicion fin = CalendarioJornadas.avanzar(desde, restantes, jornadasDia);
    // El total del plan proyectado es lo ya hecho más lo que queda: es lo comparable
    // contra el número de jornadas que preveía el plan original.
    return FinDescargaDto.de(fin, (int) cerradas + restantes);
  }

  /** Recalcula y persiste {@code buque.fin_proyectado} tras un cierre. */
  private void refrescarFinProyectado(Buque b) {
    long cerradas = jornadas.contarCerradas(b.getId());
    double descargado = jornadas.realAcumulado(b.getId());
    Double total = b.getTotalTon();

    if (cerradas == 0 || total == null || total <= 0) {
      b.setFinProyectado(null);
      buques.save(b);
      return;
    }
    double ritmo = descargado / cerradas;
    double pendiente = Math.max(0, total - descargado);
    // Misma regla que en /seguimiento: se proyecta el objetivo de la jornada actual
    // corregido por el cumplimiento, no el ritmo real a secas.
    List<Jornada> todas = jornadas.findByBuqueIdOrderByNumeroAsc(b.getId());
    JornadaDto activa = jornadaActiva(b, jornadasDia(b), todas);
    Integer restantes = jornadasRestantes(todas, activa, pendiente, ritmo);

    FinDescargaDto proyectado = proyectar(b, inicioDescarga(b), jornadasDia(b), cerradas, restantes);
    b.setFinProyectado(proyectado != null ? aOffset(proyectado.fin()) : null);
    buques.save(b);
  }

  private Jornada nueva(Buque b, LocalDate fecha, FranjaHoraria franja, int numero) {
    Jornada j = new Jornada();
    j.setBuque(b);
    j.setFecha(fecha);
    j.setFranjaHoraria(franja);
    j.setNumero(numero);
    j.setEstado(EstadoJornada.PLANIFICADA);
    return j;
  }

  /** Convierte el nombre de franja que llega del cliente al enum, o falla con 400. */
  private static FranjaHoraria parsearFranja(String franja) {
    try {
      return FranjaHoraria.valueOf(franja.trim().toUpperCase(Locale.ROOT));
    } catch (IllegalArgumentException | NullPointerException e) {
      throw ApiException.badRequest("Franja horaria no válida: " + franja);
    }
  }

  /** Franja indicada en la petición o, si no viene, la que corre ahora. */
  private FranjaHoraria franjaPedida(CierreJornadaRequest req, int jornadasDia) {
    if (req.franja() != null && !req.franja().isBlank()) {
      return parsearFranja(req.franja());
    }
    FranjaHoraria actual = FranjaHoraria.de(ahora().toLocalTime());
    if (actual.indice() >= jornadasDia) {
      throw ApiException.badRequest(
          "Ahora mismo no hay jornada en curso para este buque (trabaja "
              + jornadasDia + " jornadas/día). Indica la franja que quieres cerrar.");
    }
    return actual;
  }

  /**
   * Fecha operativa de una franja a partir del reloj: la madrugada del día D se trabaja
   * en el día natural D+1, así que hay que retroceder uno.
   */
  private static LocalDate fechaOperativa(LocalDateTime momento, FranjaHoraria franja) {
    return franja == FranjaHoraria.MADRUGADA
        ? momento.toLocalDate().minusDays(1)
        : momento.toLocalDate();
  }

  /** Palas y grúas de la plantilla para una franja concreta. {@code [palas, gruas]}. */
  private int[] manosSlot(Long buqueId, int slot, int jornadasDia) {
    int palas = 0, gruas = 0;
    boolean encontrado = false;
    for (ManoJornada m : manos.findByBuqueIdOrderByJornadaAsc(buqueId)) {
      if (!m.getJornada().equals(slot)) continue;
      encontrado = true;
      if (m.getTipo() == TipoMano.PALA) palas = m.getCantidad();
      else gruas = m.getCantidad();
    }
    // Sin plantilla para esa franja se usa la media del buque: es mejor estimación que 0,
    // que dejaría el objetivo a cero por la fórmula multiplicativa.
    return encontrado ? new int[]{palas, gruas} : manosPlantilla(buqueId, jornadasDia);
  }

  /** Media de palas y grúas de la plantilla del buque. {@code [palas, gruas]}. */
  private int[] manosPlantilla(Long buqueId, int jornadasDia) {
    List<ManoJornada> plantilla = manos.findByBuqueIdOrderByJornadaAsc(buqueId);
    if (plantilla.isEmpty()) return new int[]{0, 0};

    List<Integer> slots = new ArrayList<>();
    int palas = 0, gruas = 0;
    for (ManoJornada m : plantilla) {
      if (m.getJornada() > jornadasDia) continue; // franja que este buque no trabaja
      if (!slots.contains(m.getJornada())) slots.add(m.getJornada());
      if (m.getTipo() == TipoMano.PALA) palas += m.getCantidad();
      else gruas += m.getCantidad();
    }
    int n = Math.max(1, slots.size());
    return new int[]{Math.round((float) palas / n), Math.round((float) gruas / n)};
  }

  private Buque exigirBuque(Long buqueId) {
    return buques.findById(buqueId)
        .orElseThrow(() -> ApiException.notFound("Buque no encontrado"));
  }

  private static int jornadasDia(Buque b) {
    Integer jd = b.getJornadasDiarias();
    return jd != null && jd == 3 ? 3 : 4;
  }

  private LocalDateTime inicioDescarga(Buque b) {
    return b.getFechaInicioDescarga() != null ? aLocal(b.getFechaInicioDescarga()) : ahora();
  }

  /** Aislado en un método para poder fijar el reloj en los tests. */
  LocalDateTime ahora() {
    return LocalDateTime.now();
  }

  private static LocalDateTime aLocal(OffsetDateTime t) {
    return t.atZoneSameInstant(ZoneId.systemDefault()).toLocalDateTime();
  }

  private static OffsetDateTime aOffset(LocalDateTime t) {
    return t.atZone(ZoneId.systemDefault()).toOffsetDateTime();
  }

  private static Double redondear(double v) {
    return Math.round(v * 100.0) / 100.0;
  }
}
