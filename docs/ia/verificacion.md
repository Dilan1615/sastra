# Verificación de cambios asistidos por IA

## 2026-12-04 — Sincronización de especificaciones

| Error detectado | Corrección aplicada |
|---|---|
| Cardinalidad `1..*` escaneos impedía representar `BLOQUEADA`/`FALLIDA` antes de escanear | `0..*` y nota de estados sin escaneos |
| `TipoDisparador` no distinguía PR abierto de actualizado | `PUSH`, `PR_ABIERTO`, `PR_ACTUALIZADO` |
| CSV omitía revisor y propietario | columnas añadidas en alcance, modelo y spec |
| Comparación automatizado/manual sin duración ni criterio | `duracionTotal` y spec de comparación por commit |
| Clasificación nullable sin estado explícito | nota de nulos hasta revisión y campos obligatorios al clasificar |
| Autorización sin estado, renovación ni revocación | `EstadoAutorizacion`, `renovar`, `revocar` y spec |
| Revisor limitado al propietario | revisor separado, asignación y acceso |
| Notificación “por vencer” sin regla | evento, destinatarios y ventana configurable (7 días) |
| Archivos `docs/decisiones/` y `docs/ia/` ausentes | ADRs y registro IAGen creados |
| Modelo en `.puml` borrado y referencias obsoletas | modelo unificado en `docs/modelos/arquitectura.md` (Mermaid) y referencias actualizadas en `AGENTS.md`, `openspec/config.yaml` y `openspec/project.md` |
| PR validaba solo la rama destino | ahora exige autorización en rama origen y destino, con escenario de bloqueo |
| Reclasificación sin historial | `RevisionHallazgo` con `1..*` revisiones; la última es la vigente |

## Decisiones confirmadas por el ingeniero (ronda 2)

- Q1: se mantiene `BLOQUEADA`/`FALLIDA` y logs del pipeline; no se agrega entidad de intento.
- Q2: renovar con nuevo PDF/hash y nuevo periodo de 3 meses.
- Q3: se permite reclasificar y queda registrada la modificación (`RevisionHallazgo`).
- Q4: en PR se exige autorización en ambas ramas.
- Q5: `Desarrollador` es el usuario; `revisor` es un rol asignado.

## Pendiente de validar con el ingeniero

- Si la comparación debe incluir ejecuciones `FALLIDA`/`BLOQUEADA` (hoy excluidas).

## 2026-12-13 — Implementación de `autorizaciones`

| Error detectado | Corrección aplicada |
|---|---|
| `ResponseCookie.ResponseCookieBuilder` declarado con tipo `ResponseCookie` y `maxAge(0)` con `int` | tipo de retorno corregido y `maxAge(0L)` |
| `@ExceptionHandler` de `MaxUploadSizeExceededException` ambiguo con `ResponseEntityExceptionHandler` | se dejó el manejo de Spring MVC y se retiró el método duplicado |
| Perfil de usuario sin rol pese a la spec | columna `rol` en `desarrollador`, claim `rol` en el JWT y campo en `UsuarioResponse` |
| El puerto 5432 ya estaba ocupado por otro proyecto local | PostgreSQL de SASTRA en `5433` y API en `8090` |
| Flyway no aplicaba el esquema en pruebas | Testcontainers con `@ServiceConnection` y PostgreSQL 16 |

## 2026-12-13 — Autorizaciones y frontend

| Error detectado | Corrección aplicada |
|---|---|
| Dos registros concurrentes de la misma rama podían pasar la validación | bloqueo `SELECT ... FOR UPDATE` del proyecto + índice único parcial `(proyecto_id, rama) WHERE activa` |
| Renovar dejaba las ramas antiguas activas y chocaba con el índice | se marcan inactivas antes de validar el nuevo solape y se hace `flush` |
| Las pruebas de listado no veían el estado `VENCIDA` sin job | evaluación perezosa en listar/obtener además del job diario |
| nginx enviaba `/api` al puerto 8080 | corregido a `api:8090`; `EXPOSE 8090` en el Dockerfile |
| El test del formulario mostraba “Vitest cannot read the bytes of a jsdom Blob” | se simula la respuesta de los envíos multipart y MSW cubre el resto de la red |
| La etiqueta “Ramas cubiertas” coincidía con dos nodos accesibles | la lista usa `aria-label="Ramas seleccionadas"` |
| Los tests acumulaban DOM entre casos | `cleanup` explícito en `src/test/setup.ts` |

## 2026-12-13 — Cierre documental de changes activas

| Error detectado | Corrección aplicada |
|---|---|
| `revisores-autorizaciones` seguía activa y contradecía a `proyectos` y `autorizaciones-ajustes` (revisores en `autorizaciones` vs. `proyectos`; fecha configurable vs. fecha del servidor) | change eliminada del árbol por decisión del ingeniero; quedan las dos changes coherentes |
| `autorizaciones-ajustes` no tenía `design.md` ni `tasks.md` | se crearon con decisiones, alternativas, riesgos, migración y tareas verificables |
| `proyectos` no tenía `design.md` ni `tasks.md` | se crearon, incluido el orden de la migración `V3__proyectos.sql` y la dependencia con `autorizaciones-ajustes` |
| El delta de `autorizaciones-ajustes` omitía los escenarios “Documento faltante o alterado” y “Hash inválido” de la spec vigente | se conservaron esos escenarios y se adaptó su redacción al hash calculado por el servidor; `openspec validate --strict` pasa |
| Las changes referenciaban ADR 0007 y 0008 inexistentes | se crearon ambos ADR y se enlazaron desde los ADR 0002, 0003 y 0004 |
| El `README.md` validaba la change archivada `autorizaciones` | se actualizó con las changes activas, su orden y los comandos vigentes |
| No había registro del cierre documental | se agregó esta entrada y la correspondiente en `docs/ia/prompts.md` |

**Nota:** no se modificó código de `apps/`; las tareas de implementación quedan pendientes en cada `tasks.md`.

## 2026-12-13 — Implementación del backend de las changes activas

| Error detectado | Corrección aplicada |
|---|---|
| `Proyecto` permitía propietario nulo y la primera autorización lo asignaba | constructor con propietario obligatorio, `@JoinColumn(nullable = false)` y backfill en `V3__proyectos.sql` |
| `RolProyecto.DISPONIBLE` y `findAccesibles` incluían proyectos sin propietario | se eliminó el rol, la condición `p.propietario is null` y la reclamación implícita |
| `AutorizacionController` aceptaba `fecha` y `hashSha256` del cliente | se quitaron del contrato; el servidor usa `LocalDate.now(clock)` con `Clock.systemUTC()` y calcula el hash |
| `renovar` aceptaba cualquier conjunto de ramas y liberaba las anteriores antes de validar | se comparan las ramas normalizadas con las persistidas antes de modificar la autorización; si difieren, `400` y la anterior sigue `ACTIVA` |
| No existían endpoints de alta, edición ni revisores | se agregaron `ProyectoRequest`, `RevisorRequest`, `RevisorResponse`, los métodos de `ProyectoService` y las rutas de `ProyectoController` |
| El seed creaba un proyecto sin propietario | solo corre con `app.seed-demo=true`, usa la primera cuenta activa y avisa si no hay ninguna; el valor por defecto pasó a `false` |
| Las pruebas asumían el comportamiento anterior (`DISPONIBLE`, fecha/hash del cliente, propietario asignado al registrar) | se actualizaron las pruebas de autorizaciones y se agregaron `ProyectosIntegrationTest` y `ProyectosConcurrentesTest`; 31 pruebas en verde |
| La migración podía fallar sin un mensaje claro por proyectos huérfanos o URLs duplicadas | `V3__proyectos.sql` verifica ambas condiciones y aborta con un mensaje explícito antes de aplicar las restricciones |

## 2026-12-13 — Frontend de las changes activas

| Error detectado | Corrección aplicada |
|---|---|
| `types.ts` aún tipaba `DISPONIBLE` y `Proyecto` no incluía `revisores` | se ajustó `RolProyecto`, `Revisor`, `ProyectoRequest` y `Proyecto.revisores` |
| El formulario pedía fecha y hash que el servidor ya ignora | se quitaron los campos y se reemplazaron por una ficha de “Vigencia e integridad” calculada por el servidor |
| La renovación permitía cambiar las ramas y el backend responde `400` | el formulario recibe `ramasBloqueadas`, muestra las ramas como chips y las envía igualmente en el `FormData` |
| La baja de un revisor se ejecutaba sin confirmación | confirmación en línea por revisor, con `Cancelar` y estado de envío |
| El modal no movía el foco ni bloqueaba el desplazamiento de fondo | foco al primer control, restauración al cerrar, bloqueo de scroll y animación de entrada con `prefers-reduced-motion` |
| Los tests de proyectos encontraban “Juan Pérez” dos veces (barra lateral y firma) | la aserción usa `getAllByText` para el revisor |
| La familia IBM Plex no se cargaba y caía al tipo del sistema | se añadieron las hojas de Google Fonts en `index.html` con respaldo al sistema |

## 2026-12-13 — Coherencia de autorizaciones (diagnóstico)

Esta entrada registra hallazgos detectados al comparar spec vigente, delta `autorizaciones-ajustes`,
ADR 0002/0004/0007/0008 y código. **No se aplicaron correcciones**: cada propuesta requiere una change
de OpenSpec.

| Hallazgo | Corrección propuesta | Estado |
|---|---|---|
| La spec pide el hash como dato del registro; el servidor lo calcula (ADR 0008) | reformular el requisito y retirar el escenario de comparación | resuelto en el delta pendiente |
| La spec asigna propietario en la primera autorización; el proyecto ya lo exige (ADR 0007/0008) | eliminar la asignación implícita | resuelto en el delta pendiente |
| La spec no fija fecha, límites de ramas ni tamaño del PDF que el código aplica | declarar fecha UTC, límites de ramas y referenciar el ADR 0004 | parcial (tamaño solo en ADR) |
| El perdedor de un registro concurrente recibe un 409 genérico sin la rama | nombrar la rama desde la violación del índice único o reintentar el solape | abierto |
| Una autorización vencida no marcada puede revocarse y quedar `REVOCADA` | evaluar `estaVencida` antes de revocar | abierto |
| No hay prueba de coincidencia exacta de ramas (`refs/heads/`, mayúsculas) ni consumidor de cobertura | agregar prueba y completar en `ejecuciones` | pendiente |
| `project.md` dice «firmada digitalmente»; el código solo valida la cabecera `%PDF-` | decidir el alcance de la firma digital y ajustar el texto o el código | abierto |
| El ADR 0004 conserva la comparación de hash del cliente que deroga el ADR 0008 | eliminar o marcar la viñeta como reemplazada | abierto |
| El delta y los ADR 0007/0008 siguen sin archivar/aceptar; la spec publicada no refleja el código | archivar las changes y aceptar el ADR 0008 | abierto |
