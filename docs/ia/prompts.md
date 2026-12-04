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
