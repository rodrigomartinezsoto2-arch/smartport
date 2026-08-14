package es.psc.smartport.service.impl;

import es.psc.smartport.dto.MuelleMaterialDto;
import es.psc.smartport.dto.SalidasMaterialDto;
import es.psc.smartport.model.Estancia;
import es.psc.smartport.model.FranjaHoraria;
import es.psc.smartport.repository.EstanciaRepository;
import es.psc.smartport.repository.JornadaRepository;
import es.psc.smartport.service.OperacionesService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/**
 * Agregados del dashboard de operaciones a partir de movimientos reales.
 *
 * <p><b>Unidades.</b> Las básculas pesan en kilos y todo lo demás del módulo (jornadas,
 * total del buque, objetivos) va en toneladas. La conversión se hace aquí, en un único
 * sitio y explícita, en vez de sumar kilos sobre toneladas como si fueran lo mismo.
 */
@Service
public class OperacionesServiceImpl implements OperacionesService {

  /** Las básculas dan kilos; el resto del módulo habla en toneladas. */
  private static final double KG_POR_TONELADA = 1000.0;

  /** Franjas en orden de trabajo, las mismas que usan las jornadas. */
  private static final List<FranjaHoraria> FRANJAS = List.of(
      FranjaHoraria.MADRUGADA, FranjaHoraria.MANANA, FranjaHoraria.TARDE, FranjaHoraria.NOCHE);

  private final EstanciaRepository estancias;
  private final JornadaRepository jornadas;

  public OperacionesServiceImpl(EstanciaRepository estancias, JornadaRepository jornadas) {
    this.estancias = estancias;
    this.jornadas = jornadas;
  }

  @Override
  @Transactional(readOnly = true)
  public SalidasMaterialDto salidas(LocalDate fecha) {
    LocalDate dia = fecha != null ? fecha : LocalDate.now();
    OffsetDateTime desde = dia.atStartOfDay(ZoneId.systemDefault()).toOffsetDateTime();
    OffsetDateTime hasta = desde.plusDays(1);

    // material -> toneladas por franja (índice de FRANJAS)
    Map<String, double[]> porMaterial = new LinkedHashMap<>();
    Map<String, LinkedHashSet<String>> clientes = new LinkedHashMap<>();
    double total = 0;
    int camiones = 0;

    for (Estancia e : estancias.salidasDesde(desde)) {
      if (!e.getSalidaEn().isBefore(hasta)) continue; // fuera del día pedido
      double toneladas = (e.getPesoSalida() - e.getPesoEntrada()) / KG_POR_TONELADA;
      if (toneladas <= 0) continue;

      String material = e.getMaterial() != null ? e.getMaterial().getNombre() : "Sin material";
      int franja = indiceFranja(e.getSalidaEn());

      porMaterial.computeIfAbsent(material, k -> new double[FRANJAS.size()])[franja] += toneladas;
      if (e.getCliente() != null && !e.getCliente().isBlank()) {
        clientes.computeIfAbsent(material, k -> new LinkedHashSet<>()).add(e.getCliente());
      }
      total += toneladas;
      camiones++;
    }

    List<SalidasMaterialDto.Serie> series = porMaterial.entrySet().stream()
        .map(en -> new SalidasMaterialDto.Serie(
            en.getKey(),
            List.copyOf(clientes.getOrDefault(en.getKey(), new LinkedHashSet<>())),
            redondearLista(en.getValue())))
        // El material que más ha salido, primero.
        .sorted(Comparator.comparingDouble(
            (SalidasMaterialDto.Serie s) -> s.toneladas().stream().mapToDouble(Double::doubleValue).sum())
            .reversed())
        .toList();

    return new SalidasMaterialDto(dia,
        FRANJAS.stream().map(FranjaHoraria::rango).toList(),
        series, redondear(total), camiones);
  }

  @Override
  @Transactional(readOnly = true)
  public MuelleMaterialDto muelle() {
    // Lo que ha entrado al muelle: partes de jornada cerrados, ya en toneladas.
    Map<String, double[]> porMaterial = new LinkedHashMap<>();
    for (Object[] fila : jornadas.descargadoPorMaterial()) {
      String material = (String) fila[0];
      if (material == null) continue;
      porMaterial.computeIfAbsent(clave(material), k -> new double[]{0, 0})[0] += num(fila[1]);
    }

    // Lo que ha salido: todo lo que se han llevado los camiones, desde siempre.
    for (Estancia e : estancias.salidasDesde(OffsetDateTime.now().minusYears(50))) {
      double toneladas = (e.getPesoSalida() - e.getPesoEntrada()) / KG_POR_TONELADA;
      if (toneladas <= 0 || e.getMaterial() == null) continue;
      porMaterial.computeIfAbsent(clave(e.getMaterial().getNombre()), k -> new double[]{0, 0})[1] += toneladas;
    }

    List<MuelleMaterialDto.Linea> lineas = new ArrayList<>();
    double total = 0;
    for (Map.Entry<String, double[]> en : porMaterial.entrySet()) {
      double descargado = en.getValue()[0];
      double retirado = en.getValue()[1];
      // Nunca negativo: si se han llevado más de lo que consta descargado, el desfase es
      // de los partes, no un montón negativo en el muelle.
      double enMuelle = Math.max(0, descargado - retirado);
      lineas.add(new MuelleMaterialDto.Linea(en.getKey(),
          redondear(descargado), redondear(retirado), redondear(enMuelle)));
      total += enMuelle;
    }
    lineas.sort(Comparator.comparingDouble(MuelleMaterialDto.Linea::enMuelleT).reversed());

    return new MuelleMaterialDto(lineas, redondear(total));
  }

  /** Índice de la franja en la que cae ese momento, dentro de {@link #FRANJAS}. */
  private static int indiceFranja(OffsetDateTime momento) {
    FranjaHoraria f = FranjaHoraria.de(momento.atZoneSameInstant(ZoneId.systemDefault()).toLocalTime());
    int i = FRANJAS.indexOf(f);
    return i >= 0 ? i : 0;
  }

  /**
   * Nombre de material normalizado para cruzar dos orígenes que no comparten catálogo:
   * {@code buque.tipo_carga} es texto libre y el material de la estancia viene del
   * catálogo. Sin esto, "Clinker" y "clinker" serían montones distintos.
   */
  private static String clave(String material) {
    String limpio = material.trim();
    return limpio.isEmpty() ? "Sin material"
        : Character.toUpperCase(limpio.charAt(0)) + limpio.substring(1).toLowerCase();
  }

  private static List<Double> redondearLista(double[] valores) {
    List<Double> out = new ArrayList<>(valores.length);
    for (double v : valores) out.add(redondear(v));
    return out;
  }

  private static double redondear(double v) {
    return Math.round(v * 100.0) / 100.0;
  }

  private static double num(Object o) {
    return o == null ? 0 : ((Number) o).doubleValue();
  }
}
