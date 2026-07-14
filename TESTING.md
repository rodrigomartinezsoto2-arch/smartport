# Testing — SmartPort (backend Spring Boot)

Documentación de la estrategia de pruebas del backend `spring-server/`. Sirve de
referencia para la memoria del TFG.

## Resumen

El backend se prueba en **cinco niveles**, de lo más rápido y aislado a lo más
realista, siguiendo la pirámide de tests:

| Fase | Tipo | Herramientas | Nº aprox. | BD |
|------|------|--------------|-----------|-----|
| 1 | Unitarios de servicio | JUnit 5 + Mockito + AssertJ | 84 | No (mocks) |
| 2 | Repositorio / mapeos | `@DataJpaTest` + PostgreSQL real | 17 | Sí |
| 3 | Capa web y seguridad | `@WebMvcTest` + MockMvc + spring-security-test | 28 | No (servicios mock) |
| 4 | Integración end-to-end | `@SpringBootTest` + `TestRestTemplate` + PostgreSQL real | 8 | Sí |
| — | Smoke (arranque de contexto) | `@SpringBootTest` | 1 | Sí |

En total **~136 tests**. Las fases 1–3 y el smoke corren con **surefire** (`mvn test`);
la fase 4 (tests `*IT`) corre con **failsafe** (`mvn verify`).

## Cómo ejecutar

Requisito imprescindible: **Docker en marcha** (las fases 2 y 4 levantan un
PostgreSQL real y desechable; ver más abajo). La imagen `postgres:16-alpine` debe
estar disponible — es la misma que usa `docker-compose.yml`.

```bash
cd spring-server

mvn test          # unit + repositorio + web + smoke (surefire)
mvn verify        # todo lo anterior + integración e2e (failsafe) + informe de cobertura
```

- Informe de cobertura JaCoCo (tras `mvn verify`): `spring-server/target/site/jacoco/index.html`.
- No hay tests en rojo: `mvn verify` termina en `BUILD SUCCESS`.

## Infraestructura de test

- **`support/TestPostgres`** — arranca un contenedor `postgres:16-alpine`
  **desechable, uno por JVM**, y lo reutilizan todos los tests que necesitan BD.
  Flyway aplica las migraciones reales `V1__init.sql` (esquema, 16 tablas, 9 enums
  nativos, trigger) y `V2__seed.sql` (datos demo), de modo que los tests **también
  validan que las migraciones son correctas**. El contenedor se elimina solo
  (`docker run --rm` + shutdown hook).
- **`support/AbstractIntegrationTest`** — base `@SpringBootTest` (puerto aleatorio).
- **`support/AbstractRepositoryTest`** — base `@DataJpaTest` (`replace = NONE`).
- **`support/IntegrationTestSupport`** — helpers de login/HTTP sobre `TestRestTemplate`.
- **`support/TestDataFactory`** — builders de entidades válidas mínimas.
- **`web/WebSecurityTestConfig`** — importa la seguridad real (SecurityConfig con
  `@EnableMethodSecurity`, filtro JWT, CORS) en los `@WebMvcTest`.

### Nota importante: PostgreSQL real por CLI en vez de Testcontainers

El plan original pedía **Testcontainers**. En esta máquina no es viable: **Docker
Engine 29** (API 1.54) devuelve **HTTP 400** al cliente Java `docker-java` que
empaqueta Testcontainers 1.x (incompatibilidad del *framing* sobre el named pipe de
Windows). Se reprodujo con docker-java 3.3.6, 3.4.2 y forzando API 1.44; el **CLI de
Docker, en cambio, funciona perfectamente**.

La solución (`TestPostgres`) **conserva todo lo que pedía el plan** — PostgreSQL real
con enums nativos y arrays `TEXT[]`, migraciones Flyway reales, contenedor efímero por
ejecución, **cero H2** — pero arranca el contenedor con `docker run` (CLI) en lugar del
cliente Java roto. Es transparente para cómo se escriben y ejecutan los tests: `mvn test`
/ `mvn verify` siguen funcionando con solo tener Docker en marcha.

> Si en el futuro Testcontainers publica una versión compatible con Docker 29, migrar
> `TestPostgres` a `PostgreSQLContainer` es trivial (mismo contrato `register(...)`).

## Qué se prueba en cada fase

### Fase 1 — Unitarios de servicio (Mockito)
Lógica de negocio pura con repositorios mockeados. Lo más crítico:
- **`AlarmWorker`** (reloj `Clock` inyectable para simular el tiempo): umbrales
  MEDIA/ALTA, **upsert idempotente por `clave`**, resolución automática, camión
  cisterna, stock bajo mínimo (propio y heredado del material) y su resolución.
- **Estancias**: alta, **cierre con incremento de stock** (almacén/campa) por la
  diferencia de pesadas, resolución de alarmas, destino desconocido.
- **Autenticación**: login con **mensaje genérico** (no filtra si el email existe),
  usuario inactivo, alta y roles; **`JwtService`** (roundtrip de claims, expirado,
  manipulado, otro secreto).
- **Buques** (resumen agregado por jornada, upsert de manos), **inspecciones**
  (zonas anidadas, resolución), **materiales** (found-or-created), y el resto de
  servicios CRUD (alarmas, almacenes, campas, maquinaria, intervenciones).

### Fase 2 — Repositorio (`@DataJpaTest` + PostgreSQL real)
- **Enums nativos** (`estado_camion`, `tipo_alarma`…) y **array `TEXT[]`**
  (`inspeccion_zona.partes`) — ida y vuelta.
- **Restricciones de unicidad** (email, IMO, clave de alarma, `(almacen,material)`,
  `(buque,jornada,tipo)`) → `DataIntegrityViolationException`.
- **Query methods** (estancias activas, `findByClave`, conteo por severidad,
  `findBajoMinimo`).
- **Cascadas** (`CASCADE` de buque→descargas/manos e inspección→zonas; `SET NULL`
  de estancia→alarma) y **trigger** `actualizada_en`.

### Fase 3 — Capa web (`@WebMvcTest` + MockMvc)
Contrato HTTP y **seguridad real** (servicios mockeados):
- Serialización y códigos (200/201/400/401/403/404) con cuerpo `{"error": ...}`.
- Validación Bean Validation → 400.
- **Autorización por rol**: lectura autenticada; crear/editar `SUPERVISOR`/`ADMIN`;
  borrar y gestión de usuarios solo `ADMIN`; estancias solo autenticación; rutas
  públicas (login) accesibles sin token.

### Fase 4 — Integración end-to-end (`@SpringBootTest` + `TestRestTemplate`)
Flujos completos contra la BD real:
1. **Camión**: login → entrada → aparece en activas → salida en almacén existente →
   FINALIZADO, fuera de activas y **stock incrementado con la diferencia de pesadas**.
2. **Alarma**: worker crea MEDIA → escala a ALTA (**misma alarma**) → resuelta al cerrar.
3. **Autorización real**: admin crea supervisor; el supervisor crea buque (201) pero
   no borra (403).
4. **Resumen de buque**: 3 descargas por jornada → agregación correcta.
5. **Seed Flyway**: login del admin semilla, buques del seed y alarma `STOCK_MINIMO`.

## Cobertura (JaCoCo)

Fusiona la cobertura de unit (surefire) e integración (failsafe). Foco en la lógica
de negocio (`service` + `scheduler`).

| Paquete | Líneas | Ramas |
|---------|:------:|:-----:|
| `config` | 96.6% | 62.5% |
| `controller` | 53.3% | — |
| `dto` | 89.6% | 66.7% |
| `exception` | 89.5% | 0.0% |
| `model` | 100.0% | 50.0% |
| `scheduler` | **97.6%** | 79.5% |
| `service` | 100.0% | — |
| `service.impl` | **83.9%** | 58.9% |
| **TOTAL** | **84.8%** | 62.7% |

**Lógica de negocio (`service` + `service.impl` + `scheduler`): 86.4 % de líneas**,
por encima del objetivo del 80 %. Los controllers y DTOs, que solo delegan/mapean, se
cubren de forma indirecta por las fases 3 y 4 y no son el foco.

## Hallazgos (comportamiento a mejorar, no corregido en los tests)

- **Violación de unicidad de IMO al crear un buque → HTTP 500, no 409.**
  `BuqueServiceImpl.crear` no comprueba el IMO antes de insertar, así que la
  restricción de BD lanza `DataIntegrityViolationException`, que el
  `GlobalExceptionHandler` no traduce y acaba en 500 genérico (lo mismo aplica a
  duplicados de stock `(almacen,material)` / `(campa,material)`). El email y el
  nombre de material **sí** dan 409 porque el servicio los comprueba antes.
  Los tests documentan el comportamiento real (a nivel de repositorio la excepción
  es `DataIntegrityViolationException`). **Fix propuesto (aparte):** añadir
  `@ExceptionHandler(DataIntegrityViolationException.class)` que devuelva 409.
