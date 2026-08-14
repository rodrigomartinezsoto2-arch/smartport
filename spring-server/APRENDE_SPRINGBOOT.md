# Aprende Spring Boot con SmartPort

> Guía de estudio del backend `spring-server/`. Cada concepto de Spring Boot se explica
> con **código real de este proyecto**, no con ejemplos de juguete. Léela con los archivos
> abiertos al lado. Al final hay un bloque de **preguntas de entrevista** y **ejercicios**.

Índice:
1. [El mapa mental: arquitectura por capas](#1-el-mapa-mental-arquitectura-por-capas)
2. [Cómo arranca Spring: IoC, beans e inyección de dependencias](#2-cómo-arranca-spring-ioc-beans-e-inyección-de-dependencias)
3. [Capa Controller — la puerta HTTP](#3-capa-controller--la-puerta-http)
4. [DTOs, `record` y validación](#4-dtos-record-y-validación)
5. [Capa Service — la lógica de negocio](#5-capa-service--la-lógica-de-negocio)
6. [Capa Repository — Spring Data JPA](#6-capa-repository--spring-data-jpa)
7. [Capa Model — entidades JPA e Hibernate](#7-capa-model--entidades-jpa-e-hibernate)
8. [Seguridad: el viaje completo de un JWT](#8-seguridad-el-viaje-completo-de-un-jwt)
9. [Manejo de errores centralizado](#9-manejo-de-errores-centralizado)
10. [Transacciones (`@Transactional`)](#10-transacciones-transactional)
11. [Tareas programadas (`@Scheduled`)](#11-tareas-programadas-scheduled)
12. [Configuración: `application.yml` y Flyway](#12-configuración-applicationyml-y-flyway)
13. [Glosario de anotaciones](#13-glosario-de-anotaciones)
14. [Preguntas típicas de entrevista (con respuestas)](#14-preguntas-típicas-de-entrevista-con-respuestas)
15. [Ejercicios para practicar en este repo](#15-ejercicios-para-practicar-en-este-repo)

---

## 1. El mapa mental: arquitectura por capas

Spring Boot organiza el código en **capas**, cada una con una responsabilidad. Una petición
HTTP entra por arriba y baja hasta la base de datos, y la respuesta vuelve por el mismo camino:

```
        HTTP  (POST /api/buques  { "nombre": "Aurora", ... })
          │
          ▼
┌───────────────────┐   config/         → arranque, seguridad, CORS, JWT
│    Controller     │   BuqueController  → recibe la petición, valida, delega
└───────────────────┘
          │  (pasa un DTO de entrada: BuqueRequest)
          ▼
┌───────────────────┐   service/         → interfaces (el "contrato")
│  Service (impl)   │   service/impl/    → BuqueServiceImpl: la lógica real
└───────────────────┘
          │  (usa entidades JPA: Buque)
          ▼
┌───────────────────┐   repository/      → BuqueRepository (Spring Data JPA)
│    Repository     │   → genera el SQL por ti a partir del nombre del método
└───────────────────┘
          │
          ▼
      PostgreSQL   (esquema `spring`, gestionado por Flyway)
```

Y de vuelta, la entidad `Buque` **nunca** se devuelve directamente: se convierte en un DTO de
salida (`BuqueResponse`) que es lo que se serializa a JSON.

**Por qué esto importa (y qué decir en una entrevista):** separar en capas te da
*bajo acoplamiento*. El controller no sabe nada de SQL; el service no sabe nada de HTTP; el
repository no sabe nada de reglas de negocio. Puedes cambiar la base de datos sin tocar los
controllers, o cambiar la API REST sin tocar la lógica.

Los paquetes del proyecto son literalmente esas capas — `es.psc.smartport.{config, controller,
service, service.impl, repository, model, dto, exception, scheduler}`.

---

## 2. Cómo arranca Spring: IoC, beans e inyección de dependencias

Este es **el concepto más importante de todo Spring**. Si lo entiendes, el resto encaja.

### El punto de entrada

```java
// SmartportApplication.java
@SpringBootApplication
public class SmartportApplication {
  public static void main(String[] args) {
    SpringApplication.run(SmartportApplication.class, args);
  }
}
```

`@SpringBootApplication` es en realidad tres anotaciones juntas:
- `@Configuration` — esta clase puede definir beans.
- `@EnableAutoConfiguration` — Spring configura automáticamente lo que detecta en el classpath
  (ve `spring-boot-starter-web` → levanta un servidor Tomcat; ve el driver de PostgreSQL →
  configura la conexión, etc.).
- `@ComponentScan` — Spring **escanea** el paquete `es.psc.smartport` y todos sus subpaquetes
  buscando clases anotadas para gestionarlas.

### ¿Qué es un "bean"?

Un **bean** es simplemente un objeto que Spring crea y gestiona por ti (su ciclo de vida, sus
dependencias). En vez de que tú hagas `new BuqueServiceImpl(...)`, Spring lo hace.

Spring encuentra las clases a gestionar por sus anotaciones "estereotipo":
- `@RestController` → `BuqueController`
- `@Service` → `BuqueServiceImpl`, `JwtService`, `UsuarioServiceImpl`...
- `@Component` → `JwtAuthFilter`, `AlarmWorker`
- `@Repository` (implícito en las interfaces `JpaRepository`)
- `@Configuration` + `@Bean` → `SecurityConfig`

Todos estos objetos viven en el **contenedor de IoC** (Inversion of Control), también llamado
*ApplicationContext*. "Inversión de control" = tú no controlas cuándo se crean los objetos ni
cómo se conectan; lo hace el framework.

### Inyección de dependencias (DI) por constructor

Mira cómo `BuqueServiceImpl` declara lo que necesita:

```java
// BuqueServiceImpl.java
@Service
public class BuqueServiceImpl implements BuqueService {

  private final BuqueRepository buques;
  private final ManoJornadaRepository manos;
  private final JornadaService jornadasSvc;
  // ... más dependencias

  public BuqueServiceImpl(BuqueRepository buques, ManoJornadaRepository manos,
                          /* ... */ JornadaService jornadasSvc) {
    this.buques = buques;
    this.manos = manos;
    this.jornadasSvc = jornadasSvc;
  }
}
```

El service **no crea** sus repositorios. Los **pide** en el constructor, y Spring se los pasa
(los "inyecta") porque ya los tiene como beans. Esto se llama **constructor injection** y es la
forma recomendada porque:
- Los campos pueden ser `final` (inmutables → seguro entre hilos).
- La clase es fácil de testear: en un test le pasas mocks al constructor, sin Spring.
- Deja explícitas las dependencias (si el constructor tiene 8 parámetros, es una pista de que la
  clase hace demasiado).

> **Nota:** cuando una clase tiene **un solo constructor**, Spring no necesita `@Autowired` — lo
> asume. Verás ese patrón en todo el proyecto.

**Pregunta de entrevista clásica:** *"¿Constructor injection o field injection (`@Autowired`
sobre el campo)?"* → Constructor, por lo de arriba: campos `final`, testeable sin el contenedor,
y detecta dependencias circulares al arrancar en vez de en runtime.

### Definir un bean a mano con `@Bean`

A veces el objeto que quieres no es una clase tuya (no le puedes poner `@Service`). Entonces lo
creas en una clase `@Configuration`:

```java
// SecurityConfig.java
@Configuration
public class SecurityConfig {

  @Bean
  public PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder();
  }
}
```

Ahora `PasswordEncoder` es un bean y `UsuarioServiceImpl` puede pedirlo en su constructor. Fíjate
que devuelve la **interfaz** `PasswordEncoder`, no la clase concreta — así el resto del código
depende de la abstracción.

---

## 3. Capa Controller — la puerta HTTP

El controller traduce HTTP ⇄ Java. Nada más. La regla en este proyecto es *"controllers finos"*:
reciben, delegan al service, devuelven.

```java
// BuqueController.java
@RestController
@RequestMapping("/api/buques")
public class BuqueController {

  private final BuqueService buques;                 // inyectado

  public BuqueController(BuqueService buques) {
    this.buques = buques;
  }

  @GetMapping                                        // GET /api/buques
  public List<BuqueResponse> listar() {
    return buques.listar();
  }

  @GetMapping("/{id}")                               // GET /api/buques/42
  public BuqueDetalleResponse obtener(@PathVariable Long id) {
    return buques.obtener(id);
  }

  @PostMapping                                       // POST /api/buques
  @PreAuthorize("hasAnyRole('SUPERVISOR', 'ADMIN')")
  public ResponseEntity<BuqueResponse> crear(@Valid @RequestBody BuqueRequest req) {
    return ResponseEntity.status(HttpStatus.CREATED).body(buques.crear(req));
  }

  @DeleteMapping("/{id}")                            // DELETE /api/buques/42
  @PreAuthorize("hasRole('ADMIN')")
  public Map<String, Boolean> eliminar(@PathVariable Long id) {
    buques.eliminar(id);
    return Map.of("ok", true);
  }
}
```

Descifremos cada anotación:

| Anotación | Qué hace |
|---|---|
| `@RestController` | `@Controller` + `@ResponseBody`. El valor devuelto se serializa **directo a JSON** (con Jackson), no se busca una plantilla HTML. |
| `@RequestMapping("/api/buques")` | Prefijo común de ruta para todos los métodos de la clase. |
| `@GetMapping`, `@PostMapping`, `@PutMapping`, `@DeleteMapping` | Atan un método a un verbo HTTP + ruta. |
| `@PathVariable Long id` | Extrae `{id}` de la URL y lo convierte a `Long`. |
| `@RequestBody BuqueRequest req` | Deserializa el JSON del cuerpo a un objeto Java. |
| `@Valid` | Dispara la validación de Bean Validation sobre el DTO (ver sección 4). |
| `@PreAuthorize(...)` | Control de acceso por rol (ver sección 8). |

### Dos formas de devolver la respuesta

Fíjate en la diferencia:
- `listar()` devuelve `List<BuqueResponse>` → Spring responde **200 OK** con ese JSON.
- `crear(...)` devuelve `ResponseEntity<...>` → aquí controlas el código de estado a mano
  (**201 Created**) y podrías añadir cabeceras. Usa `ResponseEntity` cuando necesites algo más
  que el 200 por defecto.

`@RequestMapping` a nivel de clase + `@PostMapping` sin ruta = la ruta es exactamente
`/api/buques`. En `crear(...)` de `AuthController` la ruta es `/api/auth/usuarios` porque la
clase mapea `/api/auth` y el método `@PostMapping("/usuarios")`.

---

## 4. DTOs, `record` y validación

**DTO** = *Data Transfer Object*. Es el objeto que viaja por la API. Regla de oro del proyecto:
**nunca se exponen las entidades JPA**. Siempre hay un DTO de entrada y otro de salida.

### ¿Por qué no devolver la entidad `Buque` directamente?

1. **Seguridad/privacidad:** una entidad puede tener campos que no quieres publicar (piensa en
   `Usuario.passwordHash`).
2. **Estabilidad del contrato:** si renombras un campo de la entidad, no quieres romper a todos
   los clientes de la API sin querer.
3. **Relaciones perezosas (lazy):** serializar una entidad con relaciones `@OneToMany` puede
   disparar consultas infinitas o `LazyInitializationException`. El DTO corta ese problema.

### `record` de Java

Los DTOs aquí son `record` (Java 16+). Un record es una clase inmutable con constructor, getters,
`equals`, `hashCode` y `toString` generados por el compilador. Perfecto para transportar datos.

**DTO de entrada** — con validación:

```java
// BuqueRequest.java
public record BuqueRequest(
    @NotBlank(message = "El nombre es obligatorio") String nombre,
    String imo,
    Double eslora,
    String estado,          // llega como texto, se normaliza en el service
    Integer jornadasDiarias,
    OffsetDateTime etaInicio,
    String muelle
) {}
```

**DTO de salida** — con un *mapper* estático `from(...)`:

```java
// BuqueResponse.java
public record BuqueResponse(
    Long id, String nombre, String imo, /* ... */ EstadoBuque estado,
    List<ManoJornadaDto> manos
) {
  public static BuqueResponse from(Buque b) {
    return new BuqueResponse(
        b.getId(), b.getNombre(), b.getImo(), /* ... */ b.getEstado(),
        b.getManos().stream().map(ManoJornadaDto::from).toList());
  }
}
```

Ese patrón `Response.from(entidad)` es la convención del proyecto para pasar de entidad → DTO.
Se usa así en el service: `buques.findAll().stream().map(BuqueResponse::from).toList()`.

### Bean Validation (`@Valid`)

Cuando el controller declara `@Valid @RequestBody BuqueRequest req`, Spring valida las
anotaciones (`@NotBlank`, `@NotNull`, `@Email`, `@Size`, `@Min`...) **antes** de entrar al
método. Si algo falla, lanza `MethodArgumentNotValidException`, que se traduce a un **400** con
un mensaje bonito (ver sección 9). Nunca llega código inválido a tu lógica.

Anotaciones de validación que verás:
- `@NotBlank` — String no nula y no vacía (ni solo espacios).
- `@NotNull` — el campo no puede ser null.
- `@Email` — formato de email.

---

## 5. Capa Service — la lógica de negocio

Aquí vive el "qué hace realmente la aplicación". Observa el patrón **interfaz + implementación**:

```java
// service/BuqueService.java  (el CONTRATO)
public interface BuqueService {
  List<BuqueResponse> listar();
  BuqueResponse crear(BuqueRequest req);
  // ...
}

// service/impl/BuqueServiceImpl.java  (la IMPLEMENTACIÓN)
@Service
public class BuqueServiceImpl implements BuqueService { ... }
```

**¿Por qué una interfaz si solo hay una implementación?** Es una decisión de diseño discutible,
pero tiene ventajas: el controller depende de `BuqueService` (la abstracción), no de la clase
concreta; puedes hacer mocks fácilmente en tests; y puedes cambiar la implementación (o tener
varias, elegidas por perfil) sin tocar quien la usa. En entrevistas, defiende que sigue el
*Dependency Inversion Principle* de SOLID.

### Un método de service, línea a línea

```java
// BuqueServiceImpl.java
@Override
@Transactional(readOnly = true)
public BuqueDetalleResponse obtener(Long id) {
  Buque b = buques.findById(id)
      .orElseThrow(() -> ApiException.notFound("Buque no encontrado"));   // 1

  List<MaquinariaResumenDto> maqs = maquinaria.findByBuqueIdOrderByCodigoAsc(id)
      .stream().map(MaquinariaResumenDto::from).toList();                 // 2
  List<InspeccionResponse> insps = inspecciones.findByBuqueIdOrderByFechaDesc(id)
      .stream().map(InspeccionResponse::from).toList();

  return BuqueDetalleResponse.of(b, maqs, insps);                         // 3
}
```

1. `findById` devuelve un `Optional<Buque>`. Si está vacío, `orElseThrow` lanza una excepción de
   negocio → se traducirá a **404** (ver sección 9). Nada de `null` propagándose.
2. Consulta otros repositorios y **mapea entidades a DTOs** con `map(...::from)`.
3. Compone el DTO de detalle y lo devuelve.

Otro patrón muy típico: **"buscar o crear" (upsert)**:

```java
// upsertMano(...) en BuqueServiceImpl
ManoJornada m = manos.findByBuqueIdAndJornadaAndTipo(buque.getId(), jornada, tipo)
    .orElseGet(() -> {                      // si no existe, crea una nueva
      ManoJornada nueva = new ManoJornada();
      nueva.setBuque(buque);
      nueva.setJornada(jornada);
      nueva.setTipo(tipo);
      return nueva;
    });
m.setCantidad(cantidad);                    // en ambos casos, actualiza
return ManoJornadaDto.from(manos.save(m));  // save = INSERT o UPDATE
```

`orElseGet(supplier)` solo ejecuta el lambda si el `Optional` está vacío. `repository.save()`
hace un INSERT si la entidad es nueva (id null) o un UPDATE si ya existe.

### Normalización de enums desde texto

El cliente manda `estado` como string ("operativo", "OPERATIVO"...). El proyecto lo normaliza en
el service antes de mapear al enum, y da un 400 claro si no es válido:

```java
private EstadoBuque parseEstado(String estado, EstadoBuque porDefecto) {
  if (estado == null || estado.isBlank()) return porDefecto;
  try {
    return EstadoBuque.valueOf(estado.trim().toUpperCase());
  } catch (IllegalArgumentException e) {
    throw ApiException.badRequest("Estado de buque no válido: " + estado);
  }
}
```

---

## 6. Capa Repository — Spring Data JPA

Aquí está la magia que más impresiona al principio. Escribes una **interfaz** y Spring genera la
implementación (el SQL) en tiempo de arranque.

```java
// BuqueRepository.java
public interface BuqueRepository extends JpaRepository<Buque, Long> {

  List<Buque> findAllByOrderByNombreAsc();

  Optional<Buque> findByImo(String imo);
}
```

`JpaRepository<Buque, Long>` significa *"repositorio de la entidad `Buque` cuya clave primaria es
`Long`"*. Solo por extender esa interfaz, ya tienes gratis:
`save()`, `findById()`, `findAll()`, `existsById()`, `deleteById()`, `count()`... (los ves usados
por todo `BuqueServiceImpl`).

### Query methods: SQL a partir del nombre del método

Spring **parsea el nombre del método** y genera la consulta. La gramática es:

```
findBy  <Campo>  [Operador]  [And/Or <Campo>...]  [OrderBy <Campo> Asc/Desc]
```

Ejemplos reales del proyecto y el SQL que implican:

| Método | Consulta que genera (aprox.) |
|---|---|
| `findByImo(String imo)` | `WHERE imo = ?` |
| `findAllByOrderByNombreAsc()` | `SELECT * ... ORDER BY nombre ASC` |
| `findByBuqueIdAndJornadaAndTipo(id, j, t)` | `WHERE buque_id = ? AND jornada = ? AND tipo = ?` |
| `findBySalidaEnIsNullOrderByEntradaEnDesc()` | `WHERE salida_en IS NULL ORDER BY entrada_en DESC` |
| `findByTipoAndResueltaFalse(tipo)` | `WHERE tipo = ? AND resuelta = false` |
| `existsByEmail(String email)` | `SELECT count(*) > 0 ... WHERE email = ?` |

No escribes SQL: describes *qué* quieres en el nombre y Spring escribe el *cómo*. Cuando el
nombre se volvería absurdo, se usa `@Query("...")` con JPQL o SQL nativo (busca ejemplos como
`findBajoMinimo()` en los repositorios de stock).

**Tipos de retorno que importan:**
- `Optional<Buque>` → puede o no haber resultado (fuerza a manejar el "no existe").
- `List<Buque>` → cero o más.
- `boolean` (con `existsBy...`) → solo comprobar existencia, sin traer la fila entera.

---

## 7. Capa Model — entidades JPA e Hibernate

Una **entidad** es una clase Java que mapea a una tabla. JPA (la especificación) + Hibernate (la
implementación) traducen entre objetos y filas. ORM = *Object-Relational Mapping*.

```java
// Buque.java
@Entity
@Table(name = "buque")
@Getter @Setter @NoArgsConstructor          // Lombok: genera getters/setters/constructor
public class Buque {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false)
  private String nombre;

  @Column(unique = true)
  private String imo;

  @Column(name = "tipo_carga")              // columna con nombre distinto al campo Java
  private String tipoCarga;

  @JdbcTypeCode(SqlTypes.NAMED_ENUM)         // enum NATIVO de PostgreSQL
  @Column(name = "estado", columnDefinition = "estado_buque", nullable = false)
  private EstadoBuque estado = EstadoBuque.OPERATIVO;

  @Column(name = "creado_en", insertable = false, updatable = false)
  private OffsetDateTime creadoEn;           // lo pone la BD, JPA no lo escribe

  @OneToMany(mappedBy = "buque", cascade = CascadeType.ALL, orphanRemoval = true)
  @OrderBy("jornada asc, tipo asc")
  private List<ManoJornada> manos = new ArrayList<>();
}
```

Anotaciones JPA clave:

| Anotación | Significado |
|---|---|
| `@Entity` | "Esta clase es una tabla." |
| `@Table(name = "buque")` | Nombre de la tabla (si no, usa el de la clase). |
| `@Id` | La clave primaria. |
| `@GeneratedValue(IDENTITY)` | El id lo autogenera la BD (columna `SERIAL`/`IDENTITY`). |
| `@Column(name=..., nullable=..., unique=...)` | Detalles de la columna. |
| `insertable=false, updatable=false` | JPA lee la columna pero nunca la escribe (la controla la BD, p. ej. un `DEFAULT now()`). |

### Relaciones

`@OneToMany(mappedBy = "buque")` en `Buque.manos` significa: *un buque tiene muchas manos, y la
relación la "posee" el campo `buque` del lado `ManoJornada`* (que tendrá un `@ManyToOne` con la
columna FK `buque_id`). Detalles:
- `cascade = CascadeType.ALL` → guardar/borrar el buque se propaga a sus manos.
- `orphanRemoval = true` → si sacas una `ManoJornada` de la lista, se borra de la BD.
- `@OrderBy` → orden al cargarlas.

### El detalle específico de ESTE proyecto: enums nativos de PostgreSQL

Lo normal en JPA es guardar un enum como texto (`@Enumerated(EnumType.STRING)`). Aquí no: la BD
tiene **tipos ENUM nativos de PostgreSQL** (`estado_buque`, `severidad_alarma`...). Por eso:

```java
@JdbcTypeCode(SqlTypes.NAMED_ENUM)
@Column(columnDefinition = "estado_buque")
private EstadoBuque estado;
```

Es un detalle avanzado, pero explica por qué `ddl-auto` está en `none` y por qué el esquema lo
gestiona Flyway (Hibernate no sabría crear esos tipos enum a la perfección). Si te lo preguntan:
*"mapeamos enums nativos de Postgres con `@JdbcTypeCode(SqlTypes.NAMED_ENUM)` y dejamos el DDL a
Flyway"*.

### Lombok

`@Getter @Setter @NoArgsConstructor` los pone **Lombok**: genera el código repetitivo (getters,
setters, constructor vacío que JPA necesita) en tiempo de compilación. Menos ruido en la entidad.

---

## 8. Seguridad: el viaje completo de un JWT

Esta es la parte estrella para entrevistas y el archivo que tenías abierto (`SecurityConfig`).
La autenticación es **stateless con JWT**: no hay sesión en el servidor; cada petición se
autentica sola con su token.

### Paso 0 — Configuración de la cadena de filtros

```java
// SecurityConfig.java
@Configuration
@EnableWebSecurity
@EnableMethodSecurity                       // habilita @PreAuthorize en los métodos
public class SecurityConfig {

  @Bean
  public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
    http
        .csrf(AbstractHttpConfigurer::disable)                         // API sin cookies → CSRF no aplica
        .cors(cors -> cors.configurationSource(corsConfigurationSource))
        .sessionManagement(sm -> sm.sessionCreationPolicy(STATELESS))  // sin sesión de servidor
        .authorizeHttpRequests(auth -> auth
            .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()    // preflight CORS
            .requestMatchers("/api/health", "/api/auth/login").permitAll()   // públicos
            .requestMatchers("/v3/api-docs/**", "/swagger-ui/**").permitAll()
            .anyRequest().authenticated())                             // todo lo demás: login obligatorio
        .exceptionHandling(ex -> ex
            .authenticationEntryPoint((req, res, e) -> writeError(res, 401, "Token requerido o inválido"))
            .accessDeniedHandler((req, res, e) -> writeError(res, 403, "Sin permisos suficientes")))
        .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);  // ⬅ nuestro filtro
    return http.build();
  }
}
```

Puntos clave para explicar:
- **Stateless** (`SessionCreationPolicy.STATELESS`): el servidor no guarda quién está logueado.
  Escala horizontalmente sin sesiones compartidas. La identidad viaja en cada request.
- **CSRF deshabilitado**: CSRF ataca sesiones basadas en cookies; como aquí el token va en la
  cabecera `Authorization`, no aplica.
- **Rutas públicas vs autenticadas**: `permitAll()` para health, login y Swagger;
  `anyRequest().authenticated()` para el resto.
- **`addFilterBefore(jwtAuthFilter, ...)`**: metemos nuestro filtro JWT en la cadena, antes del
  filtro estándar de usuario/contraseña.
- **401 vs 403**: 401 = "no sé quién eres" (falta token o es inválido); 403 = "sé quién eres pero
  no puedes" (rol insuficiente). Se devuelven como JSON `{"error": "..."}` para mantener el mismo
  formato en toda la API.

### Paso 1 — Login: comprobar credenciales y emitir el token

```java
// UsuarioServiceImpl.login()
public LoginResponse login(LoginRequest req) {
  String email = req.email().trim().toLowerCase();
  Usuario u = usuarios.findByEmail(email).orElse(null);

  // mensaje genérico a propósito: no revela si el email existe
  if (u == null || Boolean.FALSE.equals(u.getActivo())
      || !passwordEncoder.matches(req.password(), u.getPasswordHash())) {
    throw ApiException.unauthorized("Credenciales incorrectas");
  }

  String token = jwtService.generar(u);                 // ⬅ genera el JWT
  return new LoginResponse(token, UsuarioResponse.from(u));
}
```

- Las contraseñas se guardan **hasheadas con BCrypt**, nunca en claro.
  `passwordEncoder.matches(plana, hash)` compara sin desencriptar (BCrypt es de un solo sentido).
- El mensaje de error es idéntico exista o no el email → no se filtra qué cuentas existen.

### Paso 2 — Generar el JWT

```java
// JwtService.generar()
public String generar(Usuario u) {
  Instant now = Instant.now();
  return Jwts.builder()
      .subject(u.getEmail())                  // "sub"
      .claim("id", u.getId())
      .claim("nombre", u.getNombre())
      .claim("rol", u.getRol().name())        // ⬅ el rol va DENTRO del token
      .issuedAt(Date.from(now))
      .expiration(Date.from(now.plusMillis(expirationMs)))   // 8h
      .signWith(key)                          // firma HS256 con la clave secreta
      .compact();
}
```

Un JWT tiene tres partes: `header.payload.signature`. El **payload** lleva los *claims* (datos:
id, email, nombre, rol, expiración). La **firma** (HS256 con una clave secreta del servidor)
garantiza que nadie ha manipulado el contenido: si cambias un byte, la firma no cuadra. El token
**no está cifrado** — cualquiera puede leer el payload en base64 — pero **no se puede falsificar**
sin la clave secreta.

### Paso 3 — Cada petición: el filtro valida el token

```java
// JwtAuthFilter.doFilterInternal()  (extiende OncePerRequestFilter → 1 vez por request)
String header = request.getHeader("Authorization");

if (header != null && header.startsWith("Bearer ")
    && SecurityContextHolder.getContext().getAuthentication() == null) {
  String token = header.substring(7);                  // quita "Bearer "
  try {
    Claims claims = jwtService.parse(token);            // verifica firma + expiración
    Rol rol = Rol.valueOf(claims.get("rol", String.class));
    AuthUser principal = new AuthUser(
        claims.get("id", Number.class).longValue(),
        claims.getSubject(), claims.get("nombre", String.class), rol);

    var authorities = List.of(new SimpleGrantedAuthority("ROLE_" + rol.name()));   // ⬅ "ROLE_ADMIN"
    var auth = new UsernamePasswordAuthenticationToken(principal, null, authorities);
    SecurityContextHolder.getContext().setAuthentication(auth);   // ⬅ "ya sé quién eres"
  } catch (Exception ignored) {
    SecurityContextHolder.clearContext();               // token malo → sigues anónimo
  }
}
filterChain.doFilter(request, response);                // pasa al siguiente filtro
```

Qué pasa aquí:
1. Lee `Authorization: Bearer <token>`.
2. `jwtService.parse()` **verifica la firma y la expiración** (lanza excepción si algo falla).
3. Construye un `AuthUser` (el "principal") con los datos del token — **sin ir a la base de datos**
   (todo lo necesario está en los claims). Eso es lo que hace la auth stateless rápida.
4. Crea la `Authentication` con la autoridad `ROLE_<rol>` y la mete en el `SecurityContextHolder`.
   A partir de aquí, para Spring Security el usuario está autenticado.
5. Si el token es inválido, no autentica: la petición sigue como anónima y, si la ruta requería
   auth, el *entry point* del paso 0 responderá 401.

### Paso 4 — Autorización por rol con `@PreAuthorize`

Una vez sabemos el rol, se controla el acceso **método a método**:

```java
@PostMapping
@PreAuthorize("hasAnyRole('SUPERVISOR', 'ADMIN')")   // crear: supervisor o admin
public ResponseEntity<BuqueResponse> crear(...) { ... }

@DeleteMapping("/{id}")
@PreAuthorize("hasRole('ADMIN')")                    // borrar: solo admin
public Map<String, Boolean> eliminar(...) { ... }
```

`hasRole('ADMIN')` casa con la autoridad `ROLE_ADMIN` (Spring añade el prefijo `ROLE_`
automáticamente — por eso el filtro creó `"ROLE_" + rol.name()`). La política del proyecto:
- **Leer**: cualquier autenticado.
- **Crear/editar**: `SUPERVISOR` o `ADMIN`.
- **Borrar / gestión de usuarios**: `ADMIN`.

### Paso 5 — Leer el usuario actual en un controller

```java
// AuthController.me()
@GetMapping("/me")
public UsuarioResponse me(@AuthenticationPrincipal AuthUser me) {
  return usuarioService.obtener(me.id());
}
```

`@AuthenticationPrincipal AuthUser me` te inyecta el principal que el filtro guardó en el
contexto. Así sabes quién hace la petición sin pasar el id por la URL.

**Resumen del flujo (dibújalo en la pizarra en una entrevista):**
`login → valida BCrypt → emite JWT firmado → cliente lo guarda → lo manda en cada request →
JwtAuthFilter lo verifica y rellena el SecurityContext → @PreAuthorize decide si puede →
el controller ejecuta`.

---

## 9. Manejo de errores centralizado

En vez de `try/catch` repetidos en cada controller, hay **un** sitio que convierte cualquier
excepción en una respuesta JSON uniforme `{"error": "..."}`:

```java
// GlobalExceptionHandler.java
@RestControllerAdvice                          // intercepta excepciones de TODOS los controllers
public class GlobalExceptionHandler {

  @ExceptionHandler(ApiException.class)        // nuestras excepciones de negocio
  public ResponseEntity<Map<String, String>> handleApi(ApiException ex) {
    return body(ex.getStatus(), ex.getMessage());   // usa el status que trae la excepción
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)   // fallo de @Valid
  public ResponseEntity<Map<String, String>> handleValidation(MethodArgumentNotValidException ex) {
    String msg = ex.getBindingResult().getFieldErrors().stream()
        .findFirst().map(FieldError::getDefaultMessage).orElse("Datos no válidos");
    return body(HttpStatus.BAD_REQUEST, msg);         // 400 con el mensaje de la anotación
  }

  @ExceptionHandler(DataIntegrityViolationException.class)   // choque de restricción en BD
  public ResponseEntity<Map<String, String>> handleDataIntegrity(...) {
    return body(HttpStatus.CONFLICT, "El registro ya existe o viola una restricción...");  // 409
  }

  @ExceptionHandler(Exception.class)           // red de seguridad para lo no previsto
  public ResponseEntity<Map<String, String>> handleGeneric(Exception ex) {
    return body(HttpStatus.INTERNAL_SERVER_ERROR, ...);   // 500
  }
}
```

Y la excepción de negocio a medida, que **lleva su propio código HTTP**:

```java
// ApiException.java
public class ApiException extends RuntimeException {
  private final HttpStatus status;
  // fábricas para lanzarlas cómodamente desde los services:
  public static ApiException badRequest(String m) { return new ApiException(HttpStatus.BAD_REQUEST, m); }
  public static ApiException notFound(String m)   { return new ApiException(HttpStatus.NOT_FOUND, m); }
  public static ApiException conflict(String m)   { return new ApiException(HttpStatus.CONFLICT, m); }
  // ...
}
```

Por eso en el service escribes simplemente:

```java
buques.findById(id).orElseThrow(() -> ApiException.notFound("Buque no encontrado"));
```

...y confías en que el `@RestControllerAdvice` lo convierte en un 404 con `{"error":"Buque no
encontrado"}`. **Separación de responsabilidades**: el service dice *qué* salió mal; el handler
decide *cómo* se presenta al cliente.

`@RestControllerAdvice` = `@ControllerAdvice` + `@ResponseBody` → un componente global que
"asesora" a todos los controllers e intercepta sus excepciones.

---

## 10. Transacciones (`@Transactional`)

Una transacción agrupa varias operaciones de BD en una sola unidad **atómica**: o se hacen todas,
o ninguna (si algo lanza excepción, se hace *rollback* y la BD queda como estaba).

```java
@Override
@Transactional                       // escritura: abre transacción, commit al terminar bien
public BuqueResponse crear(BuqueRequest req) {
  Buque b = new Buque();
  aplicar(b, req, true);
  return BuqueResponse.from(buques.save(b));
}

@Override
@Transactional(readOnly = true)      // solo lectura: optimización (Hibernate no busca cambios)
public List<BuqueResponse> listar() {
  return buques.findAllByOrderByNombreAsc().stream().map(BuqueResponse::from).toList();
}
```

Convención del proyecto:
- Métodos que **modifican** datos → `@Transactional`.
- Métodos que solo **leen** → `@Transactional(readOnly = true)` (más eficiente y deja clara la
  intención).

**Cómo funciona por dentro (buena respuesta de entrevista):** Spring crea un **proxy** alrededor
del bean. Al llamar a un método `@Transactional`, el proxy abre la transacción antes y hace
commit/rollback después. Corolario importante: si un método llama a **otro método de la misma
clase**, el proxy no interviene y `@Transactional` **no se aplica** (auto-invocación). Por eso la
anotación se pone en los métodos públicos del service, que se llaman desde fuera (el controller).

En `actualizarManos(...)`, poner varias `manos.save(...)` dentro de un método `@Transactional`
garantiza que si la segunda falla, la primera también se revierte.

---

## 11. Tareas programadas (`@Scheduled`)

El `AlarmWorker` corre **solo**, cada 60 segundos, sin que nadie llame a una URL. Es un bean
`@Component` con un método `@Scheduled`:

```java
// AlarmWorker.java
@Component
public class AlarmWorker {

  @Scheduled(fixedRate = 60_000)      // cada 60.000 ms = 1 min
  @Transactional
  public void run() {
    try {
      checkTruckAlarms();             // camiones demasiado tiempo en terminal → CAMION_TIEMPO
      checkStockAlarms();             // stock bajo mínimo → STOCK_MINIMO
    } catch (Exception e) {
      log.error("[AlarmWorker] Error: {}", e.getMessage(), e);
    }
  }
}
```

Para que `@Scheduled` funcione hace falta `@EnableScheduling` en algún sitio de la configuración
(búscalo). El worker sigue un patrón **idempotente por `clave`**: cada alarma tiene una clave
sintética (`TRK-<estanciaId>`, `STK-A-<id>`...); en cada pasada hace *upsert* por esa clave, así
re-ejecutar no crea duplicados y puede reabrir o resolver alarmas existentes:

```java
Alarma a = alarmas.findByClave(clave).orElseGet(Alarma::new);   // busca o crea
a.setClave(clave);
a.setSeveridad(severidad);       // MEDIA a partir de 10 min, ALTA a partir de 20
// ...
if (a.getId() != null) a.setResuelta(false);   // si ya existía y estaba resuelta, la reabre
alarmas.save(a);
```

Fíjate también en que el worker recibe un `Clock` inyectado en el constructor en vez de usar
`OffsetDateTime.now()` directamente — eso permite **testear el tiempo** (inyectar un reloj fijo en
los tests). Es un detalle de calidad que gusta en entrevistas.

---

## 12. Configuración: `application.yml` y Flyway

Spring Boot se configura sobre todo con `application.yml`. La idea potente es
`${VARIABLE:valorPorDefecto}`: usa la variable de entorno si existe, si no el valor por defecto.
Así el mismo build vale para local, Docker y producción sin recompilar.

```yaml
server:
  port: ${PORT:4000}                 # PORT si está definida, si no 4000

spring:
  datasource:
    url: ${DATABASE_URL:jdbc:postgresql://localhost:5433/smartport?currentSchema=spring}
    username: ${DATABASE_USERNAME:smartport}
    password: ${DATABASE_PASSWORD:smartport123}
  jpa:
    open-in-view: false              # buena práctica: no dejar la sesión JPA abierta en la vista
    hibernate:
      ddl-auto: none                 # Hibernate NO toca el esquema (lo hace Flyway)
  flyway:
    enabled: true
    schemas: ${FLYWAY_SCHEMA:spring}

smartport:                           # ⬅ propiedades PROPIAS de la app
  jwt:
    secret: ${JWT_SECRET:dev_secret_change_me...}
    expiration-ms: ${JWT_EXPIRATION_MS:28800000}   # 8h
```

Esas propiedades bajo `smartport:` son personalizadas y se leen con `@Value`:

```java
// JwtService.java
public JwtService(
    @Value("${smartport.jwt.secret}") String secret,
    @Value("${smartport.jwt.expiration-ms}") long expirationMs) { ... }
```

### Flyway: control de versiones para la base de datos

`ddl-auto: none` significa que **Hibernate no crea ni modifica tablas**. ¿Quién lo hace entonces?
**Flyway**, con migraciones versionadas en `src/main/resources/db/migration/`:
- `V1__init.sql` — crea las 16 tablas, los tipos enum nativos y un trigger.
- `V2__seed.sql` — datos de demo (usuarios, buques...).

Al arrancar, Flyway aplica en orden las migraciones que aún no se hayan ejecutado y anota en una
tabla `flyway_schema_history` cuáles ya corrieron. **Reglas de oro:**
- Todo cambio de esquema = un **nuevo** fichero `V<n>__descripcion.sql`.
- **Nunca** edites una migración ya aplicada (rompe el checksum y Flyway se queja).

¿Por qué Flyway y no `ddl-auto: update`? Porque `update` es impredecible y peligroso en
producción (puede perder datos, no versiona los cambios, no revisa). Flyway te da migraciones
reproducibles, revisables en el PR y con historial. Excelente tema de entrevista.

---

## 13. Glosario de anotaciones

Tarjetas rápidas para repasar antes de una entrevista:

**Arranque / contenedor**
- `@SpringBootApplication` — arranca la app; combina auto-config + component scan.
- `@Component` / `@Service` / `@Repository` / `@RestController` — marcan una clase como bean.
- `@Configuration` + `@Bean` — definir beans a mano.
- `@Value("${prop}")` — inyectar una propiedad de configuración.

**Web / REST**
- `@RestController`, `@RequestMapping`, `@GetMapping`/`@PostMapping`/`@PutMapping`/`@DeleteMapping`/`@PatchMapping`
- `@PathVariable` — parte de la URL. `@RequestParam` — query string (`?x=1`). `@RequestBody` — cuerpo JSON.
- `@Valid` — dispara la validación del DTO.
- `@RestControllerAdvice` + `@ExceptionHandler` — manejo global de errores.

**Datos**
- `@Entity`, `@Table`, `@Id`, `@GeneratedValue`, `@Column`
- `@OneToMany`, `@ManyToOne`, `@OneToOne` (relaciones)
- `@Transactional` (+ `readOnly`)
- `JpaRepository<Entidad, Id>` + query methods (`findBy...`, `existsBy...`)

**Seguridad**
- `@EnableWebSecurity`, `@EnableMethodSecurity`
- `@PreAuthorize("hasRole('ADMIN')")` — autorización por método.
- `@AuthenticationPrincipal` — el usuario actual.

**Otros**
- `@Scheduled` (+ `@EnableScheduling`) — tareas periódicas.
- Lombok: `@Getter`, `@Setter`, `@NoArgsConstructor`, `@AllArgsConstructor`, `@Builder`, `@Slf4j`.

---

## 14. Preguntas típicas de entrevista (con respuestas)

**P: ¿Qué es la inyección de dependencias y por qué constructor injection?**
R: DI = el framework crea y "conecta" los objetos por ti en vez de hacer `new`. Por constructor
porque permite campos `final` (inmutables, thread-safe), hace la clase testeable sin arrancar
Spring (le pasas mocks), y detecta dependencias circulares al arrancar. → Sección 2.

**P: Diferencia entre `@Controller` y `@RestController`.**
R: `@RestController` = `@Controller` + `@ResponseBody`; serializa el retorno directo a JSON en vez
de resolver una vista/plantilla. → Sección 3.

**P: ¿Por qué usar DTOs en lugar de exponer las entidades?**
R: Para no filtrar campos sensibles (p. ej. `passwordHash`), estabilizar el contrato de la API
frente a cambios en el modelo, y evitar problemas de serialización de relaciones lazy. → Sección 4.

**P: ¿Cómo genera Spring Data JPA las consultas?**
R: Parsea el nombre del método (`findByImoAndEstado...`) siguiendo una gramática y construye la
query. Para casos complejos, `@Query` con JPQL o SQL nativo. → Sección 6.

**P: Explica autenticación stateless con JWT.**
R: En login se verifica la contraseña (BCrypt) y se emite un token firmado con los claims (id,
rol, expiración). El cliente lo manda en `Authorization: Bearer ...` en cada petición; un filtro
lo verifica y rellena el `SecurityContext`, sin sesión ni consulta a BD. `@PreAuthorize` decide el
acceso por rol. → Sección 8.

**P: ¿JWT va cifrado?**
R: No, va *firmado*. El payload es legible (base64), pero no se puede modificar sin invalidar la
firma HS256, que requiere la clave secreta del servidor. No metas secretos en el payload. → Sección 8.

**P: ¿401 vs 403?**
R: 401 = no autenticado (falta token o inválido). 403 = autenticado pero sin permisos (rol
insuficiente). → Sección 8.

**P: ¿Qué hace `@Transactional` y cuándo NO se aplica?**
R: Agrupa operaciones en una unidad atómica con commit/rollback. Funciona vía proxy, así que no se
aplica en auto-invocaciones (un método de la clase llamando a otro de la misma clase). → Sección 10.

**P: ¿Por qué Flyway en vez de `ddl-auto: update`?**
R: Migraciones versionadas, reproducibles y revisables; `update` es impredecible y arriesgado en
producción. → Sección 12.

**P: ¿Cómo centralizas el manejo de errores?**
R: Con `@RestControllerAdvice` + `@ExceptionHandler`, traduciendo cada tipo de excepción a un JSON
uniforme y su código HTTP; las excepciones de negocio llevan el status dentro. → Sección 9.

**P: ¿Qué es un bean y quién los gestiona?**
R: Un objeto cuyo ciclo de vida gestiona el contenedor de IoC (ApplicationContext). Se descubren
por component scan (`@Service`, etc.) o se definen con `@Bean`. → Sección 2.

---

## 15. Ejercicios para practicar en este repo

Ordenados de menos a más difícil. Haz una rama por ejercicio.

1. **Leer el flujo entero de un dominio.** Elige `maquinaria` y sigue una petición
   `GET /api/maquinaria` desde `MaquinariaController` → `MaquinariaService`/impl → repositorio →
   entidad → DTO. Dibuja el diagrama tú mismo. (Solo lectura, para calentar.)

2. **Añadir un query method.** En `BuqueRepository`, añade
   `List<Buque> findByEstado(EstadoBuque estado);` y un endpoint
   `GET /api/buques/estado/{estado}` en el controller que lo use vía el service. Observa que no
   escribes SQL.

3. **Añadir una validación.** Pon `@Size(max = 7)` al campo `imo` de `BuqueRequest` con un mensaje
   propio y comprueba que un IMO largo devuelve 400 con tu mensaje (gracias al
   `GlobalExceptionHandler`).

4. **Nueva regla de negocio + excepción.** En `BuqueServiceImpl.crear`, rechaza con
   `ApiException.conflict(...)` si ya existe un buque con el mismo `imo` (usa `findByImo`). Verifica
   que responde 409.

5. **Nuevo endpoint protegido por rol.** Añade `GET /api/buques/count` que devuelva
   `{ "total": N }`, accesible por cualquier autenticado, y compara con qué pasa si le pones
   `@PreAuthorize("hasRole('ADMIN')")` y entras como operario (deberías ver 403).

6. **(Avanzado) Nueva columna vía Flyway.** Crea `V3__buque_notas.sql` que añada una columna
   `notas TEXT` a `buque`, mapea el campo en la entidad `Buque` y expónlo en `BuqueRequest` /
   `BuqueResponse`. Arranca y comprueba que Flyway aplica la migración y el campo viaja en la API.

> Para probar la API: arranca con `mvn spring-boot:run` (puerto 4000) y usa Swagger UI en
> `http://localhost:4000/swagger-ui.html`. Haz login en `POST /api/auth/login` con
> `supervisor@psc.es` / `supervisor123`, copia el token y pégalo en el botón **Authorize**.

---

*Consejo final:* la mejor forma de "dominar Spring Boot para una entrevista" es poder contar el
**viaje de una petición** de principio a fin con este proyecto: entra por el controller, se valida
el DTO, pasa el filtro JWT que rellena el SecurityContext, `@PreAuthorize` autoriza, el service
ejecuta la lógica dentro de una transacción, el repository habla con Postgres, y la entidad vuelve
convertida en DTO — y si algo falla, el `@RestControllerAdvice` lo formatea. Si sabes narrar eso
señalando los archivos, dominas la arquitectura.
