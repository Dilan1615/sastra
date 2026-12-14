# SASTRA

## 1. Proyecto

**Nombre:** Sistema de análisis de seguridad automatizado con SAST y SCA en pipelines CI/CD

## 2. Problema

- Revisar manualmente el código fuente en busca de vulnerabilidades es lento, cansado y propenso a errores.
- Con librerías de código abierto, investigar una por una cada dependencia y su versión es tedioso; las vulnerabilidades en componentes de terceros pasan desapercibidas.
- En el análisis manual no queda constancia de qué commit se revisó, con qué herramienta y versión, cuánto tardó ni qué falló.
- Los resultados quedan dispersos, y es difícil repetirlos o consultarlos después.
- El desarrollador no tiene un medio centralizado para consultar el estado de los análisis, clasificar hallazgos ni recibir notificaciones sobre sus proyectos.

## 3. Solución propuesta

Un sistema formado por (a) un pipeline CI/CD que ejecuta análisis **SAST** (código fuente) y **SCA** (dependencias) automáticamente con cada cambio autorizado, y (b) una **aplicación web** donde el desarrollador propietario y el revisor gestionan autorizaciones, consultan resultados, clasifican hallazgos y reciben notificaciones internas.

- Registra cada ejecución y sus hallazgos de forma trazable.
- Permite exportar los hallazgos (CSV con propietario, revisor, clasificación y fecha de revisión).
- Permite registrar análisis ejecutados manualmente, con la misma estructura que los automatizados.
- Hace posible comparar análisis automatizados vs. manuales (nº de vulnerabilidades confirmadas y tiempo de análisis).
- **Requiere cuenta de usuario**: la autenticación habilita el acceso restringido y las notificaciones dentro de la propia aplicación.

## 4. Alcance

### Dentro del alcance

- Aplicaciones web analizadas con SAST y SCA dentro de un pipeline CI/CD.
- **Aplicación web** de gestión: autorizaciones, consulta de ejecuciones y hallazgos, clasificación, exportación y notificaciones internas (por usuario autenticado).
- Registro previo de la **autorización firmada digitalmente** (documento PDF) del desarrollador propietario, con **periodo de validez de 3 meses**, **renovable y revocable**, y **una o más ramas** del repositorio explícitamente seleccionadas. Se guarda el hash (SHA-256) del documento para verificar integridad.
- Disparo automático con push a la rama principal autorizada, o al abrir/actualizar un pull request cuando **la rama origen y la rama destino** están autorizadas (ambas se registran para trazabilidad).
- Registro de análisis manuales realizados con las mismas herramientas (indicando el ejecutor).
- De cada ejecución: commit analizado, estado, duración total y causa de error (resumen). De cada escaneo: herramienta con versión y configuración, hora de inicio/fin, duración y causa de error. **Los intentos bloqueados (sin autorización) también se registran.**
- Hallazgos con: herramienta, tipo de análisis, archivo o componente, severidad y CWE/CVE (cuando aplique).
- Clasificación de hallazgos por el propietario o por un revisor asignado (`VULNERABILIDAD_CONFIRMADA` / `FALSO_POSITIVO`) con fecha de revisión y revisor; el revisor puede ser distinto del propietario.
- Exportación en CSV con propietario, revisor, clasificación y fecha de revisión.
- Acceso al código y resultados restringido al propietario y a los revisores autenticados y autorizados.

### Fuera del alcance

- Pruebas dinámicas (DAST) y pruebas de penetración.
- Corrección automática de vulnerabilidades.
- Análisis de infraestructura. Los proyectos sin autorización vigente no se analizan; el intento se registra como `BLOQUEADA` (ver alcance).

### Supuestos y decisiones tomadas

| Decisión | Detalle |
|---|---|
| Firma digital | Documento PDF firmado digitalmente; se almacena el PDF y su hash SHA-256 |
| Validez | Periodo de 3 meses desde la fecha de autorización. Renovable mediante una nueva autorización (nuevo PDF/hash); revocable. Vencida o revocada, no habilita análisis. |
| Ramas | La autorización indica explícitamente qué ramas puede analizar (una o varias). Pueden coexistir varias autorizaciones activas en un proyecto, pero una rama no puede estar cubierta por más de una autorización activa a la vez. |
| Revisor | Puede ser una persona distinta del propietario; debe estar autenticada y autorizada para revisar el proyecto. |
| Notificaciones | Dentro de la aplicación, por usuario autenticado (requiere sistema de cuentas). |
| Estado parcial | Si SAST o SCA falla pero el otro completa, la ejecución queda **COMPLETADA_PARCIAL**. |
| Ejecución sin escaneos | **BLOQUEADA** (sin autorización) y **FALLIDA** antes del primer escaneo se registran con 0 escaneos. Si el evento no llega a crear la ejecución, el intento queda en los logs del pipeline. |
| Comparación | Mismo commit; se comparan nº de hallazgos `VULNERABILIDAD_CONFIRMADA` y duración total entre ejecución automática y manual. |
| Disparadores | `PUSH` a la rama principal autorizada; `PR_ABIERTO` y `PR_ACTUALIZADO` cuando están autorizadas la rama origen y la rama destino. La rama principal es configurable (por defecto `main`). |
| Clasificación | Se permite reclasificar; cada cambio queda en `RevisionHallazgo` con revisor y fecha. El rol de revisor se asigna a un `Desarrollador`. |

## 5. Actores y sistemas externos

| Tipo | Nombre | Rol |
|---|---|---|
| Actor | Desarrollador (propietario, con cuenta en la app) | Registra autorización, ejecuta análisis manuales, clasifica hallazgos, exporta, consulta estado y recibe notificaciones |
| Actor | Revisor (con cuenta en la app) | Clasifica hallazgos de los proyectos donde fue asignado, consulta resultados y recibe notificaciones |
| Sistema | Aplicación web de gestión | Autenticación, autorizaciones, resultados, notificaciones y exportación |
| Externo | Repositorio Git | Emite eventos push / PR |
| Externo | Herramientas SAST y SCA | Analizan código/dependencias y devuelven resultados (JSON) |
| Plataforma | CI/CD (pipeline) | Ejecuta el flujo automatizado |

**Contexto (C4):** Desarrollador ↔ Aplicación web de gestión ↔ {Repositorio Git (externo), Herramienta SAST/SCA (externa), Pipeline CI/CD}.

## 6. Arquitectura tentativa

**Componentes:**

1. **Disparador de eventos**: recibe push/PR del Repositorio Git.
2. **Verificador de autorización**: consulta el Registro de autorizaciones antes de ejecutar (RN01: rama incluida y periodo vigente). Si no autoriza, **registra el intento bloqueado** y notifica por la app.
3. **Ejecutor SAST** y **Ejecutor SCA**: corren en paralelo; entregan JSON.
4. **Normalizador de hallazgos**: unifica los formatos de ambas herramientas.
5. **Registrador de ejecución**: registra commit, versiones, configuración, tiempos, estado (incluidos COMPLETADA_PARCIAL, FALLIDA, BLOQUEADA) y errores con causa.
6. **Servicio de notificaciones**: genera alertas internas (ejecución completada, fallida, parcial, bloqueada; autorización por vencer, vencida o revocada).
7. **API de la aplicación web**: autenticación, CRUD de autorizaciones/ejecuciones/hallazgos, clasificación de hallazgos, exportación CSV.
8. **Frontend web**: interfaz para todo lo anterior.
9. **Registro de ejecución manual**: envía reportes al Normalizador (CLI local).

**Capa de datos:** Registro de resultados (ejecuciones, escaneos, hallazgos, revisiones), Registro de autorizaciones, Usuarios y notificaciones.

**Despliegue:**

- Equipo de desarrollo (cliente git, herramientas SAST/SCA locales) → `git push` → Repositorio privado (código fuente, workflow del pipeline).
- Repositorio → evento push/PR → Ambiente **Linux** (contenedores, herramientas SAST/SCA en versión fija) → resultados (HTTPS + token) → API → Base de datos.
- Desarrollador ↔ Aplicación web (HTTPS) ↔ API ↔ base de datos.

## 7. Stack tecnológico

| Capa | Tecnología |
|---|---|
| Pipeline CI/CD | GitHub Actions / GitLab CI |
| SAST | Semgrep + Bandit |
| SCA | Trivy / Grype |
| Backend | Spring Boot 3 + Java 21 |
| Base de datos | PostgreSQL + Spring Data JPA + Flyway |
| Autenticación | Spring Security + JWT (u OAuth2 con GitHub) |
| Notificaciones | BD + polling / Spring WebSocket |
| Verificación de autorización | Servicio Spring + `@Scheduled` |
| Normalizador | Servicio Java con Jackson |
| Exportación CSV | Apache Commons CSV |
| Firma PDF / hash | Apache PDFBox + Bouncy Castle (`bcmail`/`bcprov`) |
| Cliente pipeline → API | Spring WebClient u OpenFeign |
| Frontend | React/Vue (o Thymeleaf) |
| Despliegue | Docker + docker-compose |

Opciones aún abiertas (marcadas con "/" u "o" arriba): plataforma CI/CD, Trivy vs. Grype, JWT vs. OAuth2, polling vs. WebSocket, frontend. Se resuelven con ADRs en `docs/decisiones/`.

## 8. Dominio (resumen; detalle en `docs/modelos/`)

| Entidad | Atributos principales |
|---|---|
| Desarrollador | id, nombre, correo |
| Autorización | id, fecha, fechaVencimiento, estado (`ACTIVA`/`REVOCADA`/`VENCIDA`/`RENOVADA`), documentoFirmado (PDF), hashSha256, ramas |
| Proyecto | id, nombre, urlRepositorio, tecnología, propietario |
| Commit | id, fecha, rama, hash |
| Ejecución | id, estado, causaError, duraciónTotal, disparador y ramas origen/destino (automática); manual o automática |
| Escaneo | horaInicio, horaFin, duración, archivoConfiguración, estado, causaError |
| Herramienta | id, nombre, versión, tipo (`SAST` / `SCA`) |
| Hallazgo | id, tipo, clasificación, severidad, archivo, componentes, versiónComponentes, CWE, CVE, revisor, fechaRevisión; propietario derivado del proyecto |
| RevisionHallazgo | id, hallazgo, revisor, clasificación, fechaRevisión; historial inmutable de cambios de clasificación |

**Estados de ejecución:** `COMPLETADA`, `COMPLETADA_PARCIAL`, `FALLIDA`, `BLOQUEADA`.

**Estados de autorización:** `ACTIVA`, `REVOCADA`, `VENCIDA`, `RENOVADA`.

**Reglas de relación**

- Un desarrollador puede tener 0..* autorizaciones; cada autorización pertenece a un solo desarrollador y a un solo proyecto.
- El propietario del proyecto es el desarrollador que registra la primera autorización; el proyecto puede tener 0..* revisores. Cada commit pertenece a un solo proyecto.
- Muchas ejecuciones analizan un solo commit. Una ejecución manual la lanza un desarrollador.
- Una ejecución contiene 0..* escaneos; `BLOQUEADA` y `FALLIDA` antes del primer escaneo no tienen escaneos. Un escaneo no existe sin ejecución y usa una herramienta.
- Un hallazgo no existe sin un escaneo. Si está clasificado, revisor y fecha de revisión son obligatorios. Toda reclasificación agrega una `RevisionHallazgo` y la última revisión queda como clasificación vigente.

**Agregación:** la ejecución registra herramienta, versión, configuración y tiempos a través de sus escaneos; `duracionTotal` y `causaError` son el resumen de la ejecución.

## 9. Restricciones importantes

- Sin autorización vigente y sin rama autorizada no se ejecuta ningún análisis; el intento se registra como `BLOQUEADA`.
- Pueden coexistir varias autorizaciones activas en un proyecto, pero una rama no puede estar cubierta por más de una autorización activa a la vez.
- El acceso a código y resultados es solo para el propietario y los revisores autenticados y autorizados.
- El revisor puede ser distinto del propietario; la clasificación registra siempre revisor y fecha.
- La comparación automática vs. manual se hace sobre el mismo commit y solo con ejecuciones `COMPLETADA` o `COMPLETADA_PARCIAL`.
- Uso de IA generativa sujeto al protocolo ético del sílabo: la IA propone, el modelo final es responsabilidad del ingeniero. Prompts y verificaciones se documentan en `docs/ia/`.

## 10. Convenciones

- Documentación y especificaciones en español.
- Nombres de entidades y campos del dominio en español, tal como en el modelo de dominio (`docs/modelos/arquitectura.md`).
- Diagramas Mermaid en `docs/modelos/arquitectura.md`: componentes, modelo de dominio y flujos.

## 11. Estado de las changes

- `autorizaciones` (archivada): autenticación JWT, proyectos accesibles, ciclo de autorizaciones con PDF/hash, job de vencimiento y SPA de login, registro, proyectos y autorizaciones.
- `proyectos` (activa, ADR 0007): alta y edición de proyectos, propietario obligatorio desde la creación, URL única y revisores opcionales gestionados por el propietario.
- `autorizaciones-ajustes` (activa, ADR 0008): fecha y vencimiento fijados por el servidor, renovación con exactamente las mismas ramas, hash calculado por el servidor y eliminación de `DISPONIBLE`.

Las changes activas tienen el backend implementado y probado; el frontend y la verificación manual quedan pendientes. Mientras no se archiven, las specs de `openspec/specs/` y los diagramas de `docs/modelos/arquitectura.md` describen el estado previo; los deltas y el diseño de cada change describen el estado objetivo.
