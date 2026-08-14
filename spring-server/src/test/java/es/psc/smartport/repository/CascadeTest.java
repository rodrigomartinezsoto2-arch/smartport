package es.psc.smartport.repository;

import es.psc.smartport.model.Alarma;
import es.psc.smartport.model.Buque;
import es.psc.smartport.model.Estancia;
import es.psc.smartport.model.FranjaHoraria;
import es.psc.smartport.model.Inspeccion;
import es.psc.smartport.model.InspeccionZona;
import es.psc.smartport.model.Jornada;
import es.psc.smartport.model.ManoJornada;
import es.psc.smartport.model.Rol;
import es.psc.smartport.model.SeveridadAlarma;
import es.psc.smartport.model.SeveridadDano;
import es.psc.smartport.model.TipoAlarma;
import es.psc.smartport.model.TipoMano;
import es.psc.smartport.model.Usuario;
import es.psc.smartport.support.AbstractRepositoryTest;
// AlarmaRepository no hace falta: la alarma se recupera con TestEntityManager.find
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import java.time.LocalDate;
import java.time.OffsetDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/** Verifica el comportamiento de borrado (CASCADE y SET NULL) definido en V1__init.sql. */
class CascadeTest extends AbstractRepositoryTest {

  @Autowired private TestEntityManager em;
  @Autowired private BuqueRepository buques;
  @Autowired private JornadaRepository jornadas;
  @Autowired private ManoJornadaRepository manos;
  @Autowired private InspeccionRepository inspecciones;
  @Autowired private EstanciaRepository estancias;

  @Test
  @DisplayName("borrar buque → sus jornadas y mano_jornada se borran en cascada")
  void borrarBuque_cascadaHijos() {
    Buque b = new Buque();
    b.setNombre("Buque Cascade");
    em.persist(b);

    Jornada j = new Jornada();
    j.setBuque(b);
    j.setNumero(1);
    j.setFranjaHoraria(FranjaHoraria.MANANA);
    j.setFecha(LocalDate.now());
    em.persist(j);

    ManoJornada m = new ManoJornada();
    m.setBuque(b);
    m.setJornada(1);
    m.setTipo(TipoMano.PALA);
    m.setCantidad(2);
    em.persist(m);
    em.flush();
    Long buqueId = b.getId();

    buques.delete(b);
    em.flush();
    em.clear();

    assertThat(jornadas.findByBuqueIdOrderByNumeroAsc(buqueId)).isEmpty();
    assertThat(manos.findByBuqueIdAndJornadaAndTipo(buqueId, 1, TipoMano.PALA)).isEmpty();
  }

  @Test
  @DisplayName("borrar inspección → sus zonas se borran en cascada")
  void borrarInspeccion_cascadaZonas() {
    Buque b = new Buque();
    b.setNombre("Buque Insp");
    em.persist(b);
    Usuario u = new Usuario();
    u.setEmail("cascade@test.es");
    u.setNombre("C");
    u.setPasswordHash("$2a$10$hash");
    u.setRol(Rol.OPERARIO);
    em.persist(u);

    Inspeccion insp = new Inspeccion();
    insp.setBuque(b);
    insp.setUsuario(u);
    insp.setFecha(OffsetDateTime.now());
    em.persist(insp);

    InspeccionZona zona = new InspeccionZona();
    zona.setInspeccion(insp);
    zona.setZona("Casco");
    zona.setSeveridad(SeveridadDano.LEVE);
    em.persist(zona);
    em.flush();
    Long zonaId = zona.getId();

    inspecciones.delete(insp);
    em.flush();
    em.clear();

    assertThat(em.find(InspeccionZona.class, zonaId)).isNull();
  }

  @Test
  @DisplayName("borrar estancia con alarma → la alarma sobrevive con estancia_id = NULL (SET NULL)")
  void borrarEstancia_alarmaSetNull() {
    Estancia e = new Estancia();
    e.setMatricula("TEST-DEL");
    em.persist(e);

    Alarma a = new Alarma();
    a.setClave("TRK-DEL");
    a.setTipo(TipoAlarma.CAMION_TIEMPO);
    a.setSeveridad(SeveridadAlarma.MEDIA);
    a.setTitulo("t");
    a.setEstancia(e);
    em.persist(a);
    em.flush();
    Long alarmaId = a.getId();
    Long estanciaId = e.getId();

    estancias.deleteById(estanciaId);
    em.flush();
    em.clear();

    Alarma sobrevive = em.find(Alarma.class, alarmaId);
    assertThat(sobrevive).isNotNull();
    assertThat(sobrevive.getEstancia()).isNull();
  }
}
