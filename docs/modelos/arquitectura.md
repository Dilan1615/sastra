# Modelo de arquitectura y dominio — SASTRA

Este documento es la referencia visual del dominio y de la arquitectura lógica descrita en `openspec/project.md`. Las reglas normativas están en `openspec/specs/<capacidad>/spec.md`; este modelo debe mantenerse alineado con ellas.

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
    +String documentoFirmado
    +String hashSha256
    +List~String~ ramas
    +estaVigente() boolean
    +autorizaRama(String rama) boolean
    +renovar(String nuevoDocumento, String nuevoHash) Autorizacion
    +revocar() void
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
    +agregarRevisor(Desarrollador d) void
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
Desarrollador "1" --> "0..*" Autorizacion : posee
Proyecto "1" --> "0..*" Autorizacion : tiene
Proyecto "1" --> "1" Desarrollador : propietario
Proyecto "1" --> "0..*" Desarrollador : revisores
Proyecto "1" --> "0..*" Commit : tiene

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
- Pueden coexistir varias autorizaciones `ACTIVA` por proyecto siempre que no solapen ramas.
- En PR se exigen autorizadas la rama origen y la rama destino.
- Una ejecución `BLOQUEADA`, o `FALLIDA` antes del primer escaneo, tiene 0 escaneos.
- `RevisionHallazgo` conserva cada cambio de clasificación; la última revisión es la vigente.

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
