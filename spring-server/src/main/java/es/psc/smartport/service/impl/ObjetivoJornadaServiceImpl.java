package es.psc.smartport.service.impl;

import es.psc.smartport.dto.ObjetivoCalculoDto;
import es.psc.smartport.model.RendimientoMaterial;
import es.psc.smartport.repository.JornadaRepository;
import es.psc.smartport.repository.RendimientoMaterialRepository;
import es.psc.smartport.service.ObjetivoJornadaService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Objetivo de jornada por rendimiento del material escalado por las manos.
 *
 * <pre>
 *   objetivo = tJornadaBase(material) × factor(gruas, gruasRef) × factor(palas, palasRef)
 * </pre>
 *
 * <p><b>Rendimiento decreciente.</b> Cada mano adicional aporta un 85 % de lo que aportó
 * la anterior: la segunda pala no rinde como la primera porque se estorban en la bodega.
 * La capacidad de n manos es por tanto la serie geométrica
 *
 * <pre>
 *   capacidad(n) = 1 + 0,85 + 0,85² + … + 0,85ⁿ⁻¹ = (1 − 0,85ⁿ) / 0,15
 * </pre>
 *
 * y el factor de esa dimensión es {@code capacidad(n) / capacidad(referencia)}, de forma
 * que trabajar con las manos de referencia da factor 1 y deja el objetivo en la base.
 *
 * <p><b>Por qué un solo factor y no uno por tipo de mano.</b> La formulación natural sería
 * multiplicar dos factores, uno de palas y otro de grúas. No funciona con los datos que
 * hay: las referencias son <em>medias históricas</em>, no requisitos, y una media de
 * "1 grúa" obliga a decidir qué significa trabajar con 0. Anular el objetivo (factor 0)
 * da 0 T a un buque que está descargando; tratarlo como neutro (factor 1) hace que
 * poner la primera grúa no cambie nada, porque 0 y 1 dan lo mismo. Ninguna de las dos
 * es aceptable.
 *
 * <p>Por eso la cuadrilla se cuenta entera: {@code manos = palas + grúas}, igual que ya
 * hacía el estimador histórico de este proyecto. Así <em>cada</em> mano que se pone o se
 * quita mueve el objetivo, y con él las jornadas estimadas. La contrapartida asumida es
 * que una pala y una grúa cuentan igual; separarlas exigiría un rendimiento medido por
 * tipo de mano, que hoy no está en el histórico.
 *
 * <p>Sin ninguna mano el objetivo es 0: ahí el cero sí es la respuesta correcta.
 */
@Service
public class ObjetivoJornadaServiceImpl implements ObjetivoJornadaService {

  /** Lo que aporta cada mano adicional respecto a la anterior. */
  private static final double DECRECIMIENTO = 0.85;

  private final RendimientoMaterialRepository rendimientos;
  private final JornadaRepository jornadas;

  public ObjetivoJornadaServiceImpl(RendimientoMaterialRepository rendimientos,
                                    JornadaRepository jornadas) {
    this.rendimientos = rendimientos;
    this.jornadas = jornadas;
  }

  @Override
  @Transactional(readOnly = true)
  public ObjetivoCalculoDto calcular(String material, int palas, int gruas) {
    int p = Math.max(0, palas);
    int g = Math.max(0, gruas);

    RendimientoMaterial r = material == null ? null
        : rendimientos.findByMaterial(material).orElse(null);

    if (r != null) {
      return construir(r.getTJornadaBase(), r.getMaterial(), p, g,
          r.getPalasReferencia(), r.getGruasReferencia(),
          false, r.getFuente(), r.getNMuestras());
    }

    // Sin histórico del material: se presta la media de los demás y se marca como
    // estimado para que la UI lo distinga. Las referencias son las propias manos de la
    // jornada, así que los factores salen 1 y el objetivo es la base tal cual: es lo
    // único honesto cuando no se sabe con qué manos se midió.
    Double global = rendimientos.baseMediaGlobal();
    if (global == null || global <= 0) {
      return ObjetivoCalculoDto.sinDatos(p, g);
    }
    return construir(global, null, p, g, p, g, true, "GLOBAL", 0);
  }

  private ObjetivoCalculoDto construir(double base, String material, int palas, int gruas,
                                       Integer palasRef, Integer gruasRef,
                                       boolean estimado, String fuente, Integer nMuestras) {
    int manos = palas + gruas;
    int manosRef = (palasRef == null ? 0 : palasRef) + (gruasRef == null ? 0 : gruasRef);

    // Sin ninguna mano no hay jornada que planificar.
    if (manos <= 0) {
      return new ObjetivoCalculoDto(0.0, redondear(base), material, palas, gruas,
          palasRef, gruasRef, manos, manosRef, 0.0, estimado, fuente, nMuestras);
    }
    double f = factor(manos, manosRef);
    return new ObjetivoCalculoDto(
        redondear(base * f), redondear(base), material, palas, gruas,
        palasRef, gruasRef, manos, manosRef, redondear(f),
        estimado, fuente, nMuestras);
  }

  /**
   * Escala que aporta una cuadrilla de {@code n} manos frente a las {@code referencia}
   * con las que se midió la base, con rendimiento decreciente.
   *
   * <p>Referencia 0 → factor 1: no hay con qué comparar, así que la base se toma tal cual.
   */
  static double factor(int n, int referencia) {
    if (referencia <= 0) return 1.0;
    if (n <= 0) return 0.0;
    return capacidad(n) / capacidad(referencia);
  }

  /** Capacidad acumulada de n manos: 1 + 0,85 + 0,85² + … = (1 − 0,85ⁿ) / 0,15. */
  static double capacidad(int n) {
    return (1 - Math.pow(DECRECIMIENTO, n)) / (1 - DECRECIMIENTO);
  }

  private static Double redondear(double v) {
    return Math.round(v * 100.0) / 100.0;
  }

  @Override
  @Transactional
  public int recalcularDesdeHistorico() {
    int escritos = 0;
    for (Object[] fila : jornadas.ritmoPorMaterial()) {
      String material = (String) fila[0];
      double sumReal = num(fila[1]);
      long nMuestras = (long) num(fila[3]);
      if (material == null || nMuestras <= 0 || sumReal <= 0) continue;

      RendimientoMaterial r = rendimientos.findByMaterial(material)
          .orElseGet(RendimientoMaterial::new);
      // No se pisa lo que alguien haya introducido a mano: el histórico solo manda
      // sobre lo que el propio histórico escribió.
      if (r.getId() != null && "MANUAL".equals(r.getFuente())) continue;

      r.setMaterial(material);
      r.setTJornadaBase(sumReal / nMuestras);
      r.setPalasReferencia((int) Math.max(0, Math.round(num(fila[4]))));
      r.setGruasReferencia((int) Math.max(0, Math.round(num(fila[5]))));
      r.setNMuestras((int) nMuestras);
      r.setFuente("HISTORICO");
      rendimientos.save(r);
      escritos++;
    }
    return escritos;
  }

  private static double num(Object o) {
    return o == null ? 0 : ((Number) o).doubleValue();
  }
}
