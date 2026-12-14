# ADR 0003 — Revisión de hallazgos y CSV

- **Estado:** Aceptada, con reubicación propuesta en el ADR 0007
- **Fecha:** 2026-12-04
- **Actualización:** la asignación de revisores pasa de `hallazgos` a `proyectos` (ADR 0007, change `proyectos`); el acceso de lectura y clasificación se conserva.

## Contexto

La clasificación de hallazgos necesita revisor y fecha. El revisor puede ser una persona distinta del propietario del código.

## Decisión

- El propietario del proyecto puede clasificar hallazgos.
- El propietario puede asignar uno o más revisores; ellos también pueden clasificar.
- Un hallazgo no revisado tiene `clasificacion`, `revisor` y `fechaRevision` nulos.
- Al clasificar se registran `VULNERABILIDAD_CONFIRMADA` o `FALSO_POSITIVO`, revisor y fecha; si clasifica el propietario, se registra como revisor.
- Se permite reclasificar. Cada cambio crea una `RevisionHallazgo` con clasificación, revisor y fecha; el hallazgo conserva la última revisión como clasificación vigente y mantiene el historial.
- El CSV incluye propietario y revisor, además de clasificación y fecha de revisión.
- La app es la fuente de verdad de la clasificación; el CSV es un artefacto de salida, no se reimporta.

## Consecuencias

- `Hallazgo` mantiene la clasificación vigente y se relaciona con `RevisionHallazgo` (`1..*`); cada revisión referencia al revisor (`Desarrollador`).
- El acceso a resultados se extiende al propietario y a los revisores asignados.
- Las notificaciones se envían a ambos.
