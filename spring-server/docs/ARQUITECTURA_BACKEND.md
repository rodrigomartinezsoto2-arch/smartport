# Arquitectura del backend — SmartPort (Terminal ntech, Port Sur Castellón)

> Documento de referencia para la memoria del TFG. Describe el backend REST del sistema
> SmartPort, implementado en **Java 17 + Spring Boot 3.3**. Incluye stack, arquitectura por
> capas, modelo de datos, seguridad, diseño de la API, reglas de negocio y justificación de
> las decisiones de diseño.

---

## 1. Visión general del sistema

SmartPort es un cuadro de mando para la gestión de una terminal portuaria. El backend expone
una **API REST** consumida por un frontend web y cubre los siguientes dominios funcionales:

- **Buques** y su **descarga por jornadas** (avance real frente a objetivo).
- **Maquinaria** de descarga (palas y grúas) con **intervenciones** de mantenimiento.
- **Inspecciones** de casco/daños con sus **zonas** y **resoluciones**.
- **Almacenes** y **campas** con control de **stock** por material.
- **Estancias** de camiones (paso por la terminal, pesadas de entrada/salida).
- **Alarmas** generadas automáticamente (tiempo de camión, stock bajo mínimo).
- **Usuarios**, autenticación y autorización por roles.

El sistema sustituye a un backend anterior en Node.js/Express + Prisma; la API se rediseñó en
Spring Boot manteniendo las mismas rutas para no afectar al frontend, y normalizando el modelo
de datos (introducción de un catálogo de materiales).

---

## 2. Stack tecnológico

| Capa | Tecnología | Justificación |
|---|---|---|
| Lenguaje / plataforma | **Java 17 (LTS)** | Tipado estático, madurez, ecosistema empresarial. |
| Framework | **Spring Boot 3.3** | Estándar de facto para APIs REST en Java; autoconfiguración e inyección de dependencias. |
| Web | **Spring Web (MVC)** | Controladores REST con `@RestController`. |
| Persistencia | **Spring Data JPA / Hibernate 6** | Mapeo objeto-relacional y repositorios declarativos. |
| Base de datos | **PostgreSQL 18** | SGBD relacional robusto; soporte de tipos `ENUM` nativos y arrays. |
| Migraciones | **Flyway** | Versionado del esquema mediante scripts SQL reproducibles. |
| Seguridad | **Spring Security + JWT** (jjwt 0.12) | Autenticación stateless por token y autorización por roles. |
| Validación | **Bean Validation (Jakarta)** | Validación declarativa de los datos de entrada. |
| Documentación | **springdoc-openapi (Swagger UI)** | Documentación interactiva de la API generada automáticamente. |
| Utilidades | **Lombok** | Reduce el código repetitivo (getters/setters) en las entidades. |
| Construcción | **Maven** | Gestión de dependencias y ciclo de compilación/empaquetado. |

La aplicación se empaqueta como un **JAR ejecutable autónomo** (con Tomcat embebido) y se
publica por defecto en el puerto **4000**.

---

## 3. Arquitectura por capas

El backend sigue una **arquitectura en capas** clásica, con separación estricta de
responsabilidades y sin acoplamiento entre la capa web y el modelo de persistencia:

```
   Cliente HTTP (frontend)
            │  JSON / REST + JWT
            ▼
┌───────────────────────────┐
│  Controller (@RestController) │  Recibe la petición, valida el DTO, delega. Sin lógica.
└───────────────────────────┘
            │  DTOs (records)
            ▼
┌───────────────────────────┐
│  Service (interfaz + impl)     │  Lógica de negocio, transacciones, reglas, mapeo a DTO.
└───────────────────────────┘
            │  Entidades JPA
            ▼
┌───────────────────────────┐
│  Repository (Spring Data JPA)  │  Acceso a datos declarativo.
└───────────────────────────┘
            │  SQL
            ▼
     PostgreSQL  (esquema gestionado por Flyway)
```

Elementos transversales:

- **Seguridad** (`config/`): filtro JWT + configuración de Spring Security.
- **Gestión de errores** (`exception/`): `@RestControllerAdvice` que unifica el formato de error.
- **Planificador** (`scheduler/`): worker de alarmas con `@Scheduled`.

### 3.1 Estructura de paquetes

Raíz `es.psc.smartport`:

| Paquete | Contenido |
|---|---|
| `config` | `SecurityConfig`, `CorsConfig`, `JwtAuthFilter`. |
| `controller` | Un controlador REST por dominio (`AuthController`, `BuqueController`, …). |
| `service` | Interfaces de servicio (contratos de la lógica de negocio). |
| `service/impl` | Implementaciones de los servicios. |
| `repository` | Interfaces de Spring Data JPA (una por entidad principal). |
| `model` | Entidades JPA (16) y enumerados (9). |
| `dto` | *Records* de Java para peticiones y respuestas (nunca se exponen entidades). |
| `exception` | `ApiException` y `GlobalExceptionHandler`. |
| `scheduler` | `AlarmWorker` (generación periódica de alarmas). |

**Tamaño aproximado:** ~124 clases Java (16 entidades, 9 enums, 16 repositorios, ~44 DTOs,
10 servicios con sus interfaces, 12 controladores y 1 planificador).

---

## 4. Modelo de datos

El esquema es relacional y plano, con **16 tablas** y **9 tipos enumerados nativos** de
PostgreSQL. La fuente de verdad del esquema es el script Flyway `V1__init.sql`.

### 4.1 Enumerados (tipos `ENUM` de PostgreSQL)

| Enum | Valores |
|---|---|
| `rol` | OPERARIO, SUPERVISOR, ADMIN |
| `estado_buque` | OPERATIVO, MANTENIMIENTO, INACTIVO |
| `tipo_mano` | PALA, GRUA |
| `severidad_dano` | LEVE, MODERADO, GRAVE |
| `estado_dano` | ABIERTO, RESUELTO |
| `tipo_camion` | GRANELES, CISTERNA, PORTACONTENEDOR |
| `estado_camion` | ENTRANDO, EN_CURSO, BASCULANDO, CARGANDO, ESPERANDO_PALA, EN_ESPERA, FINALIZADO, REVISAR |
| `severidad_alarma` | BAJA, MEDIA, ALTA, CRITICA |
| `tipo_alarma` | CAMION_TIEMPO, MAQUINARIA, STOCK_MINIMO, SISTEMA |

### 4.2 Tablas

| # | Tabla | Descripción | Claves / relaciones destacadas |
|---|---|---|---|
| 1 | `usuario` | Usuario del sistema. | `email` único; `rol`; `password_hash` (BCrypt). |
| 2 | `buque` | Buque atracado. | `imo` único; `estado`. |
| 3 | `jornada` | Jornada de descarga: manos, objetivo y toneladas reales escritas al cerrar. Sustituye a `descarga_jornada` desde `V5`. | FK `buque` (CASCADE), FK `usuario` cerrada_por (SET NULL); único (buque, numero) y (buque, fecha, franja_horaria); `estado`, `franja_horaria`. |
| 4 | `mano_jornada` | Plantilla de palas/grúas por franja de un buque. | FK `buque` (CASCADE); único (buque, jornada, tipo). |
| 5 | `material` | Catálogo único de materiales. | `nombre` único; `stock_minimo`. |
| 6 | `almacen` | Almacén cubierto. | — |
| 7 | `almacen_stock` | Existencias de un material en un almacén. | FK `almacen` (CASCADE), FK `material`; único (almacen, material). |
| 8 | `campa` | Campa (acopio a la intemperie). | — |
| 9 | `campa_stock` | Existencias de un material en una campa. | FK `campa` (CASCADE), FK `material`; único (campa, material). |
| 10 | `estancia` | Paso de un camión por la terminal. | FK `material` (SET NULL); `estado`, pesadas, entrada/salida. |
| 11 | `maquinaria` | Maquinaria de descarga. | `codigo` único; FK `buque` (SET NULL). |
| 12 | `intervencion` | Intervención de mantenimiento. | FK `maquinaria`, FK `usuario`. |
| 13 | `inspeccion` | Inspección de casco/daños. | FK `buque`, FK `usuario`. |
| 14 | `inspeccion_zona` | Zona/daño de una inspección. | FK `inspeccion` (CASCADE), FK `maquinaria` (SET NULL); `partes text[]`, `severidad`, `estado`. |
| 15 | `resolucion` | Resolución de un daño (1:1 con zona). | FK `zona` único (CASCADE), FK `usuario` (SET NULL). |
| 16 | `alarma` | Alarma del sistema. | `clave` única (deduplicación); FK `estancia`/`maquinaria` (SET NULL). |
| 17 | `rendimiento_material` | Rendimiento típico de una jornada por material: base del objetivo y manos con que se midió. Añadida en `V5`. | `material` único; `fuente` HISTORICO/MANUAL; `t_jornada_base > 0`. |

### 4.3 Diagrama de relaciones (resumen)

```
usuario ──< intervencion >── maquinaria ──> buque
usuario ──< inspeccion ──< inspeccion_zona ──1:1── resolucion
                     │              └──> maquinaria (opcional)
                     └──> buque
buque ──< mano_jornada
buque ──< jornada >── usuario (cerrada_por, opcional)
rendimiento_material  (por nombre de material, sin FK)
material ──< almacen_stock >── almacen
material ──< campa_stock   >── campa
material ──< estancia ──< alarma >── maquinaria
```

Las claves foráneas usan `ON DELETE CASCADE` cuando el hijo no tiene sentido sin el padre
(p. ej. la `jornada` de un buque, `inspeccion_zona` de una inspección) y `ON DELETE SET
NULL` cuando la relación es opcional (p. ej. la maquinaria asignada a un buque).

---

## 5. Seguridad: autenticación y autorización

### 5.1 Autenticación (JWT, *stateless*)

1. El cliente envía `POST /api/auth/login` con email y contraseña.
2. El servicio busca el usuario, comprueba que está activo y **verifica la contraseña con
   BCrypt** (`passwordEncoder.matches`).
3. Si es válido, `JwtService` genera un **JSON Web Token (HS256)** con *payload*
   `{ sub = email, id, nombre, rol }` y una caducidad de 8 horas.
4. El cliente guarda el token y lo envía en cada petición mediante la cabecera
   `Authorization: Bearer <token>`.

No se guarda estado de sesión en el servidor: cada petición se autentica de forma
independiente a partir del token (arquitectura *stateless*, escalable horizontalmente).

### 5.2 Flujo de verificación por petición

- `JwtAuthFilter` (un `OncePerRequestFilter`) intercepta cada petición, valida el token y
  coloca en el contexto de seguridad un principal ligero `AuthUser` con la autoridad
  `ROLE_<rol>`.
- Si el token falta o es inválido, la petición continúa sin autenticar y el *entry point* de
  Spring Security responde **401** en formato JSON uniforme.

### 5.3 Autorización por roles

Se aplica a nivel de método con `@PreAuthorize` (`@EnableMethodSecurity`):

| Acción | Rol mínimo |
|---|---|
| Lectura (GET) | Cualquier usuario autenticado |
| Crear / editar (POST/PUT en buques, maquinaria, almacenes, campas, materiales) | `SUPERVISOR` o `ADMIN` |
| Borrar (DELETE) y gestión de usuarios | `ADMIN` |
| Estancias, intervenciones e inspecciones (POST/PATCH) | Solo autenticación (la acción se imputa al usuario del token) |

Rutas públicas: `POST /api/auth/login`, `GET /api/health` y la documentación Swagger.

### 5.4 CORS

`CorsConfig` habilita el origen del frontend (`http://localhost:5173` por defecto,
configurable por variable de entorno) para los métodos y cabeceras necesarios.

---

## 6. Diseño de la API REST

### 6.1 Convenciones

- Prefijo común `/api`, un recurso por dominio, verbos HTTP semánticos (GET/POST/PUT/PATCH/DELETE).
- **Nunca se exponen entidades JPA**: entrada y salida son *records* (`dto/`), lo que
  desacopla el contrato público del modelo interno.
- Los campos tipo enumerado que llegan como texto (`tipo`, `estado`, `severidad`) se
  **normalizan** (mayúsculas, sustitución de espacios por `_`) antes de convertirse al enum.
- Respuestas de error **uniformes**: `{ "error": "mensaje" }` (ver sección 7).

### 6.2 Inventario de endpoints

**Autenticación** (`/api/auth`)
| Método | Ruta | Acceso |
|---|---|---|
| POST | `/login` | Público |
| GET | `/me` | Autenticado |
| GET | `/usuarios` | ADMIN |
| POST | `/usuarios` | ADMIN (alta de usuario) |

**Salud** — `GET /api/health` (público).

**Buques** (`/api/buques`)
| Método | Ruta | Acceso |
|---|---|---|
| GET | `/` · `/{id}` | Autenticado |
| POST | `/` | SUPERVISOR/ADMIN |
| PUT | `/{id}` | SUPERVISOR/ADMIN |
| DELETE | `/{id}` | ADMIN |
| PUT | `/{id}/manos/{jornada}` | Autenticado |
| GET | `/{id}/seguimiento` | Autenticado (avance, ritmo, jornada activa y fin previsto/proyectado) |
| GET | `/{id}/jornadas` | Autenticado (objetivo vs real por jornada — dashboard) |
| POST | `/{id}/jornadas/cierre` | Autenticado (única entrada de toneladas reales) |
| PUT | `/{id}/jornadas/manos` | Autenticado (declara las manos de una jornada) |

**Operaciones** (`/api/operaciones`): GET `/salidas` (salidas de báscula por material), GET
`/muelle` (material sin retirar en muelle). Ambas autenticadas.

**Materiales** (`/api/materiales`): GET (autenticado), POST (SUPERVISOR/ADMIN).

**Almacenes** (`/api/almacenes`) y **Campas** (`/api/campas`)
| Método | Ruta | Acceso |
|---|---|---|
| GET | `/` · `/{id}` | Autenticado |
| POST | `/` · PUT `/{id}` | SUPERVISOR/ADMIN |
| POST | `/{id}/stock` | SUPERVISOR/ADMIN |
| PUT | `/stock/{stockId}` | Autenticado |
| DELETE | `/{id}` | ADMIN |

**Estancias** (`/api/estancias`) — todas solo requieren autenticación
| Método | Ruta |
|---|---|
| GET | `/` (`?todas=true` para historial) · `/{id}` |
| POST | `/` (registrar entrada) |
| PATCH | `/{id}` (actualizar estado/pesada/salida) |
| DELETE | `/{id}` |

**Maquinaria** (`/api/maquinaria`): GET `/` y `/{id}` (autenticado), POST/PUT (SUPERVISOR/ADMIN), DELETE (ADMIN).

**Intervenciones** (`/api/intervenciones`): GET `/` (`?maquinariaId`, `?limit`) y `/{id}`; POST (autenticado, imputado al usuario); PUT (SUPERVISOR/ADMIN); DELETE (ADMIN).

**Inspecciones** (`/api/inspecciones`): GET `/` (`?buqueId`) y `/{id}`; POST `/` (crea inspección con zonas anidadas); POST `/{id}/zonas`; POST `/zonas/{zonaId}/resolver`; DELETE (ADMIN).

**Alarmas** (`/api/alarmas`): GET `/` (`?resuelta=true` para histórico); GET `/resumen` (conteo por severidad); PATCH `/{id}/reconocer`; PATCH `/{id}/resolver`.

---

## 7. Gestión de errores

`GlobalExceptionHandler` (`@RestControllerAdvice`) centraliza todas las excepciones y las
traduce a un JSON uniforme `{ "error": "..." }` con el código HTTP adecuado:

- `ApiException` — excepción de negocio con estado explícito (`badRequest`, `unauthorized`,
  `forbidden`, `notFound`, `conflict`).
- `MethodArgumentNotValidException` — fallos de Bean Validation → **400** con el mensaje.
- `AccessDeniedException` — autorización denegada → **403**.
- Cualquier otra excepción → **500** controlado.

Los errores 401/403 originados en el propio filtro de seguridad también se serializan con el
mismo formato, de modo que **toda** la API responde errores de forma homogénea.

---

## 8. Persistencia y migraciones

### 8.1 Flyway como única fuente del esquema

El esquema de base de datos **no** lo genera Hibernate (`ddl-auto: none`): lo define
íntegramente Flyway mediante scripts versionados en `src/main/resources/db/migration/`:

- `V1__init.sql` — tipos `ENUM`, 16 tablas, índices, restricciones de unicidad y un *trigger*
  que mantiene `actualizada_en` en la tabla `alarma`.
- `V2__seed.sql` — datos de prueba (ver sección 11).

En cada arranque, Flyway comprueba qué migraciones se han aplicado (tabla
`flyway_schema_history`) y ejecuta solo las nuevas. Un cambio de esquema se realiza **siempre**
añadiendo un nuevo `V<n>__descripcion.sql`, nunca editando una migración ya aplicada.

### 8.2 Mapeo de tipos especiales de PostgreSQL

- **Enums nativos**: las columnas de tipo `ENUM` se mapean con
  `@JdbcTypeCode(SqlTypes.NAMED_ENUM)` y `columnDefinition = "<tipo_enum>"`, que es el
  mecanismo de Hibernate 6 para enums nombrados de PostgreSQL.
- **Arrays**: la columna `partes text[]` de `inspeccion_zona` se mapea a `List<String>` con
  `@JdbcTypeCode(SqlTypes.ARRAY)`.

### 8.3 Repositorios

Cada entidad principal tiene una interfaz que extiende `JpaRepository`, con *query methods*
derivados del nombre (p. ej. `findBySalidaEnIsNullOrderByEntradaEnDesc`) y alguna consulta
`@Query` para agregaciones (conteo de alarmas por severidad, stock por debajo del mínimo).

---

## 9. Worker de alarmas (tarea programada)

`AlarmWorker` se ejecuta cada 60 segundos mediante `@Scheduled(fixedRate = 60_000)` dentro del
mismo proceso (sin sistemas de colas externos). En cada ciclo revisa dos condiciones:

1. **Camiones** (`CAMION_TIEMPO`): para cada estancia activa (sin salida registrada), calcula
   los minutos transcurridos desde la entrada; si superan un umbral genera una alarma de
   severidad `MEDIA` que escala a `ALTA` pasado un segundo umbral.
2. **Stock** (`STOCK_MINIMO`): para cada línea de stock por debajo de su mínimo (el de la línea
   o, en su defecto, el del material) genera una alarma cuya severidad depende de lo bajo que
   esté el stock.

**Idempotencia por `clave`**: cada alarma tiene una clave sintética única
(`TRK-<estanciaId>`, `STK-A-<id>`, `STK-C-<id>`). El worker hace *upsert* por esa clave, de
modo que reejecutarse no duplica alarmas; y **resuelve automáticamente** las alarmas cuya causa
ha desaparecido (el camión salió, o el stock volvió por encima del mínimo).

---

## 10. Reglas de negocio destacadas

- **Login seguro**: mensaje de error genérico ("Credenciales incorrectas") para no revelar si
  un email existe; se comprueba además que el usuario esté activo.
- **Catálogo de materiales normalizado**: el stock y las estancias referencian un `material`
  del catálogo. Los endpoints aceptan `materialId` o, alternativamente, `material` (nombre),
  que se busca o se crea automáticamente en el catálogo.
- **Actualización de stock al finalizar una estancia**: cuando un camión registra su salida, si
  su destino (campo de texto `almacen`) coincide con un almacén o campa existente y transporta
  un material, se incrementa el stock correspondiente con la cantidad manipulada (diferencia de
  pesadas). Además, se resuelven automáticamente las alarmas activas de esa estancia.
- **Seguimiento de la descarga**: `GET /api/buques/{id}/seguimiento` devuelve el avance por
  jornadas cerradas, el ritmo real, la jornada activa con su objetivo y las dos fechas de fin
  (prevista y proyectada) con su desviación. El objetivo de cada jornada sale del rendimiento
  histórico del material escalado por las manos, con rendimiento decreciente (ver
  `ESTIMADOR.md`). Sustituye al antiguo `GET /api/buques/{id}/resumen`, retirado junto con
  `descarga_jornada` y su estimador lineal.
- **Inspecciones con zonas y resolución**: una inspección se crea con sus zonas de daño
  anidadas; cada zona puede resolverse (marcándola `RESUELTO` y registrando una `resolucion`
  1:1 con técnico, fecha y notas).

---

## 11. Datos de prueba

`V2__seed.sql` puebla la base con datos realistas de forma **idempotente** (usa `ON CONFLICT` y
resuelve las claves foráneas por campos únicos):

- **3 usuarios**: `operario@psc.es`, `supervisor@psc.es`, `admin@psc.es`; contraseña `<rol>123`
  (almacenada con hash BCrypt).
- 10 materiales, 4 almacenes, 3 campas (con stocks, algunos por debajo del mínimo para
  disparar alarmas), 3 buques (con descargas y manos por jornada), maquinaria, intervenciones,
  una inspección con zonas y resolución, y estancias de camiones (una activa que dispara alarma
  de tiempo).

---

## 12. Justificación de las decisiones de diseño

| Decisión | Motivo |
|---|---|
| **Arquitectura en capas** (controller/service/repository) | Separación de responsabilidades, testabilidad y mantenibilidad; el controlador no contiene lógica de negocio. |
| **DTOs (records) en lugar de exponer entidades** | Desacopla el contrato de la API del modelo de persistencia; evita fugas de datos y problemas de serialización de relaciones perezosas. |
| **Interfaz + implementación en la capa de servicio** | Permite programar contra abstracciones y facilita el reemplazo o el testeo con dobles. |
| **JWT stateless** | Escalabilidad (sin sesión en servidor) y sencillez de integración con un frontend SPA. |
| **Autorización con `@PreAuthorize`** | Declarativa, próxima al método que protege y fácil de auditar. |
| **Flyway en vez de `ddl-auto`** | Esquema versionado, reproducible y revisable; evita cambios de esquema descontrolados en producción. |
| **Enums nativos de PostgreSQL** | Integridad a nivel de base de datos (solo se admiten valores válidos) frente a `VARCHAR` libre. |
| **Catálogo de materiales** | Normalización: evita duplicados y erratas del texto libre y permite definir stock mínimo por material. |
| **Worker con *upsert* por clave** | Garantiza idempotencia: la generación periódica de alarmas no crea duplicados. |
| **Errores uniformes `{error}`** | Contrato de error predecible para el frontend. |

---

## 13. Ejecución

**Desarrollo local** (Postgres disponible):
```bash
cd spring-server
mvn spring-boot:run        # API en http://localhost:4000
```
Documentación interactiva: `http://localhost:4000/swagger-ui.html`.

**Con Docker** (Postgres + backend):
```bash
docker compose up --build
```

Configuración por variables de entorno: `DATABASE_URL`, `DATABASE_USERNAME`,
`DATABASE_PASSWORD`, `JWT_SECRET`, `JWT_EXPIRATION_MS`, `CORS_ORIGIN`, `PORT`.

---

## 14. Líneas de mejora futuras

- Añadir una **suite de pruebas** (unitarias de servicios y de integración con Testcontainers).
- **Paginación** estándar en los listados grandes.
- **Refresh tokens** y expiración/renovación de sesión más fina.
- Externalizar el worker a un **planificador distribuido** (p. ej. Quartz) si se despliega en
  varias instancias, para evitar ejecuciones duplicadas.
- **Auditoría** (usuario y fecha de creación/modificación) transversal.
- Tipos de alarma adicionales (`MAQUINARIA`, `SISTEMA`) y notificaciones en tiempo real
  (WebSocket/SSE).
```
