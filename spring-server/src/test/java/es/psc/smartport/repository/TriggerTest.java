package es.psc.smartport.repository;

import es.psc.smartport.model.Alarma;
import es.psc.smartport.model.SeveridadAlarma;
import es.psc.smartport.model.TipoAlarma;
import es.psc.smartport.support.AbstractRepositoryTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifica el trigger {@code trg_alarma_actualizada_en}: cada UPDATE de una fila
 * de {@code alarma} refresca {@code actualizada_en}.
 *
 * <p>Se ejecuta SIN la transacción de test ({@code NOT_SUPPORTED}) para que el
 * insert y el update ocurran en transacciones distintas: {@code now()} en
 * PostgreSQL es constante dentro de una transacción, así que sin esto ambos
 * timestamps serían idénticos. Al no haber rollback, se limpia la fila al final.
 */
class TriggerTest extends AbstractRepositoryTest {

  @Autowired private AlarmaRepository alarmas;

  @Test
  @Transactional(propagation = Propagation.NOT_SUPPORTED)
  @DisplayName("UPDATE de alarma → el trigger actualiza actualizada_en")
  void updateAlarma_refrescaActualizadaEn() throws InterruptedException {
    Alarma a = new Alarma();
    a.setClave("TRK-TRIGGER");
    a.setTipo(TipoAlarma.CAMION_TIEMPO);
    a.setSeveridad(SeveridadAlarma.MEDIA);
    a.setTitulo("Título inicial");
    Long id = alarmas.save(a).getId();

    try {
      OffsetDateTime antes = alarmas.findById(id).orElseThrow().getActualizadaEn();
      assertThat(antes).isNotNull();

      Thread.sleep(10); // asegura otro instante de reloj entre transacciones

      Alarma cargada = alarmas.findById(id).orElseThrow();
      cargada.setTitulo("Título modificado");
      alarmas.save(cargada); // UPDATE en su propia transacción → dispara el trigger

      OffsetDateTime despues = alarmas.findById(id).orElseThrow().getActualizadaEn();
      assertThat(despues).isAfter(antes);
    } finally {
      alarmas.deleteById(id);
    }
  }
}
