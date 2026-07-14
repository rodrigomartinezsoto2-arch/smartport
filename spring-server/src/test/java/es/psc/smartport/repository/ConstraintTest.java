package es.psc.smartport.repository;

import es.psc.smartport.model.Alarma;
import es.psc.smartport.model.Almacen;
import es.psc.smartport.model.AlmacenStock;
import es.psc.smartport.model.Buque;
import es.psc.smartport.model.ManoJornada;
import es.psc.smartport.model.Material;
import es.psc.smartport.model.Rol;
import es.psc.smartport.model.SeveridadAlarma;
import es.psc.smartport.model.TipoAlarma;
import es.psc.smartport.model.TipoMano;
import es.psc.smartport.model.Usuario;
import es.psc.smartport.support.AbstractRepositoryTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Verifica que las restricciones de unicidad del esquema (V1__init.sql) se
 * aplican de verdad en PostgreSQL: al violar una, la capa de datos lanza
 * {@link DataIntegrityViolationException} (traducción Spring del error de la BD).
 */
class ConstraintTest extends AbstractRepositoryTest {

  @Autowired private UsuarioRepository usuarios;
  @Autowired private BuqueRepository buques;
  @Autowired private AlarmaRepository alarmas;
  @Autowired private AlmacenRepository almacenes;
  @Autowired private MaterialRepository materiales;
  @Autowired private ManoJornadaRepository manos;

  private Usuario usuario(String email) {
    Usuario u = new Usuario();
    u.setEmail(email);
    u.setNombre("Dup");
    u.setPasswordHash("$2a$10$hash");
    u.setRol(Rol.OPERARIO);
    return u;
  }

  @Test
  @DisplayName("email de usuario duplicado → DataIntegrityViolationException")
  void emailDuplicado() {
    usuarios.saveAndFlush(usuario("dup@test.es"));
    assertThatThrownBy(() -> usuarios.saveAndFlush(usuario("dup@test.es")))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  @DisplayName("IMO de buque duplicado → DataIntegrityViolationException")
  void imoDuplicado() {
    Buque b1 = new Buque();
    b1.setNombre("B1");
    b1.setImo("IMO-DUP-1");
    buques.saveAndFlush(b1);

    Buque b2 = new Buque();
    b2.setNombre("B2");
    b2.setImo("IMO-DUP-1");
    assertThatThrownBy(() -> buques.saveAndFlush(b2))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  @DisplayName("clave de alarma duplicada → DataIntegrityViolationException")
  void claveAlarmaDuplicada() {
    alarmas.saveAndFlush(alarma("CLAVE-DUP"));
    assertThatThrownBy(() -> alarmas.saveAndFlush(alarma("CLAVE-DUP")))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  @DisplayName("(almacen, material) duplicado en almacen_stock → DataIntegrityViolationException")
  void almacenStockDuplicado() {
    Almacen a = almacenes.saveAndFlush(almacen());
    Material m = materiales.saveAndFlush(new Material("MatDup", "t", 100.0));

    stockRepo.saveAndFlush(stock(a, m, 10.0));
    assertThatThrownBy(() -> stockRepo.saveAndFlush(stock(a, m, 20.0)))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  @DisplayName("(buque, jornada, tipo) duplicado en mano_jornada → DataIntegrityViolationException")
  void manoJornadaDuplicada() {
    Buque b = new Buque();
    b.setNombre("BManos");
    buques.saveAndFlush(b);

    manos.saveAndFlush(mano(b, 1, TipoMano.PALA));
    assertThatThrownBy(() -> manos.saveAndFlush(mano(b, 1, TipoMano.PALA)))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  // ── helpers ────────────────────────────────────────────────

  @Autowired private AlmacenStockRepository stockRepo;

  private Alarma alarma(String clave) {
    Alarma a = new Alarma();
    a.setClave(clave);
    a.setTipo(TipoAlarma.SISTEMA);
    a.setSeveridad(SeveridadAlarma.BAJA);
    a.setTitulo("Dup");
    return a;
  }

  private Almacen almacen() {
    Almacen a = new Almacen();
    a.setNombre("Almacén Dup");
    a.setTipo("Cubierto");
    return a;
  }

  private AlmacenStock stock(Almacen a, Material m, double cantidad) {
    AlmacenStock s = new AlmacenStock();
    s.setAlmacen(a);
    s.setMaterial(m);
    s.setCantidad(cantidad);
    return s;
  }

  private ManoJornada mano(Buque b, int jornada, TipoMano tipo) {
    ManoJornada m = new ManoJornada();
    m.setBuque(b);
    m.setJornada(jornada);
    m.setTipo(tipo);
    m.setCantidad(2);
    return m;
  }
}
