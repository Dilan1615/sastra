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
