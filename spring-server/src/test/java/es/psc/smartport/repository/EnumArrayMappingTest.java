package es.psc.smartport.repository;

import es.psc.smartport.model.Alarma;
import es.psc.smartport.model.Buque;
import es.psc.smartport.model.EstadoCamion;
import es.psc.smartport.model.Estancia;
import es.psc.smartport.model.Inspeccion;
import es.psc.smartport.model.InspeccionZona;
import es.psc.smartport.model.Rol;
import es.psc.smartport.model.SeveridadAlarma;
import es.psc.smartport.model.SeveridadDano;
import es.psc.smartport.model.TipoAlarma;
import es.psc.smartport.model.TipoCamion;
import es.psc.smartport.model.Usuario;
import es.psc.smartport.support.AbstractRepositoryTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import java.time.OffsetDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifica el mapeo de los tipos especiales de PostgreSQL contra la BD real:
 * enums nativos ({@code @JdbcTypeCode(NAMED_ENUM)}) y arrays {@code TEXT[]}.
 * Ida y vuelta (persist → clear → find) sin castings manuales.
 */
class EnumArrayMappingTest extends AbstractRepositoryTest {

  @Autowired private TestEntityManager em;

  @Test
  @DisplayName("enums nativos de estancia (estado_camion, tipo_camion) → ida y vuelta")
  void enumsEstancia_idaYVuelta() {
    Estancia e = new Estancia();
    e.setMatricula("TEST-ENUM");
    e.setTipo(TipoCamion.CISTERNA);
    e.setEstado(EstadoCamion.ESPERANDO_PALA);
    Long id = em.persistAndGetId(e, Long.class);
    em.flush();
    em.clear();

    Estancia leida = em.find(Estancia.class, id);
    assertThat(leida.getTipo()).isEqualTo(TipoCamion.CISTERNA);
    assertThat(leida.getEstado()).isEqualTo(EstadoCamion.ESPERANDO_PALA);
  }

  @Test
  @DisplayName("enums nativos de alarma (tipo_alarma, severidad_alarma) → ida y vuelta")
  void enumsAlarma_idaYVuelta() {
    Alarma a = new Alarma();
    a.setClave("TEST-ENUM-ALARMA");
    a.setTipo(TipoAlarma.STOCK_MINIMO);
    a.setSeveridad(SeveridadAlarma.CRITICA);
    a.setTitulo("Stock crítico");
    Long id = em.persistAndGetId(a, Long.class);
    em.flush();
    em.clear();

    Alarma leida = em.find(Alarma.class, id);
    assertThat(leida.getTipo()).isEqualTo(TipoAlarma.STOCK_MINIMO);
    assertThat(leida.getSeveridad()).isEqualTo(SeveridadAlarma.CRITICA);
  }

  @Test
  @DisplayName("array TEXT[] de inspeccion_zona.partes → se guarda y recupera como List<String>")
  void arrayPartes_idaYVuelta() {
    Buque buque = new Buque();
    buque.setNombre("Buque Array");
    em.persist(buque);

    Usuario usuario = new Usuario();
    usuario.setEmail("array@test.es");
    usuario.setNombre("Array Test");
    usuario.setPasswordHash("$2a$10$hash");
    usuario.setRol(Rol.OPERARIO);
    em.persist(usuario);

    Inspeccion insp = new Inspeccion();
    insp.setBuque(buque);
    insp.setUsuario(usuario);
    insp.setTitulo("Insp Array");
    insp.setFecha(OffsetDateTime.now());
    em.persist(insp);

    InspeccionZona zona = new InspeccionZona();
    zona.setInspeccion(insp);
    zona.setZona("Casco");
    zona.setSeveridad(SeveridadDano.MODERADO);
    zona.setPartes(List.of("Amura", "Roda", "Mamparo"));
    Long id = em.persistAndGetId(zona, Long.class);
    em.flush();
    em.clear();

    InspeccionZona leida = em.find(InspeccionZona.class, id);
    assertThat(leida.getPartes()).containsExactly("Amura", "Roda", "Mamparo");
  }
}
