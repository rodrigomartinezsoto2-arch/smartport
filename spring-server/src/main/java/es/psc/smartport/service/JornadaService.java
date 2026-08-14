package es.psc.smartport.service;

import es.psc.smartport.dto.AuthUser;
import es.psc.smartport.dto.CierreJornadaRequest;
import es.psc.smartport.dto.JornadaDto;
import es.psc.smartport.dto.ManosJornadaRequest;
import es.psc.smartport.dto.SeguimientoBuqueDto;
import es.psc.smartport.model.Buque;

import java.util.List;

/** Seguimiento de la descarga por jornadas, con cierre manual de toneladas. */
public interface JornadaService {

  /** Jornadas del buque en orden, incluidas las ya cerradas. */
  List<JornadaDto> listar(Long buqueId);

  /** Estado completo: avance, ritmo, jornada activa y las dos fechas de fin. */
  SeguimientoBuqueDto seguimiento(Long buqueId);

  /**
   * Cierra una jornada con las toneladas realmente descargadas. Es la única entrada de
   * datos reales del módulo: actualiza el acumulado, el ritmo y el fin proyectado.
   */
  JornadaDto cerrar(Long buqueId, CierreJornadaRequest req, AuthUser usuario);

  /**
   * Fija el inicio de descarga y el fin previsto la primera vez que hay datos para
   * calcularlos. No los recalcula después: el fin previsto es la referencia fija contra
   * la que se mide la desviación.
   */
  void asegurarPlan(Buque buque);

  /**
   * Recalcula el objetivo de las jornadas aún no cerradas del buque. Se llama al cambiar
   * la plantilla: mover un stepper cambia el objetivo de lo que queda por trabajar, nunca
   * el de lo ya cerrado ni el de las jornadas con las manos declaradas a mano.
   */
  void recalcularObjetivosAbiertos(Long buqueId);

  /**
   * Declara las manos de una jornada concreta, que no tienen por qué ser las del plan.
   * La marca como fijada: a partir de ahí la plantilla deja de mandar sobre ella.
   */
  JornadaDto fijarManos(Long buqueId, ManosJornadaRequest req);
}
