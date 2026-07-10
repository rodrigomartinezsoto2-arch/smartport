# Diagramas del backend (Mermaid)

Pega cada bloque en https://mermaid.live y exporta a SVG/PNG para la memoria del TFG.
(En draw.io: Arrange → Insert → Advanced → Mermaid.)

---

## 1. Arquitectura por capas

```mermaid
flowchart TB
  subgraph CLI[Cliente]
    FE["Frontend web<br/>(JSON REST + JWT)"]
  end

  subgraph API["Backend — Spring Boot (:4000)"]
    direction TB
    SEC[["JwtAuthFilter<br/>Spring Security"]]
    C["Controladores REST<br/>@RestController"]
    S["Servicios<br/>interfaz + implementación"]
    R["Repositorios<br/>Spring Data JPA"]
    EX[["GlobalExceptionHandler<br/>@RestControllerAdvice"]]
    SCH[["AlarmWorker<br/>@Scheduled (60 s)"]]
  end

  DB[("PostgreSQL<br/>esquema gestionado por Flyway")]

  FE -->|"HTTP / REST"| SEC --> C
  C -->|"DTOs (records)"| S
  S -->|"Entidades JPA"| R
  R -->|"SQL"| DB
  SCH -->|"genera alarmas"| S
  C -. errores .-> EX
  EX -. "{ error }" .-> FE
```

---

## 2. Secuencia: login y petición autenticada (JWT)

```mermaid
sequenceDiagram
  actor U as Cliente
  participant F as JwtAuthFilter
  participant Ct as Controller
  participant Sv as Service
  participant Rp as Repository
  participant DB as PostgreSQL

  rect rgb(238, 245, 255)
  Note over U,DB: 1) Autenticación
  U->>Ct: POST /api/auth/login (email, password)
  Ct->>Sv: login()
  Sv->>Rp: findByEmail()
  Rp->>DB: SELECT usuario
  DB-->>Rp: usuario
  Rp-->>Sv: usuario
  Sv->>Sv: BCrypt.matches() + genera JWT
  Sv-->>Ct: token + datos usuario
  Ct-->>U: 200 { token, user }
  end

  rect rgb(238, 255, 245)
  Note over U,DB: 2) Petición autenticada
  U->>F: GET /api/buques (Authorization: Bearer token)
  F->>F: valida JWT y fija AuthUser (ROLE_x)
  F->>Ct: continúa la cadena
  Ct->>Sv: listar()
  Sv->>Rp: findAll()
  Rp->>DB: SELECT
  DB-->>Rp: filas
  Rp-->>Sv: entidades
  Sv-->>Ct: DTOs
  Ct-->>U: 200 [ ... ]
  end
```

---

## 3. Despliegue / componentes

```mermaid
flowchart LR
  B["Navegador<br/>Frontend (SPA)"]

  subgraph D["docker compose"]
    API["Spring Boot API<br/>Tomcat embebido (:4000)"]
    PG[("PostgreSQL (:5432)")]
    API -->|"JDBC"| PG
  end

  FL["flask-api<br/>scraping VesselFinder (:5000)"]

  B -->|"REST /api (:4000)"| API
  B -.->|"scraping buques"| FL
```

---

## 4. (Opcional) Paquetes del backend

```mermaid
flowchart TB
  CTRL["controller"] --> SVC["service (+ impl)"]
  SVC --> REPO["repository"]
  REPO --> MODEL["model (entidades + enums)"]
  CTRL --> DTO["dto"]
  SVC --> DTO
  CFG["config<br/>(SecurityConfig, CorsConfig, JwtAuthFilter)"]
  EXC["exception"]
  SCHED["scheduler (AlarmWorker)"] --> SVC
  CFG -.protege.-> CTRL
  EXC -.captura.-> CTRL
```
