# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project

SmartPort — a port terminal management dashboard (TFG/university project for "Terminal ntech", Puerto Sur Castellón). It tracks vessels (buques), machinery (maquinaria), maintenance interventions, hull/damage inspections, warehouse (almacenes) and yard (campas) stock, truck stays (estancias), and alarms.

The repo contains **one real backend, one standalone scraping service, and one static frontend** — do not assume changes in one affect the others:

- **`spring-server/`** — the real backend: **Java 17 + Spring Boot 3.3 (Maven)**, Spring Web / Data JPA / Security (JWT) / Bean Validation, PostgreSQL + **Flyway** migrations, springdoc-openapi (Swagger), and a `@Scheduled` alarm-generation worker. This is where almost all backend work happens. (It replaced an earlier Node/Express + Prisma backend, which lived in `server/` and has been removed — recoverable from git history if ever needed.)
- **`flask-api/`** — a separate, standalone Flask + SQLite service that scrapes vessel data from VesselFinder (`cloudscraper`/`BeautifulSoup`/`playwright`) and serves the `client/` folder statically on port 5000. Its `/api/buques` routes are unrelated to the Spring backend. Only touch this when a task explicitly concerns vessel scraping.
- **`client/`** — a single-page vanilla JS/HTML/CSS frontend with no build step, consumed by the Spring backend.

## Commands

All backend commands run from `spring-server/` (Maven; no wrapper — uses the system `mvn`).

```bash
mvn spring-boot:run                 # run API + frontend on http://localhost:4000 (applies Flyway migrations on boot)
mvn clean package                    # build the executable jar (target/smartport-api-1.0.0.jar)
mvn clean package -DskipTests        # build without tests
mvn compile                          # quick compile check
```

App UI: `http://localhost:4000` · Swagger UI: `http://localhost:4000/swagger-ui.html`. There is no lint config. There is no build step for `client/` — it's served as static files straight from the source folder.

### Database & running the stack

- **Local dev (this machine):** a native **PostgreSQL runs on port `:5433`** (not 5432), database `smartport`, user `smartport` / `smartport123`. The Spring backend uses its own schema **`spring`** inside that DB (the `public` schema held the old Prisma tables). `application.yml` already defaults to `jdbc:postgresql://localhost:5433/smartport?currentSchema=spring`, so `mvn spring-boot:run` works with no env vars. See the `spring-backend-db-setup` memory for details.
- **Docker:** `docker compose up --build` from repo root — starts Postgres (`db`, exposed on host port **5434** to avoid clashing with the native Postgres) + the Spring `api` on `:4000`. Flyway runs `V1__init.sql` then `V2__seed.sql` on first boot. Config is overridden via env vars (`DATABASE_URL`, `DATABASE_USERNAME`, `DATABASE_PASSWORD`, `JWT_SECRET`, `CORS_ORIGIN`, `PORT`).
- **Running the frontend:** the Spring backend also serves `client/` as static content (`spring.web.resources.static-locations` = `file:../client/`, relative to `spring-server/`), so `mvn spring-boot:run` is the *only* process you need — open **`http://localhost:4000`**. Everything then lives on one origin and CORS never applies. `SecurityConfig` explicitly permits the static paths (`/`, `/index.html`, `/css/**`, `/js/**`, images); without that `.anyRequest().authenticated()` would answer `index.html` with a 401.
- Serving `client/` from a *separate* static server still works but is the fragile path: `CorsConfig` only allows the origins in `smartport.cors.allowed-origins` (default **`http://localhost:5173`** — a leftover from a planned React frontend), so any other port, and `file://` (origin `null`), gets its response blocked by the browser even though the backend replies normally. Symptom: the page loads but silently falls back to offline mode.
- `client/js/api.js` points at `http://localhost:4000/api` (absolute, so it works both same-origin and cross-origin) and probes `/api/health` on load. If the API is unreachable it falls back to an offline mode using static demo data baked into `app.js` — don't be surprised if UI changes appear to "work" with no backend running. Note the offline fallback is silent: a CORS block looks exactly like "backend down".
- The Flask service (`flask-api/`) is run separately with `python app.py` (port 5000) and needs `pip install -r flask-api/requirements.txt`; it has its own SQLite file (`puerto_tfg.db`) auto-created via `init_db()`.

## Architecture — `spring-server/`

Package root `es.psc.smartport`, layered as `config` · `controller` · `service` (interfaces) + `service/impl` · `repository` · `model` (JPA entities + enums) · `dto` (Java records) · `exception` · `scheduler`.

- **Routing:** one `@RestController` per domain under `/api/<domain>` (`auth`, `buques`, `maquinaria`, `intervenciones`, `inspecciones`, `almacenes`, `campas`, `estancias`, `alarmas`, `operaciones`, plus `materiales` and `health`). Route paths and JSON shapes were kept **identical to the old Node backend** so the frontend didn't change. Controllers are thin; business logic lives in `service/impl/*`.
- **Auth & roles:** stateless JWT. `config/JwtAuthFilter` verifies the `Bearer` token and sets an `AuthUser` principal with authority `ROLE_<rol>`; `config/SecurityConfig` (`@EnableMethodSecurity`) permits `/api/health`, `/api/auth/login` and Swagger, and requires auth elsewhere. Role gating is per-method with `@PreAuthorize`: reads = any authenticated user; create/edit = `SUPERVISOR`/`ADMIN`; delete & user management = `ADMIN`; `estancias`/`intervenciones`/`inspecciones` writes only require authentication (imputed to the token user via `@AuthenticationPrincipal AuthUser`). `JwtService` uses jjwt 0.12.x; passwords are BCrypt. Follow the existing per-method `@PreAuthorize` pattern for new routes.
- **Errors:** `exception/GlobalExceptionHandler` (`@RestControllerAdvice`) formats everything as `{ "error": message }` (validation, `ApiException`, 401/403). Throw `ApiException.badRequest/unauthorized/forbidden/notFound/conflict(...)` from services. Enum-like string fields from the client (`tipo`, `estado`, `severidad`) are normalized with `.toUpperCase().replace(...)` in the service before mapping to the enum — mirror this for new enum fields.
- **DTOs:** never expose entities. Requests/responses are `record`s in `dto/`, usually with a static `from(entity)` mapper; nested refs reuse `BuqueRefDto`/`UsuarioRefDto`/`MaquinariaRefDto`/`EstanciaRefDto`.
- **Persistence:** `schema.prisma` is gone — the schema is owned entirely by **Flyway** (`src/main/resources/db/migration/V1__init.sql` = 16 tables + 9 native PostgreSQL enum types + a trigger; `V2__seed.sql` = demo data; `V3`–`V8` add the jornada/rendimiento subsystem and retire the abandoned lote balance). Hibernate is `ddl-auto: none` (never touches DDL). Native PG enums are mapped with `@JdbcTypeCode(SqlTypes.NAMED_ENUM)` + `columnDefinition = "<enum_type>"`; the `partes text[]` column uses `SqlTypes.ARRAY`. **Schema changes go through a new `V<n>__*.sql` migration**, never `ddl-auto` or editing an applied migration.
- **Data model** (one flat schema): `Buque` 1–N `Jornada`/`ManoJornada`/`Maquinaria`/`Inspeccion`; `Maquinaria` N–1 `Buque` (nullable) and 1–N `Intervencion`; `Inspeccion` 1–N `InspeccionZona` (a hull-damage entry) with an optional 1–1 `Resolucion`; `Estancia` (a truck's visit) 1–N `Alarma`. A **`Material` catalog** normalizes what the Node backend stored as free text: `AlmacenStock`/`CampaStock`/`Estancia` reference `material_id`. Stock and estancia endpoints accept either `materialId` or `material` (a name — found-or-created in the catalog). FKs to `Buque`/`Maquinaria` use `SetNull` or `Cascade` — check `V1__init.sql` before assuming delete behavior.
- **Jornadas & rendimiento** (see `ESTIMADOR.md`): a vessel's unloading is tracked as `Jornada` rows (date + `FranjaHoraria` + palas/grúas + objetivo + `real_t`, closed manually by the operator — the only entry point for measured tonnage). `ObjetivoJornadaService` derives each jornada's target from `RendimientoMaterial` (per-material historical average, learned by `recalcularDesdeHistorico()` from `JornadaRepository.ritmoPorMaterial()`, never overwriting `fuente = MANUAL` rows) scaled by a diminishing-returns factor over `palas + grúas`. `JornadaService` serves the whole state at `GET /api/buques/{id}/seguimiento`. The earlier `descarga_jornada` table and its linear estimator behind `GET /api/buques/{id}/resumen` were **removed** (migrated in `V5`) — don't reintroduce either.
- **Alarm worker:** `scheduler/AlarmWorker` runs `@Scheduled(fixedRate = 60_000)` in-process. It upserts/resolves `Alarma` rows keyed by a synthetic `clave` so re-runs are idempotent: `TRK-<estanciaId>` for trucks over time in the terminal (`CAMION_TIEMPO`, escalates MEDIA→ALTA), and `STK-A-<id>`/`STK-C-<id>` for stock below minimum (`STOCK_MINIMO`). Follow this upsert-by-`clave` pattern for new alarm types.
- **Seed:** `V2__seed.sql` is the source of truth for demo data (3 users at fixed emails — `operario@psc.es` / `supervisor@psc.es` / `admin@psc.es`, all with password `<rol>123`, BCrypt-hashed). It uses `ON CONFLICT` and resolves FKs by unique fields, so it stays idempotent — follow that style for new seed rows.

## Architecture — `client/`

- No framework, no bundler, no modules — `client/index.html` loads Chart.js, Leaflet, and Lucide from CDNs, then `js/map.js`, `js/api.js`, `js/app.js` as plain scripts sharing the global scope.
- `js/app.js` (~3300 lines) is the entire UI: per-section render functions keyed by prefix (`maq*` for maquinaria/devices, `dev*` for the IoT device map panel, `alm*` for almacenes, `alarmas*`, `est*` for estancias, buque-related top-level functions). State is held in plain module-level variables/objects (e.g. `maqState`, `devState`), not a framework store. When adding a new section, follow the existing `<prefix>State` + `<prefix>Render()` + `<prefix>Set*()` convention.
- `js/api.js` is a thin fetch wrapper (`apiGet/apiPost/apiPut/apiPatch/apiDelete`) plus **offline-first fallback logic**: on load it probes `/api/health`; if the backend is down it hides the login overlay and the app runs entirely off static demo arrays defined in `app.js` (e.g. `BUQUES_STATIC`). When the backend is up, `apiLoadAll()` merges live DB rows (`BUQUES_MANUAL`, tagged with `id: 'db-<id>'`) into the same rendering path as the static demo rows — real vessels are deduplicated against static ones by `imo`. Keep this dual-source merge in mind when changing how any entity is rendered: it usually needs to handle both static-demo and DB-backed shapes.
- `js/map.js` defines the static `DEVICES` array (IoT device pins with `x`/`y` percentage coordinates over `mapa_terminal.png`) used to render the terminal map overlay; it's hand-authored fixture data, not fetched from any backend.

## Conventions

- Domain language is Spanish throughout (models, fields, routes, variables — e.g. `buques`, `maquinaria`, `estancias`, `jornada`). Keep new code consistent with this rather than introducing English names.
- Schema changes are **Flyway migrations only** — add a new `V<n>__description.sql` under `src/main/resources/db/migration/`; never rely on Hibernate `ddl-auto` (it's `none`) and never edit a migration that has already been applied.
