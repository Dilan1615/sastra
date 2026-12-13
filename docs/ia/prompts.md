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

