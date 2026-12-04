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

Un sistema formado por (a) un pipeline CI/CD que ejecuta análisis **SAST** (código fuente) y **SCA** (dependencias) automáticamente con cada cambio autorizado, y (b) una **aplicación web** donde el desarrollador gestiona autorizaciones, consulta resultados, clasifica hallazgos y recibe notificaciones internas.

- Registra cada ejecución y sus hallazgos de forma trazable.
- Permite exportar los hallazgos para su revisión (CSV con columnas de clasificación y fecha de revisión).
- Permite registrar análisis ejecutados manualmente, con la misma estructura que los automatizados.
- Hace posible comparar análisis automatizados vs. manuales (nº de vulnerabilidades confirmadas y tiempo de análisis).
- **Requiere cuenta de usuario**: la autenticación habilita el acceso restringido y las notificaciones dentro de la propia aplicación.

## 4. Alcance

### Dentro del alcance

- Aplicaciones web analizadas con SAST y SCA dentro de un pipeline CI/CD.
- **Aplicación web** de gestión: autorizaciones, consulta de ejecuciones y hallazgos, clasificación, exportación y notificaciones internas (por usuario autenticado).
- Registro previo de la **autorización firmada digitalmente** (documento PDF) del desarrollador responsable, con **periodo de validez de 3 meses** y **una o más ramas** del repositorio explícitamente seleccionadas. Se guarda el hash (SHA-256) del documento para verificar integridad.
- Disparo automático con push a la rama principal o al abrir/actualizar un pull request **sobre ramas autorizadas**.
- Registro de análisis manuales realizados con las mismas herramientas (indicando el ejecutor).
- De cada ejecución: commit analizado, herramienta con versión y configuración, hora de inicio/fin y duración, y errores con su causa. **Los intentos bloqueados (sin autorización) también se registran.**
- Hallazgos con: herramienta, tipo de análisis, archivo o componente, severidad y CWE/CVE (cuando aplique).
- Clasificación de hallazgos por el desarrollador (`VULNERABILIDAD_CONFIRMADA` / `FALSO_POSITIVO`) con fecha de revisión y revisor.
- Exportación en CSV con columnas de clasificación y fecha de revisión.
- Acceso al código y resultados restringido al desarrollador autenticado y autorizado.

### Fuera del alcance

- Pruebas dinámicas (DAST) y pruebas de penetración.
- Corrección automática de vulnerabilidades.
- Análisis de infraestructura o de proyectos sin autorización registrada.

### Supuestos y decisiones tomadas

| Decisión | Detalle |
|---|---|
| Firma digital | Documento PDF firmado digitalmente; se almacena el PDF y su hash SHA-256 |
| Validez | Periodo de 3 meses desde la fecha de autorización; vencida, se requiere renovación |
| Ramas | La autorización indica explícitamente qué ramas puede analizar (una o varias) |
| Notificaciones | Dentro de la aplicación, por usuario autenticado (requiere sistema de cuentas) |
| Estado parcial | Si SAST o SCA falla pero el otro completa, la ejecución queda **COMPLETADA_PARCIAL** |

## 5. Actores y sistemas externos

| Tipo | Nombre | Rol |
|---|---|---|
| Actor | Desarrollador (con cuenta en la app) | Registra autorización, ejecuta análisis manuales, clasifica hallazgos, exporta, consulta estado y recibe notificaciones |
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
6. **Servicio de notificaciones**: genera alertas internas (ejecución completada, fallida, parcial, bloqueada, autorización por vencer).
7. **API de la aplicación web**: autenticación, CRUD de autorizaciones/ejecuciones/hallazgos, exportación CSV.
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
| Autorización | id, fecha, documentoFirmado (PDF + hash SHA-256), vigencia 3 meses, ramas |
| Proyecto | id, nombre, urlRepositorio, tecnología |
| Commit | id, fecha, rama, hash |
| Ejecución | id, estado, causaError; manual o automática |
| Escaneo | horaInicio, horaFin, duración, archivoConfiguración |
| Herramienta | id, nombre, versión, tipo (`SAST` / `SCA`) |
| Hallazgo | id, tipo, clasificación, severidad, archivo, componentes, versiónComponentes, CWE, CVE, revisor, fechaRevisión |

**Estados de ejecución:** `COMPLETADA`, `COMPLETADA_PARCIAL`, `FALLIDA`, `BLOQUEADA`.

**Reglas de relación**

- Un desarrollador tiene 1..* autorizaciones; cada autorización pertenece a un solo desarrollador y a un solo proyecto.
- Un proyecto tiene varios commits; cada commit pertenece a un solo proyecto.
- Muchas ejecuciones analizan un solo commit. Una ejecución manual la lanza un desarrollador.
- Una ejecución contiene 1..* escaneos; un escaneo no existe sin ejecución y usa una herramienta.
- Un hallazgo no existe sin un escaneo.

## 9. Restricciones importantes

- Sin autorización vigente y sin rama autorizada no se ejecuta ningún análisis; el intento se registra como `BLOQUEADA`.
- El acceso a código y resultados es solo para el desarrollador autenticado y autorizado.
- Uso de IA generativa sujeto al protocolo ético del sílabo: la IA propone, el modelo final es responsabilidad del ingeniero. Prompts y verificaciones se documentan en `docs/ia/`.

## 10. Convenciones

- Documentación y especificaciones en español.
- Nombres de entidades y campos del dominio en español, tal como en el modelo UML.
- Diagramas como código (PlantUML) en `docs/modelos/`, con los renders corregidos en `docs/modelos/renders/`.