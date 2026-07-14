package es.psc.smartport.support;

import es.psc.smartport.model.Almacen;
import es.psc.smartport.model.AlmacenStock;
import es.psc.smartport.model.Buque;
import es.psc.smartport.model.Campa;
import es.psc.smartport.model.CampaStock;
import es.psc.smartport.model.EstadoBuque;
import es.psc.smartport.model.EstadoCamion;
import es.psc.smartport.model.Estancia;
import es.psc.smartport.model.Maquinaria;
import es.psc.smartport.model.Material;
import es.psc.smartport.model.Rol;
import es.psc.smartport.model.TipoCamion;
import es.psc.smartport.model.Usuario;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Fábrica de entidades válidas mínimas para los tests, sin repetir literales.
 * Devuelve entidades SIN persistir (id = null); el test las guarda con el
 * repositorio o el EntityManager según necesite.
 *
 * <p>Nota importante: {@code Estancia.entradaEn} es {@code insertable=false}
 * (lo pone la BD con {@code DEFAULT now()}). Para tests que necesiten retrasar
 * la entrada en BD hay que hacerlo con SQL nativo tras insertar; en tests
 * unitarios (objeto en memoria) basta con {@code setEntradaEn(...)}.
 */
public final class TestDataFactory {

  public static final PasswordEncoder ENCODER = new BCryptPasswordEncoder();

  private TestDataFactory() {
  }

  // ── Usuario ────────────────────────────────────────────────

  public static Usuario usuario(String email, String rawPassword, Rol rol) {
    Usuario u = new Usuario();
    u.setEmail(email);
    u.setNombre("Test " + rol.name());
    u.setPasswordHash(ENCODER.encode(rawPassword));
    u.setRol(rol);
    u.setActivo(true);
    return u;
  }

  public static Usuario usuario(Rol rol) {
    return usuario(rol.name().toLowerCase() + "@test.es", rol.name().toLowerCase() + "123", rol);
  }

  // ── Buque ──────────────────────────────────────────────────

  public static Buque buque(String nombre, String imo) {
    Buque b = new Buque();
    b.setNombre(nombre);
    b.setImo(imo);
    b.setBandera("España");
    b.setEslora(180.0);
    b.setManga(28.0);
    b.setCalado(10.5);
    b.setTipoCarga("Cereal");
    b.setEstado(EstadoBuque.OPERATIVO);
    b.setJornadasDiarias(4);
    return b;
  }

  // ── Material / almacenes / campas ──────────────────────────

  public static Material material(String nombre, double stockMinimo) {
    return new Material(nombre, "t", stockMinimo);
  }

  public static Almacen almacen(String nombre) {
    Almacen a = new Almacen();
    a.setNombre(nombre);
    a.setTipo("Cubierto");
    a.setUbicacion("Muelle Test");
    return a;
  }

  public static AlmacenStock almacenStock(Almacen almacen, Material material, double cantidad, Double minimo) {
    AlmacenStock s = new AlmacenStock();
    s.setAlmacen(almacen);
    s.setMaterial(material);
    s.setCantidad(cantidad);
    s.setMinimo(minimo);
    return s;
  }

  public static Campa campa(String nombre) {
    Campa c = new Campa();
    c.setNombre(nombre);
    c.setZona("Zona Test");
    c.setCapacidad(5000);
    return c;
  }

  public static CampaStock campaStock(Campa campa, Material material, double cantidad) {
    CampaStock s = new CampaStock();
    s.setCampa(campa);
    s.setMaterial(material);
    s.setCantidad(cantidad);
    return s;
  }

  // ── Estancia ───────────────────────────────────────────────

  /** Estancia activa (sin salida). La entrada la fija la BD; ver nota de la clase. */
  public static Estancia estanciaActiva(String matricula, Material material, String destino) {
    Estancia e = new Estancia();
    e.setMatricula(matricula);
    e.setMaterial(material);
    e.setCliente("Cliente Test");
    e.setTipo(TipoCamion.GRANELES);
    e.setAcceso("Puerta 1");
    e.setBascula("Báscula 1");
    e.setAlmacen(destino);
    e.setPesoEntrada(30000.0);
    e.setEstado(EstadoCamion.EN_CURSO);
    return e;
  }

  // ── Maquinaria ─────────────────────────────────────────────

  public static Maquinaria maquinaria(String codigo) {
    Maquinaria m = new Maquinaria();
    m.setCodigo(codigo);
    m.setNombre("Pala " + codigo);
    m.setTipo("Pala");
    m.setUbicacion("Muelle Test");
    m.setHorometro(1000.0);
    return m;
  }
}
