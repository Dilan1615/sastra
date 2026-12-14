# Modelo de arquitectura y dominio — SASTRA

Este documento es la referencia visual del dominio y de la arquitectura lógica descrita en `openspec/project.md`. Las reglas normativas están en `openspec/specs/<capacidad>/spec.md`; este modelo debe mantenerse alineado con ellas.

Las vistas MDA (CIM, PIM y PSM) de la capacidad de autorizaciones están en `docs/modelos/mda-autorizaciones.md`; el `classDiagram` de la sección 2 es el PIM de referencia para el resto de capacidades.

## 1. Vista de componentes

```mermaid
flowchart LR
    Dev[Desarrollador / Revisor] -->|HTTPS| Web[Aplicación web]
    Web --> API[API REST Spring Boot]
    API --> Auth[Spring Security + JWT]
    API --> DB[(PostgreSQL)]
    Hook[GitHub Actions / GitLab CI] --> API
    Hook --> CLI[CLI de análisis]
    CLI --> SAST[Semgrep + Bandit]
    CLI --> SCA[Trivy / Grype]
    SAST --> Norm[Normalizador de hallazgos]
    SCA --> Norm
    Norm --> API
    API --> Notif[Servicio de notificaciones]
    API --> CSV[Exportación CSV]
```

- La API es el punto de entrada único para autorizaciones, ejecuciones, hallazgos y notificaciones.
- El pipeline y la CLI registran ejecuciones y escaneos a través de la API.
- La app es la fuente de verdad de la clasificación; el CSV es un artefacto de salida.

## 2. Modelo de dominio (clases)

```mermaid
classDiagram
direction LR

class Desarrollador {
    +int id
    +String nombre
    +String correo
    +String contrasenaHash
    +RolDesarrollador rol
    +boolean activo
    +visualizarHallazgos() List~Hallazgo~
    +clasificarHallazgo(Hallazgo h, ClasificacionHallazgo c) void
    +solicitarCSV(Ejecucion ejecucion) File
    +ejecutarAnalisisManual(Commit commit) EjecucionManual
}

class Autorizacion {
    +int id
    +Date fecha
    +Date fechaVencimiento
    +EstadoAutorizacion estado
    +byte[] documentoPdf
    +String hashSha256
    +estaVigente() boolean
    +renovar() void
    +revocar() void
    +vencer() void
}

class AutorizacionRama {
    +int id
    +String rama
    +boolean activa
}

class Notificacion {
    +int id
    +TipoNotificacion tipo
    +String mensaje
    +DateTime fecha
    +boolean leida
}

class Proyecto {
    +int id
    +String nombre
    +String urlRepositorio
    +String tecnologia
    +Desarrollador propietario
    +agregarRevisor(Desarrollador d) void
    +esPropietario(Desarrollador d) boolean
    +esRevisor(Desarrollador d) boolean
}

class Commit {
    +int id
    +Date fecha
    +String rama
    +String hash
}

class Ejecucion {
    <<abstract>>
    +int id
    +DateTime fechaRegistro
    +EstadoEjecucion estado
    +String causaError
    +int duracionTotal
    +calcularEstado() EstadoEjecucion
    +calcularDuracionTotal() int
    +registrarError(String causa) void
    +notificarFinalizacion() void
    +exportarCSV() File
}

class EjecucionManual {
    +Desarrollador ejecutor
}

class EjecucionAutomatica {
    +TipoDisparador disparador
    +String ramaOrigen
    +String ramaDestino
    +String idPullRequest
}

class Herramienta {
    +int id
    +String nombre
    +String version
    +TipoHerramienta tipo
}

class Escaneo {
    +DateTime horaInicio
    +DateTime horaFin
    +int duracion
    +String archivoConfiguracion
    +EstadoEscaneo estado
    +String causaError
}

class Hallazgo {
    +int id
    +TipoHerramienta tipo
    +ClasificacionHallazgo clasificacion
    +DateTime fechaRevision
    +String severidad
    +String archivo
    +String componentes
    +String versionComponentes
    +String identificadorCwe
    +String cve
}

class RevisionHallazgo {
    +int id
    +ClasificacionHallazgo clasificacion
    +DateTime fechaRevision
}

class EstadoEjecucion {
    <<enumeration>>
    COMPLETADA
    COMPLETADA_PARCIAL
    FALLIDA
    BLOQUEADA
}

class EstadoAutorizacion {
    <<enumeration>>
    ACTIVA
    REVOCADA
    VENCIDA
    RENOVADA
}

class RolDesarrollador {
    <<enumeration>>
    DESARROLLADOR
}

class EstadoEscaneo {
    <<enumeration>>
    COMPLETADO
    FALLIDO
}

class TipoHerramienta {
    <<enumeration>>
    SAST
    SCA
}

class TipoDisparador {
    <<enumeration>>
    PUSH
    PR_ABIERTO
    PR_ACTUALIZADO
}

class ClasificacionHallazgo {
    <<enumeration>>
    VULNERABILIDAD_CONFIRMADA
    FALSO_POSITIVO
}

class TipoNotificacion {
    <<enumeration>>
    EJECUCION_COMPLETADA
    EJECUCION_PARCIAL
    EJECUCION_FALLIDA
    EJECUCION_BLOQUEADA
    AUTORIZACION_POR_VENCER
    AUTORIZACION_VENCIDA
    AUTORIZACION_REVOCADA
}

%% Proyecto y autorizaciones
Desarrollador "1" --> "0..*" Autorizacion : registra
Proyecto "1" --> "0..*" Autorizacion : tiene
Proyecto "0..1" --> "1" Desarrollador : propietario
Proyecto "1" --> "0..*" Desarrollador : revisores
Proyecto "1" --> "0..*" Commit : tiene
Autorizacion "1" *-- "1..*" AutorizacionRama : cubre
Desarrollador ..> RolDesarrollador

%% Ejecuciones
Commit "1" <-- "0..*" Ejecucion : analiza
Ejecucion <|-- EjecucionManual
Ejecucion <|-- EjecucionAutomatica
Desarrollador "1" --> "0..*" EjecucionManual : ejecuta

%% Escaneos y hallazgos
Ejecucion "1" *-- "0..*" Escaneo : contiene
Escaneo "0..*" --> "1" Herramienta : utiliza
Escaneo "1" *-- "0..*" Hallazgo : genera
Hallazgo "1" *-- "1..*" RevisionHallazgo : historial
RevisionHallazgo "1" --> "1" Desarrollador : revisado por

%% Notificaciones
Desarrollador "1" --> "0..*" Notificacion : recibe
Notificacion "0..*" --> "0..1" Ejecucion : sobre

%% Dependencias de enumeraciones
Autorizacion ..> EstadoAutorizacion
Ejecucion ..> EstadoEjecucion
Escaneo ..> EstadoEscaneo
Herramienta ..> TipoHerramienta
Hallazgo ..> ClasificacionHallazgo
EjecucionAutomatica ..> TipoDisparador
Notificacion ..> TipoNotificacion
```

### Notas del modelo

- El propietario del proyecto es el desarrollador que registra la primera autorización. El rol de revisor es una asignación sobre `Desarrollador`, no un usuario de otro tipo.
- Cada `Proyecto` tiene como máximo un propietario y puede tener varios revisores (`proyecto_revisor`). El acceso de propietario y revisor se deriva por proyecto; el rol global de la cuenta es `DESARROLLADOR`.
- `Desarrollador` guarda `contrasenaHash` (BCrypt) y `activo`; la autenticación usa JWT de acceso (15 min) y token de renovación rotativo (7 días) almacenado hasheado.
- El PDF firmado se guarda en `Autorizacion.documentoPdf` (`bytea`) junto a `hashSha256`; la descarga recalcula el hash y rechaza la entrega si difiere.
- Pueden coexistir varias autorizaciones `ACTIVA` por proyecto siempre que no solapen ramas.
- En PR se exigen autorizadas la rama origen y la rama destino.
- Una ejecución `BLOQUEADA`, o `FALLIDA` antes del primer escaneo, tiene 0 escaneos.
- `RevisionHallazgo` conserva cada cambio de clasificación; la última revisión es la vigente.

### Transiciones de `Autorizacion`

```mermaid
stateDiagram-v2
    [*] --> ACTIVA : registrar
    ACTIVA --> RENOVADA : renovar (nueva autorización)
    ACTIVA --> REVOCADA : revocar
    ACTIVA --> VENCIDA : fechaVencimiento < hoy
    RENOVADA --> [*]
    REVOCADA --> [*]
    VENCIDA --> [*]
```

Solo `ACTIVA` habilita análisis. Al salir de `ACTIVA` sus `AutorizacionRama` se marcan `activa = false`, lo que libera las ramas para una nueva autorización. Los estados finales no vuelven a `ACTIVA`; una nueva autorización es una fila nueva.

## 3. Flujo de una ejecución

```mermaid
flowchart TD
    A[Push o PR] --> B{¿Ramas autorizadas?}
    B -->|No| C[Ejecución BLOQUEADA<br/>sin escaneos]
    B -->|Sí| D[Crear Ejecución]
    D --> E[Escaneo SAST]
    D --> F[Escaneo SCA]
    E --> G{¿Resultados?}
    F --> G
    G -->|Éxitos| H[COMPLETADA]
    G -->|Parcial| I[COMPLETADA_PARCIAL]
    G -->|Sin éxitos| J[FALLIDA]
    H --> K[Normalizar hallazgos]
    I --> K
    K --> L[Notificar a propietario y revisores]
    C --> L
    J --> L
```

```mermaid
sequenceDiagram
    participant Hook as Pipeline
    participant API as API SASTRA
    participant Tools as SAST/SCA
    participant App as App web
    participant User as Propietario/Revisor

    Hook->>API: Registrar ejecución (commit, rama, disparador)
    API->>API: Validar autorización vigente por rama
    alt Sin autorización
        API-->>Hook: BLOQUEADA (sin escaneos)
    else Autorizado
        API->>Tools: Ejecutar escaneos
        Tools-->>API: Resultados y tiempos
        API->>API: Calcular estado y duración total
        API->>App: Notificar resultado
        User->>App: Clasificar hallazgo
        App->>API: Guardar RevisionHallazgo
        User->>App: Solicitar CSV
        App-->>User: CSV con propietario, revisor y clasificación
    end
```

## 4. Cambios planificados (changes activas)

Los diagramas anteriores describen el estado previo a las changes activas. El backend de ambas ya está implementado; las specs principales se sincronizan y los diagramas se actualizan al archivarlas.

- **`proyectos` (ADR 0007):** el propietario es obligatorio desde la creación, `urlRepositorio` es única, se elimina `RolProyecto.DISPONIBLE` y la reclamación implícita, y la asignación de revisores se gestiona en `proyectos` (lista, alta por correo exacto y baja) en lugar de `hallazgos`.
- **`autorizaciones-ajustes` (ADR 0008):** la fecha y el vencimiento se fijan en el servidor, la renovación exige exactamente las mismas ramas, el hash SHA-256 lo calcula el servidor y el propietario debe existir antes de registrar (depende de `proyectos`).
- **Orden:** `proyectos` y luego `autorizaciones-ajustes`; ambas pueden desplegarse en la misma release.
