# Modelos MDA de la funcionalidad «Autorizaciones»

Este documento aplica el enfoque MDA (OMG) a la capacidad **Autorizaciones** y muestra tres vistas del
mismo problema:

| Nivel | Pregunta que responde | No contiene |
|---|---|---|
| **CIM** — *Computation Independent Model* | ¿Qué hace el negocio, con qué vocabulario y reglas? | Frameworks, tablas, protocolos, tipos de datos |
| **PIM** — *Platform Independent Model* | ¿Cómo se estructura la solución con independencia de la plataforma? | Spring, JPA, PostgreSQL, REST, React |
| **PSM** — *Platform Specific Model* | ¿Cómo se implementa con el stack elegido? | Nada: es el reflejo del código |

La fuente normativa sigue siendo `openspec/specs/autorizaciones/spec.md`. Este documento **no crea
requisitos**: los traduce a modelos y, si hay divergencia, prevalece la spec. El PSM refleja el código
en `apps/api` y `apps/web` al 2026-12-13; si el código cambia, esta vista debe actualizarse.

---

## 1. CIM — Modelo independiente de la computación

### 1.1 Propósito de negocio

Un análisis de seguridad solo es legítimo si alguien con autoridad sobre el código lo permitió por
escrito. La funcionalidad **Autorizaciones** existe para responder, antes de cada análisis, a una sola
pregunta:

> ¿El propietario de este proyecto autorizó, por escrito y con vigencia, analizar esta rama?

Todo lo demás —renovar, revocar, verificar el documento, bloquear— son medios para sostener esa
respuesta de forma auditable.

### 1.2 Glosario del dominio

| Término | Significado de negocio |
|---|---|
| **Proyecto** | Repositorio de código con un dueño y, opcionalmente, revisores. |
| **Propietario** | Desarrollador responsable del proyecto; único que puede autorizar, renovar y revocar. |
| **Revisor** | Desarrollador asignado al proyecto; consulta y descarga, pero no gestiona autorizaciones. |
| **Autorización** | Permiso firmado que habilita analizar ciertas ramas durante un periodo. |
| **Documento firmado** | PDF que prueba el consentimiento; se guarda junto a su huella SHA-256. |
| **Huella (SHA-256)** | Valor que permite detectar si el documento almacenado fue alterado. |
| **Rama autorizada** | Rama del repositorio incluida explícitamente en una autorización. |
| **Vigencia** | Tres meses desde el registro; fuera de ella la autorización no habilita nada. |
| **Renovación** | Nueva autorización que sustituye a la anterior, que pasa a `RENOVADA`. |
| **Revocación** | El propietario retira el permiso antes de que venza. |
| **Cobertura** | Condición de una rama que está incluida en una autorización activa y vigente. |
| **Intento bloqueado** | Análisis solicitado sin cobertura; se registra aunque no se ejecute. |

### 1.3 Actores y expectativas

| Actor | Quiere | Le preocupa |
|---|---|---|
| **Propietario** | Autorizar rápido, renovar sin fricción y poder revocar. | Que se analice código que no autorizó o que su permiso se extienda solo. |
| **Revisor** | Ver qué está autorizado y descargar el respaldo. | Que le pidan gestionar permisos que no le corresponden. |
| **Organización** | Evidencia de que todo análisis tuvo permiso vigente. | Autorizaciones ambiguas, vencidas o solapadas. |

### 1.4 Procesos de negocio

```mermaid
flowchart LR
    P[Propietario] -->|P-A1 Registrar autorización| V{¿Documento válido<br/>y ramas libres?}
    V -->|No| R1[Rechazo explicado<br/>sin habilitar ramas]
    V -->|Sí| AUT[Permiso ACTIVO<br/>por 3 meses]

    AUT -->|P-A2 Consultar cobertura| C{¿Rama incluida<br/>y vigente?}
    C -->|Sí| OK[Habilitar análisis]
    C -->|No| BLOQ[Bloquear y registrar intento]

    AUT -->|P-A3 Renovar antes de vencer| AUT2[Nuevo permiso ACTIVO<br/>anterior RENOVADA]
    AUT -->|P-A4 Revocar| REV[Permiso REVOCADO]
    AUT -->|P-A5 Dejar pasar el tiempo| VEN[Permiso VENCIDO]

    AUT -->|P-A6 Descargar respaldo| DOC[PDF entregado<br/>solo si su huella coincide]
```

Reglas de negocio que restringen esos procesos:

| ID | Regla (CIM) |
|---|---|
| **RN-A01** | Una autorización cubre una o más ramas; sin al menos una rama no existe permiso. |
| **RN-A02** | La vigencia es de tres meses desde el registro. |
| **RN-A03** | Una rama no puede estar cubierta por dos permisos activos a la vez. |
| **RN-A04** | Para un cambio por pull request se necesitan autorizadas la rama origen **y** la destino. |
| **RN-A05** | Renovar conserva exactamente las mismas ramas y crea un permiso nuevo; el anterior queda `RENOVADA`. |
| **RN-A06** | Solo se revoca o renueva un permiso `ACTIVA`; uno vencido exige autorización nueva. |
| **RN-A07** | El documento debe ser un PDF con huella SHA-256 verificable; si la huella no coincide, no hay permiso. |
| **RN-A08** | Sin cobertura no se analiza: el intento se registra como bloqueado y se avisa al propietario. |
| **RN-A09** | Solo el propietario gestiona; el revisor consulta y descarga. |
| **RN-A10** | Revocar o vencer no borra historia: los análisis pasados se conservan. |
| **RN-A11** | Registrar el primer permiso de un proyecto identifica a su propietario. |

### 1.5 Modelo conceptual

Solo conceptos y relaciones de negocio, sin atributos técnicos ni operaciones:

```mermaid
classDiagram
    direction LR

    class Desarrollador
    class Proyecto
    class Autorizacion
    class RamaAutorizada
    class DocumentoFirmado
    class SolicitudDeAnalisis

    Proyecto "0..*" --> "1" Desarrollador : tiene propietario
    Proyecto "0..*" --> "0..*" Desarrollador : tiene revisores
    Proyecto "1" --> "0..*" Autorizacion : acumula
    Desarrollador "1" --> "0..*" Autorizacion : otorga
    Autorizacion "1" *-- "1..*" RamaAutorizada : cubre
    Autorizacion "1" *-- "1" DocumentoFirmado : respalda
    RamaAutorizada "0..*" --> "0..*" SolicitudDeAnalisis : habilita
```

Notas de lectura:

- «Acumula» expresa que un proyecto conserva permisos históricos, no solo el vigente.
- «Habilita» es la relación clave del negocio: una solicitud de análisis solo prospera si encuentra una
  rama autorizada vigente. En el CIM esa comprobación es una regla (RN-A04, RN-A08); la forma de
  implementarla es un problema de los niveles siguientes.

---

## 2. PIM — Modelo independiente de la plataforma

El PIM introduce estructura, tipos y responsabilidades, pero **sin** decidir Spring, JPA ni HTTP. Se
modela el permiso como agregado con su documento y sus ramas, y se separan tres colaboradores:
vigencia, integridad del documento y cobertura.

### 2.1 Diagrama de clases

```mermaid
classDiagram
    direction LR

    class Proyecto {
        +Long id
        +String nombre
        +String urlRepositorio
        +String tecnologia
        +esPropietario(Desarrollador d) boolean
        +esRevisor(Desarrollador d) boolean
    }

    class Desarrollador {
        +Long id
        +String nombre
        +String correo
    }

    class Autorizacion {
        +Long id
        +LocalDate fecha
        +LocalDate fechaVencimiento
        +EstadoAutorizacion estado
        +String hashSha256
        +byte[] documento
        +estaVigente(LocalDate hoy) boolean
        +cubre(String rama) boolean
        +renovar() void
        +revocar() void
        +vencer() void
    }

    class RamaAutorizada {
        <<value object>>
        +String nombre
    }

    class DocumentoFirmado {
        <<value object>>
        +byte[] contenido
        +String hashSha256
    }

    class EstadoAutorizacion {
        <<enumeration>>
        ACTIVA
        REVOCADA
        VENCIDA
        RENOVADA
    }

    class PoliticaVigencia {
        +calcularVencimiento(LocalDate fecha) LocalDate
        +esVigente(Autorizacion a, LocalDate hoy) boolean
    }

    class ValidadorDocumento {
        +validar(byte[] pdf) void
        +calcularSha256(byte[] pdf) String
        +verificarIntegridad(byte[] pdf, String hash) boolean
    }

    class ServicioAutorizaciones {
        <<interface>>
        +registrar(Long proyectoId, Long usuarioId, DatosAutorizacion datos) Autorizacion
        +renovar(Long proyectoId, Long autorizacionId, Long usuarioId, DatosAutorizacion datos) Autorizacion
        +revocar(Long proyectoId, Long autorizacionId, Long usuarioId) Autorizacion
        +listar(Long proyectoId, Long usuarioId) List~Autorizacion~
        +obtenerDocumento(Long proyectoId, Long autorizacionId, Long usuarioId) byte[]
        +estaRamaCubierta(Long proyectoId, String rama, LocalDate hoy) boolean
        +estaPullRequestCubierto(Long proyectoId, String origen, String destino, LocalDate hoy) boolean
        +marcarVencidas(LocalDate hoy) int
    }

    class RepositorioAutorizaciones {
        <<interface>>
        +guardar(Autorizacion a) Autorizacion
        +buscar(Long proyectoId, Long autorizacionId) Optional~Autorizacion~
        +listarPorProyecto(Long proyectoId) List~Autorizacion~
        +buscarActivasVencidas(LocalDate hoy) List~Autorizacion~
    }

    class RepositorioRamas {
        <<interface>>
        +listarPorAutorizacion(Long autorizacionId) List~RamaAutorizada~
        +listarVigentes(Long proyectoId, LocalDate hoy) List~RamaAutorizada~
        +guardar(RamaAutorizada rama) void
        +desactivarTodas(Long autorizacionId) void
    }

    class ControlDeAcceso {
        +rol(Proyecto p, Long usuarioId) RolProyecto
        +exigirLectura(Proyecto p, Long usuarioId) void
        +exigirGestion(Proyecto p, Long usuarioId) void
    }

    Proyecto "1" --> "0..*" Autorizacion : tiene
    Desarrollador "1" --> "0..*" Autorizacion : otorga
    Autorizacion "1" *-- "1..*" RamaAutorizada : cubre
    Autorizacion "1" *-- "1" DocumentoFirmado : respalda
    Autorizacion --> EstadoAutorizacion
    ServicioAutorizaciones ..> RepositorioAutorizaciones
    ServicioAutorizaciones ..> RepositorioRamas
    ServicioAutorizaciones ..> PoliticaVigencia
    ServicioAutorizaciones ..> ValidadorDocumento
    ServicioAutorizaciones ..> ControlDeAcceso
    PoliticaVigencia ..> Autorizacion
    ValidadorDocumento ..> DocumentoFirmado
```

`DatosAutorizacion` es el objeto de entrada del servicio (documento + ramas). Se omite del diagrama
para no competir con el agregado; su forma concreta es una decisión del PSM.

### 2.2 Ciclo de vida del permiso

```mermaid
stateDiagram-v2
    [*] --> ACTIVA : registrar (vigencia 3 meses)
    ACTIVA --> RENOVADA : renovar (crea nueva ACTIVA)
    ACTIVA --> REVOCADA : revocar
    ACTIVA --> VENCIDA : superar fechaVencimiento
    RENOVADA --> [*]
    REVOCADA --> [*]
    VENCIDA --> [*]

    note right of ACTIVA
        Único estado que habilita análisis
        y permite renovar o revocar
    end note
```

### 2.3 Invariantes del modelo

| ID | Invariante | Deriva de |
|---|---|---|
| **INV-A1** | `fechaVencimiento = fecha + 3 meses`, calculada por el sistema. | RN-A02 |
| **INV-A2** | Una autorización tiene al menos una `RamaAutorizada`. | RN-A01 |
| **INV-A3** | Dos autorizaciones del mismo proyecto no comparten una rama vigente. | RN-A03 |
| **INV-A4** | Solo `ACTIVA` y no vencida habilita; `RENOVADA`, `REVOCADA` y `VENCIDA` no. | RN-A06, RN-A10 |
| **INV-A5** | `hashSha256 = SHA-256(documento)` y ambos son obligatorios. | RN-A07 |
| **INV-A6** | Renovar exige el mismo conjunto normalizado de ramas. | RN-A05 |
| **INV-A7** | Gestionar exige rol propietario; consultar admite propietario y revisor. | RN-A09 |

### 2.4 Contrato de operaciones

| Operación | Precondición | Postcondición | Error de negocio |
|---|---|---|---|
| `registrar` | Actor es propietario; PDF válido; al menos una rama libre | Autorización `ACTIVA` con vencimiento a 3 meses | Rama cubierta, documento inválido |
| `renovar` | Autorización `ACTIVA` y vigente; mismas ramas | Nueva `ACTIVA`, anterior `RENOVADA` | Estado incorrecto, ramas distintas |
| `revocar` | Autorización `ACTIVA`; actor propietario | `REVOCADA` y ramas liberadas | Estado incorrecto |
| `listar` / `obtener` | Actor con acceso al proyecto | Vista con estado, vigencia, ramas, hash | Prohibido si no es propietario ni revisor |
| `obtenerDocumento` | Acceso al proyecto; huella coincide | PDF entregado | Integridad comprometida |
| `estaRamaCubierta` | — | Verdadero solo si hay rama vigente | — |
| `estaPullRequestCubierto` | — | Verdadero si origen y destino están cubiertos | — |
| `marcarVencidas` | — | Toda `ACTIVA` con fecha pasada pasa a `VENCIDA` | — |

---

## 3. PSM — Modelo específico de plataforma

Stack fijado por `docs/decisiones/0001-stack.md`: Java 21, Spring Boot 3.5, Spring Data JPA, Flyway,
PostgreSQL 16, Spring Security con JWT HS256, y React 19 + Vite + TypeScript.

### 3.1 Vista de componentes y despliegue

```mermaid
flowchart TB
    subgraph Navegador["Navegador"]
        SPA["SPA React 19 + Vite + TypeScript<br/>React Router 7 · SesionContext"]
    end

    subgraph API["Contenedor sastra-api · Spring Boot 3.5 · Java 21"]
        SEC["SecurityFilterChain<br/>JWT HS256 · stateless · CORS"]
        CTRL["AutorizacionController<br/>ProyectoController"]
        SVC["AutorizacionService<br/>ProyectoService · AccesoProyectos"]
        REP["Repositorios Spring Data JPA"]
        PDF["Pdf · MessageDigest SHA-256"]
        JOB["VencimientoJob<br/>@Scheduled(cron 0 0 1 * * *)"]
        EVT["ApplicationEventPublisher"]
        CLK["Clock (UTC)"]
    end

    DB[("PostgreSQL 16<br/>autorizacion · autorizacion_rama<br/>proyecto · proyecto_revisor")]
    MIG["Flyway V1, V2, V3"] --> DB

    SPA -->|"HTTPS /api · Bearer JWT"| SEC
    SEC --> CTRL
    CTRL --> SVC
    SVC --> REP --> DB
    SVC --> PDF
    SVC --> CLK
    SVC --> EVT
    JOB --> SVC
```

Decisiones de plataforma visibles en este nivel:

- `ddl-auto: validate`: el esquema lo define Flyway, no Hibernate.
- Multipart limitado a 10 MB por archivo y 12 MB por petición (`spring.servlet.multipart`).
- `Clock` como bean UTC: la fecha y el vencimiento no dependen del cliente ni de la zona del servidor.
- Bloqueo pesimista del proyecto (`findByIdForUpdate`) para serializar registros y renovaciones.
- El hash lo calcula el servidor; el cliente no lo envía (ADR 0008).

### 3.2 Persistencia

```mermaid
erDiagram
    DESARROLLADOR ||--o{ PROYECTO : propietario
    DESARROLLADOR ||--o{ PROYECTO_REVISOR : revisa
    PROYECTO ||--o{ PROYECTO_REVISOR : asigna
    PROYECTO ||--o{ AUTORIZACION : tiene
    DESARROLLADOR ||--o{ AUTORIZACION : otorga
    AUTORIZACION ||--o{ AUTORIZACION_RAMA : cubre
    PROYECTO ||--o{ AUTORIZACION_RAMA : agrupa

    DESARROLLADOR {
        bigint id PK
        varchar nombre
        varchar correo UK
        varchar password_hash
        varchar rol
        boolean activo
        timestamptz creado_en
    }
    PROYECTO {
        bigint id PK
        varchar nombre
        varchar url_repositorio UK
        varchar tecnologia
        bigint propietario_id FK
        timestamptz creado_en
    }
    PROYECTO_REVISOR {
        bigint proyecto_id PK, FK
        bigint desarrollador_id PK, FK
    }
    AUTORIZACION {
        bigint id PK
        bigint proyecto_id FK
        bigint desarrollador_id FK
        date fecha
        date fecha_vencimiento
        varchar estado
        bytea documento_pdf
        varchar hash_sha256
        timestamptz creado_en
        timestamptz actualizado_en
    }
    AUTORIZACION_RAMA {
        bigint id PK
        bigint autorizacion_id FK
        bigint proyecto_id FK
        varchar rama
        boolean activa
    }
```

Correspondencias relevantes PIM → PSM:

| PIM | PSM | Nota |
|---|---|---|
| `RamaAutorizada` (value object) | Tabla `autorizacion_rama` | Se materializa para poder indexar la cobertura y liberar ramas con `activa`. |
| `DocumentoFirmado` (value object) | Columnas `documento_pdf BYTEA` + `hash_sha256` | ADR 0004: el PDF vive en la base, no en disco. |
| `EstadoAutorizacion` | `VARCHAR(20)` + `@Enumerated(STRING)` | Legible en SQL y estable ante reordenamientos. |
| `PoliticaVigencia` | `LocalDate.plusMonths(3)` dentro del servicio | No se justificó una clase propia en el PSM. |
| INV-A3 (una rama vigente por proyecto) | Índice único parcial `uk_autorizacion_rama_activa (proyecto_id, rama) WHERE activa` | La base refuerza la regla además del servicio. |
| INV-A1 (vigencia) | `autorizacion.fecha` + `fecha_vencimiento` `DATE` | Sin `DEFAULT`: el valor lo fija el servicio. |

Índices: `idx_autorizacion_proyecto`, `idx_autorizacion_estado`,
`idx_autorizacion_rama_autorizacion`. `refresh_token` pertenece a autenticación y no se incluye aquí.

### 3.3 API REST expuesta

| Método y ruta | Cuerpo | Respuesta | Quién |
|---|---|---|---|
| `GET /api/proyectos/{proyectoId}/autorizaciones` | — | Lista con estado, vigencia, ramas, hash y `puedeGestionar` | Propietario y revisor |
| `GET /api/proyectos/{proyectoId}/autorizaciones/{id}` | — | Ficha de la autorización | Propietario y revisor |
| `POST /api/proyectos/{proyectoId}/autorizaciones` | `multipart/form-data`: `pdf`, `ramas` | `201` con la autorización `ACTIVA` | Solo propietario |
| `POST /api/proyectos/{proyectoId}/autorizaciones/{id}/renovar` | `multipart/form-data`: `pdf`, `ramas` | Nueva `ACTIVA`; la anterior `RENOVADA` | Solo propietario |
| `POST /api/proyectos/{proyectoId}/autorizaciones/{id}/revocar` | — | Autorización `REVOCADA` | Solo propietario |
| `GET /api/proyectos/{proyectoId}/autorizaciones/{id}/documento` | — | `application/pdf` adjunto | Propietario y revisor |
| `GET/POST/PUT /api/proyectos…` y `…/revisores` | JSON | Gestión del proyecto y sus revisores | Solo propietario |

Seguridad: `/api/auth/**` y `/actuator/health` son públicos; el resto exige JWT válido
(`SecurityFilterChain`). La autorización fina por proyecto la aplica `AccesoProyectos`, porque no
depende de un rol global sino de la relación con el proyecto.

### 3.4 Secuencia: registrar autorización

```mermaid
sequenceDiagram
    autonumber
    actor P as Propietario
    participant SPA as SPA React
    participant SEC as SecurityFilterChain
    participant C as AutorizacionController
    participant S as AutorizacionService
    participant A as AccesoProyectos
    participant PR as ProyectoRepository
    participant RR as AutorizacionRamaRepository
    participant AR as AutorizacionRepository
    participant PDF as Pdf
    participant EV as ApplicationEventPublisher
    participant DB as PostgreSQL

    P->>SPA: PDF + ramas
    SPA->>SEC: POST /api/proyectos/{id}/autorizaciones (multipart)
    SEC->>C: JWT válido, cadena autenticada
    C->>S: registrar(proyectoId, usuarioId, datos)
    S->>PR: findByIdForUpdate(proyectoId)
    PR->>DB: SELECT … FOR UPDATE
    S->>A: exigirGestion(proyecto, usuarioId)
    A-->>S: PROPIETARIO
    S->>S: normalizarRamas(ramas)
    S->>S: hoy = LocalDate.now(clock)
    S->>PDF: esPdf(contenido) y sha256Hex(contenido)
    S->>RR: findVigentes(proyectoId, ACTIVA, hoy)
    alt alguna rama ya cubierta
        S-->>C: 409 Conflicto (rama)
        C-->>SPA: ProblemDetail con la rama
    else ramas libres
        S->>AR: save(Autorizacion ACTIVA, hoy + 3 meses)
        S->>RR: save(AutorizacionRama por rama)
        S->>EV: publish(AutorizacionRegistrada)
        S-->>C: AutorizacionResponse
        C-->>SPA: 201 Created
        SPA-->>P: listado actualizado
    end
```

### 3.5 Secuencia: verificar cobertura antes de analizar

`AutorizacionService` ya expone `estaRamaCubierta` y `estaPullRequestCubierto`; el controlador de
ejecuciones llegará con la change `ejecuciones` (ver `openspec/specs/ejecuciones/spec.md`).

```mermaid
sequenceDiagram
    autonumber
    participant Hook as Pipeline / CLI
    participant SEC as SecurityFilterChain
    participant EJ as Controlador de ejecuciones (previsto)
    participant S as AutorizacionService
    participant RR as AutorizacionRamaRepository
    participant DB as PostgreSQL

    Hook->>SEC: POST /api/ejecuciones (commit, rama, disparador)
    SEC->>EJ: token de servicio válido
    EJ->>S: estaRamaCubierta(proyectoId, rama, hoy)
    S->>RR: findVigentes(proyectoId, ACTIVA, hoy)
    RR->>DB: SELECT … FROM autorizacion_rama JOIN autorizacion …
    alt cubierta
        S-->>EJ: true
        EJ->>EJ: crear ejecución y lanzar escaneos
    else no cubierta o PR con rama sin cobertura
        S-->>EJ: false
        EJ->>EJ: registrar ejecución BLOQUEADA (SIN_AUTORIZACION)
        EJ-->>Hook: 202/4xx según contrato de ejecuciones
    end
```

### 3.6 Vencimiento y eventos

- `VencimientoJob` corre a la 01:00 UTC y llama a `marcarVencidas(hoy)`.
- El vencimiento también se aplica de forma perezosa al listar u obtener una autorización, para que la
  vista no muestre `ACTIVA` a una autorización ya vencida aunque el job no haya corrido.
- Al vencer, revocar o renovar se desactivan las filas de `autorizacion_rama`, lo que libera la rama para
  una autorización nueva y mantiene el historial.
- Eventos publicados: `AutorizacionRegistrada`, `AutorizacionRenovada`, `AutorizacionRevocada`,
  `AutorizacionVencida`. Su consumo corresponde a la capacidad `notificaciones`.

### 3.7 Frontend

| Ruta | Pantalla | Rol |
|---|---|---|
| `/proyectos` | `ProyectosPage` | Propietario y revisor |
| `/proyectos/:proyectoId/autorizaciones` | `AutorizacionesPage` | Propietario y revisor |
| `/proyectos/:proyectoId/autorizaciones/registrar` | `RegistrarAutorizacionPage` | Solo propietario |
| `/proyectos/:proyectoId/autorizaciones/:autorizacionId` | `AutorizacionDetallePage` | Propietario y revisor |
| `/proyectos/:proyectoId/autorizaciones/:autorizacionId/renovar` | `RenovarAutorizacionPage` | Solo propietario |

`RutaProtegida` redirige a `/login` sin sesión; `AppShell` aloja la navegación. El formulario
`FormularioAutorizacion` envía `multipart/form-data` y, en renovación, muestra las ramas en solo lectura
coherentemente con INV-A6. La UI oculta acciones según `puedeGestionar`, pero la decisión real está en
`AccesoProyectos`.

### 3.8 Trazabilidad completa

| Regla | Spec | CIM | PIM | PSM |
|---|---|---|---|---|
| RN-A01 | *Registrar autorización* | Rama autorizada | `Autorizacion *-- RamaAutorizada` | `autorizacion_rama.rama NOT NULL` |
| RN-A02 | *Registrar autorización* | Vigencia 3 meses | `PoliticaVigencia` | `hoy.plusMonths(3)` con `Clock` UTC |
| RN-A03 | *Registrar autorización* · *Rama ya cubierta* | Sin solape | INV-A3 | `verificarSolape` + índice único parcial |
| RN-A04 | *Vigencia y cobertura* | PR exige origen y destino | `estaPullRequestCubierto` | `pullRequestCubierto(...)` |
| RN-A05 | *Renovar autorización* | Renovación sustituye | INV-A6 | `renovar()` + comparación de conjuntos |
| RN-A06 | *Revocar* · *Renovar* | Solo ACTIVA | `EstadoAutorizacion` | `getEstado() != ACTIVA` → 409 |
| RN-A07 | *Integridad del documento* | Huella verificable | `ValidadorDocumento` | `Pdf.esPdf` + `sha256Hex`; reverificación al descargar |
| RN-A08 | *Validación antes de ejecutar* | Bloqueo | — | `estaRamaCubierta` (consumo en `ejecuciones`) |
| RN-A09 | *Acceso* | Propietario gestiona | `ControlDeAcceso` | `AccesoProyectos` + `puedeGestionar` |
| RN-A10 | *Revocación* | Historia se conserva | INV-A4 | No hay `DELETE`; se cambia estado |
| RN-A11 | *Registrar autorización* | Primer permiso fija dueño | `Proyecto.propietario` | `proyecto.propietario_id NOT NULL` (V3); el dueño se exige al crear el proyecto (ADR 0007/0008) |

Pruebas que cubren el PSM: `AutorizacionesIntegrationTest`, `AutorizacionesConcurrentesTest`,
`ProyectosIntegrationTest` y `ProyectosConcurrentesTest` en `apps/api/src/test/...`.

---

## 4. Observaciones de diseño

1. **Denormalización de `autorizacion_rama.proyecto_id`.** No es un descuido: permite el índice único
   parcial por proyecto sin unir con `autorizacion`. Debe documentarse en el ADR de persistencia si se
   revisa el esquema.
2. **Cobertura sin consumidor todavía.** `estaRamaCubierta` y `estaPullRequestCubierto` existen y están
   probados en el servicio, pero ningún controlador los expone hasta que exista `ejecuciones`. El PSM lo
   marca como «previsto» a propósito.
3. **`PoliticaVigencia` no existe como clase.** El PIM la propone; el PSM la resolvió con
   `LocalDate.plusMonths(3)` en el servicio. Es una simplificación aceptable, pero si la regla cambia
   (por ejemplo, vigencia configurable) conviene extraerla.

---

## 5. Análisis de coherencia por requisito

**Fuentes comparadas:** spec vigente (`openspec/specs/autorizaciones/spec.md`), delta pendiente
(`openspec/changes/autorizaciones-ajustes/specs/autorizaciones/spec.md`), ADR 0002/0004/0007/0008,
`openspec/project.md`, este documento (CIM → PIM → PSM) y el código de `apps/api` y `apps/web`.

**Severidad:** **Alta** = la spec contradice el comportamiento o la evidencia; **Media** = ambigüedad que
puede producir un comportamiento distinto o una expectativa incumplida; **Baja** = precisión, prueba o
documentación.

**Causa raíz común:** la spec vigente quedó un paso atrás del código. El delta `autorizaciones-ajustes`
corrige la mayoría de las discrepancias, pero **sigue sin archivarse**, de modo que la fuente normativa
publicada no es la que el sistema implementa. Archivar el delta es la corrección de mayor impacto.

### 5.1 Requisitos de la spec de autorizaciones

| # | Requisito | Discrepancia | Corrección propuesta | Sev. | Estado |
|---|---|---|---|---|---|
| C-01 | *Registrar autorización* | La spec pide el «hash SHA-256» como dato del registro y habla de «el hash coincide»; el ADR 0008 y el código lo calculan en el servidor y el cliente no lo envía. | Reformular a «hash calculado por el servidor» y retirar el escenario de comparación. | Alta | Resuelto en el delta pendiente |
| C-02 | *Registrar autorización* | «Si es la primera autorización, el desarrollador queda registrado como propietario» choca con el ADR 0007/0008 y con `proyecto.propietario_id NOT NULL`. | Eliminar la asignación implícita: el propietario se define al crear el proyecto. | Alta | Resuelto en el delta pendiente |
| C-03 | *Registrar autorización* | La «fecha de autorización» no dice quién la fija; el código usa la fecha UTC del servidor (`Clock`). | Declarar la fecha UTC del servidor y añadir el escenario de fecha enviada por el cliente. | Media | Resuelto en el delta pendiente |
| C-04 | *Registrar autorización* · documento y límites | (a) «documento alterado» no es detectable al registrar: el hash se calcula sobre lo recibido; (b) la spec no fija los límites del código (100 ramas, 255 caracteres, 10 MB, cabecera `%PDF-`). | (a) hablar de «PDF con firma válida» y reservar «alterado» para la descarga; (b) incorporar los límites de ramas y referenciar el ADR 0004 para tamaño y tipo. | Baja | Parcial: el delta corrige (a) y las ramas; el tamaño sigue solo en el ADR |
| C-05 | *Registrar autorización* · registro concurrente | El perdedor de la carrera recibe un 409 genérico («conflicto con datos existentes»), sin la rama; la spec exige rechazar «indicando la rama en conflicto». | Capturar la violación de `uk_autorizacion_rama_activa` para nombrar la rama, o reintentar la comprobación de solape antes de responder. | Media | Abierto |
| C-06 | *Renovar autorización* | La spec no exige las mismas ramas ni prohíbe renovar una `VENCIDA`; el código devuelve 400 si cambian y 409 si no está `ACTIVA`. | Añadir ambos escenarios (el delta ya los incluye). | Media | Resuelto en el delta pendiente |
| C-07 | *Revocar autorización* | Una autorización con `estado = ACTIVA` cuya fecha ya pasó pero que aún no fue marcada puede revocarse y quedar `REVOCADA` en lugar de `VENCIDA`. | Evaluar `estaVencida(hoy)` antes de revocar y responder 409 o transicionar a `VENCIDA`. | Baja | Abierto |
| C-08 | *Vigencia y cobertura* | La cobertura está implementada como servicio, pero sin controlador consumidor (`ejecuciones` no existe); además no hay prueba de la coincidencia exacta (`refs/heads/`, mayúsculas) que exige el delta. | Mantener el requisito y completarlo en `ejecuciones`; agregar prueba de comparación exacta. | Media | Pendiente por otra capacidad + prueba |
| C-09 | *Validación antes de ejecutar* | La spec afirma que «se notifica al propietario»; el delta lo delega a un evento y `notificaciones` aún no existe. | No afirmar la notificación en autorizaciones: publicar el evento y entregarlo en `notificaciones`. | Media | Resuelto en el delta pendiente (implementación pendiente) |
| C-10 | *Integridad del documento* | La spec exige «registra el intento fallido» cuando el hash no coincide; el ADR 0008 decide no persistir auditoría y el código no registra ni un log. | Quitar la exigencia (como hace el delta) o añadir un log explícito si se quiere traza mínima. | Media | Resuelto en el delta pendiente |
| C-11 | *Acceso* | Sin hallazgos: propietario gestiona, revisor lee y descarga, ajeno recibe prohibido. Cubierto por `revisorTieneAccesoDeSoloLecturaYAjenoNoAccede`. | — | — | Coherente |
| C-12 | *Interfaz de proyectos y autorizaciones* | La spec incluye el «listado de proyectos accesibles» dentro de autorizaciones; el delta lo traslada a `proyectos`, que ya lo implementa. | Mantener la separación por capacidad. | Baja | Resuelto en el delta pendiente |
| C-13 | *Interfaz de registro y mantenimiento* | La spec exige que el formulario valide el hash; el código ya no lo pide y muestra el calculado. | Quitar el hash del formulario (el delta ya lo hace). | Alta | Resuelto en el delta pendiente |

### 5.2 Hallazgos transversales

| # | Documento | Discrepancia | Corrección propuesta | Sev. | Estado |
|---|---|---|---|---|---|
| T-01 | `openspec/project.md` §4 y §7 | Habla de «autorización firmada digitalmente» y del stack «PDFBox + Bouncy Castle», pero el código solo verifica la cabecera `%PDF-` (ADR 0004); no valida una firma criptográfica. | Decidir si la firma digital está en alcance. Si no lo está, reescribir como «PDF firmado» y quitar o justificar PDFBox/Bouncy Castle. | Alta | Abierto |
| T-02 | ADR 0004 | Mantiene la viñeta «si el cliente declara un hash, el servidor lo compara», que el ADR 0008 deroga. | Eliminar la viñeta o marcarla como reemplazada por el ADR 0008. | Baja | Abierto |
| T-03 | ADR 0002, ADR 0008, spec principal | El ADR 0002 «acepta con ajustes» y el ADR 0008 sigue «Propuesta» mientras el delta no se archiva; la spec publicada no refleja el código. | Archivar `autorizaciones-ajustes` y `proyectos`, actualizar la spec principal y aceptar formalmente el ADR 0008. | Media | Abierto |
| T-04 | `openspec/project.md` §3 y §6 | Promete notificaciones internas y aviso 7 días antes del vencimiento; `notificaciones` no existe; hoy solo se publican eventos de autorización. | Mantener el evento y entregar la notificación en la capacidad `notificaciones`. | Baja | Planificado |

### 5.3 Resumen y orden de corrección

- **13 hallazgos** sobre 9 requisitos: 8 resueltos si se archiva el delta, 1 parcial, 2 abiertos, 1
  pendiente por otra capacidad y 1 requisito coherente.
- **4 hallazgos transversales**: 3 abiertos y 1 planificado.
- Las tres discrepancias de severidad alta (C-01, C-02, C-13 y T-01) son las únicas que pueden cambiar el
  significado del permiso o de la evidencia; el resto son precisión, mensajes o pruebas.

Orden recomendado:

1. **Archivar `autorizaciones-ajustes` y `proyectos`** y actualizar la spec principal (T-03). Resuelve
   C-01, C-02, C-03, C-06, C-09, C-10, C-12 y C-13.
2. **Decidir el alcance de la firma digital** (T-01): es la única discrepancia que afecta qué se considera
   prueba de consentimiento.
3. **Nombrar la rama en el conflicto concurrente** (C-05) y **no revocar una autorización ya vencida**
   (C-07).
4. **Completar la cobertura en `ejecuciones`** con prueba de coincidencia exacta (C-08) y la entrega en
   `notificaciones` (T-04).
5. **Corregir el ADR 0004** (T-02) y añadir los límites restantes a la spec (C-04).

> Esta sección es un diagnóstico: no modifica specs, ADR ni código. Cualquier cambio normativo debe pasar
> por una change de OpenSpec.
