# Registro de prompts (protocolo IAGen)

## 2026-12-03 — Análisis de inconsistencias

**Prompt:** “realiza un análisis a docs y encuentra inconsistencias en base a los 3 archivos presentados”.

**Resultado:** se detectaron contradicciones entre `contexto.md`, `funcionalidad.md` y `reglasNegocio.md` (v1 vs. v2), estados PARCIAL, RF10-RF12 inexistentes y vacíos en autorización, revisión e integridad.

## 2026-12-04 — Mejora de especificaciones

**Prompt:** “con las mejoras aplicadas, ¿qué inconsistencias encuentras ahora?” y “¿cómo mejorarías las especificaciones? Puedes hacerme preguntas”.

**Decisiones aportadas por el ingeniero:**

- Q1: usar `openspec/specs/` como fuente normativa.
- Q2: no forzar escaneos; registrar el intento si no se logra ejecutar.
- Q3: autorización renovable y revocable; varias autorizaciones para varias ramas.
- Q4: el revisor puede ser distinto del propietario; el CSV incluye dueño y revisor.
- Q5: comparar mismo commit por vulnerabilidades confirmadas y duración.
- Q6: disparadores PUSH, PR_ABIERTO y PR_ACTUALIZADO.

## 2026-12-04 — Ronda 2 y formato del modelo

**Prompt:** “Q1: Mantener. Q2: Renovar para que sea mas consistente. Q3: SI permitirle, pero que quede registrado la modificacion. Q4: Exigir autorizacion en ambas ramas cuando se trate de un pull request. Q5: Mantener el Desarrollador como un usuario y revisor como su rol asignado.”

**Prompt:** “Actulizalo como mermaid, pero agregar informacion y podria cambiar el nombre a uno que representa mas como arquitectura…”

**Resultado:** `RevisionHallazgo` para historial de clasificaciones, PR con autorización en ambas ramas, `Desarrollador` con rol de revisor, modelo unificado en `docs/modelos/arquitectura.md` con vistas de componentes, dominio y flujos.

## 2026-12-13 — Change `autorizaciones`

**Prompt:** “implementa la change apps/api y apps/web”.

**Decisiones aportadas por el ingeniero (previas):** delta de `autorizaciones` solo con refinamientos, PDF firmado en `bytea` de PostgreSQL, autenticación completa con UI, frontend React + Vite + TypeScript y todas las pantallas de los diseños Stitch.

**Resultado:** bootstrap de `apps/api` y `apps/web`, autenticación con JWT y refresh rotativo, migraciones Flyway, ADR 0004/0005/0006 y pruebas de integración con Testcontainers.

## 2026-12-13 — Implementación de `autorizaciones`

**Prompt:** “implementa la change apps/api y apps/web” (continuación).

**Resultado:** dominio de autorizaciones (proyecto, propietario, revisores, ramas, estados y vencimiento), API multipart con PDF en `bytea` y SHA-256, job de vencimiento y eventos; SPA con login, registro, proyectos, listado, detalle, registro, renovación y revocación, con vista de revisor en solo lectura. 23 pruebas de backend y 11 de frontend en verde.

## 2026-12-13 — Cierre documental de las changes activas

**Prompt:** “termina la documentación de /home/ubuntu/Escritorio/sastra; sí, de momento no toques el código”.

**Decisiones aportadas por el ingeniero:**

- Eliminar `revisores-autorizaciones` del árbol: quedó obsoleta frente a `proyectos` + `autorizaciones-ajustes`.
- Mantener el código sin cambios; el trabajo se limita a specs, diseño, tareas, ADR, README y registro IAGen.

**Resultado:** `proyectos` y `autorizaciones-ajustes` quedan con `proposal.md`, `design.md`, `tasks.md`, `README.md`, `.openspec.yaml` y deltas de spec válidos. Se documentan los ADR 0007 (proyectos) y 0008 (autorizaciones), se actualizan los ADR 0002, 0003 y 0004, y se corrige el bloque OpenSpec del `README.md`.

## 2026-12-13 — Implementación del backend de las changes activas

**Prompt:** “corrige las funciones del backend de acuerdo a la nueva documentacion”.

**Resultado:** backend alineado con `proyectos` y `autorizaciones-ajustes`:

- `Proyecto` exige propietario desde la creación; `ProyectoService` incorpora alta, edición y gestión de revisores; `ProyectoController` expone `POST/PUT /api/proyectos` y `GET/POST/DELETE /api/proyectos/{id}/revisores`.
- Se elimina `RolProyecto.DISPONIBLE` y la reclamación implícita; el acceso queda para el propietario y los revisores asignados.
- `V3__proyectos.sql` hace backfill del propietario, elimina el proyecto demo huérfano, aplica `NOT NULL` y crea el índice único de `url_repositorio`.
- `autorizaciones` fija la fecha UTC en el servidor y calcula el vencimiento a 3 meses; la renovación exige exactamente las mismas ramas; el hash SHA-256 lo calcula el servidor y la descarga lo reverifica.
- El seed demo solo se ejecuta con `SEED_DEMO=true` y usa una cuenta activa como propietario.
- Se actualizaron las pruebas de autorizaciones, se agregaron `ProyectosIntegrationTest` y `ProyectosConcurrentesTest`, y pasan 31 pruebas de backend.

## 2026-12-13 — Frontend de las changes activas

**Prompt:** “Genera el frontend para el backend actualizado” con la skill `frontend-design`.

**Decisiones aportadas por el ingeniero:**

- Completar solo `apps/web`: alta y edición de proyectos, panel de revisores, retiro de fecha/hash y ramas bloqueadas en la renovación.
- Mantener la identidad visual existente (IBM Plex, papel claro, verde de acción) y reforzarla con un sello de rol y firmas de revisores, sin rehacer las pantallas de autorizaciones.

**Resultado:** `ProyectosPage` con alta/edición en modal, panel de revisores por correo con baja confirmada, sellos de rol y firmas; `FormularioAutorizacion` sin fecha ni hash y con ramas de solo lectura en la renovación; `AutorizacionDetallePage` muestra propietario y revisores; 18 pruebas de frontend y `npm run build` en verde.

## 2026-12-13 — Modelos MDA de autorizaciones

**Prompt:** “Generame diagramas CIM de MDA, PIM, PSM de la funcionalidad de Autorizaciones”.

**Resultado:** `docs/modelos/mda-autorizaciones.md` con las tres vistas trazadas a la spec y al código:
CIM (glosario, actores, procesos, reglas RN-A01..RN-A11 y modelo conceptual), PIM (clases,
responsabilidades, estados e invariantes INV-A1..INV-A7) y PSM (componentes, esquema PostgreSQL,
endpoints, secuencias de registro y de cobertura, job de vencimiento, rutas del frontend y matriz de
trazabilidad). Se enlaza desde `docs/modelos/arquitectura.md`.

**Verificación:** el PSM se contrastó con `AutorizacionService`, `AutorizacionController`,
`AccesoProyectos`, `VencimientoJob`, las migraciones V1–V3 y `App.tsx`. Se detectaron dos divergencias
spec ↔ código, anotadas en las observaciones: la spec aún describe un hash enviado por el cliente
(contra el ADR 0008, que lo calcula en el servidor) y la asignación implícita de propietario en la
primera autorización (contra los ADR 0007/0008, que lo exigen al crear el proyecto).

## 2026-12-13 — Análisis de coherencia de autorizaciones

**Prompt:** “puede genear un tabla de analisis de coherencia sobre cada requisito donde tenga
discrepcion correccion, puede colocarlo en la seccion que prefieras”.

**Resultado:** sección 5 de `docs/modelos/mda-autorizaciones.md` con 13 hallazgos sobre los 9
requisitos de la spec y 4 hallazgos transversales. Cada fila indica discrepancia, corrección propuesta,
severidad y estado (resuelto por el delta, abierto, parcial o pendiente por otra capacidad).

**Verificación:** se contrastaron la spec vigente, el delta `autorizaciones-ajustes`, los ADR
0002/0004/0007/0008, `project.md` y el código. No se modificaron specs, ADR ni código: el análisis es un
diagnóstico y cualquier cambio normativo requiere una change.
