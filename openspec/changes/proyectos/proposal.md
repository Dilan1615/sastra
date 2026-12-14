# Proposal

## Why

El sistema no tiene forma de crear ni editar proyectos: solo existe un proyecto de demostración sembrado. Además, el propietario se asigna recién en la primera autorización y cualquier usuario autenticado puede gestionar un proyecto sin propietario (`DISPONIBLE`). Eso deja incompleto el acceso y hace que el flujo real dependa de datos precargados.

## What Changes

- Agregar alta y edición de proyectos; el creador queda como propietario al crear.
- Exigir propietario en todo proyecto; eliminar el estado `DISPONIBLE` y la reclamación.
- Hacer única la `urlRepositorio` a nivel global.
- Mantener revisores como función opcional y secundaria: el propietario es el revisor principal.
- Mover la asignación de revisores de `hallazgos` a `proyectos`, donde pertenece la regla de acceso.
- Exponer `POST/PUT /api/proyectos`, el panel secundario de revisores y un seed solo para demostración.
- **BREAKING** (comportamiento): dejan de existir proyectos sin propietario; el alta fija al propietario.
- **BREAKING** (datos): migración con backfill del propietario desde la primera autorización y borrado de proyectos demo sin autorizaciones.

### Reglas del dominio que toca

- El acceso al código y a los resultados es solo para el propietario y los revisores autenticados.
- El revisor puede ser distinto del propietario, pero es opcional; el propietario es el revisor principal.
- Una rama no puede estar cubierta por más de una autorización `ACTIVA`; esta change no cambia esa regla, solo quién puede administrar el proyecto.

No se modifican las reglas de ejecuciones, escaneos, exportación CSV ni notificaciones.

## Capabilities

### New Capabilities

- `proyectos`: alta, edición, propiedad, acceso y revisores opcionales por proyecto.

### Modified Capabilities

- `hallazgos`: se retira "Asignación de revisores", que pasa a `proyectos`; la clasificación por propietario o revisor asignado se conserva.

## Impact

- **API**: `POST /api/proyectos`, `PUT /api/proyectos/{id}`, `GET/POST/DELETE /api/proyectos/{id}/revisores`; `ProyectoResponse` incluye propietario y revisores.
- **Backend**: `Proyecto`, `ProyectoService`, `ProyectoController`, `AccesoProyectos`, `ProyectoRepository`, `DemoDataSeeder`.
- **Base de datos**: migración `V3__proyectos.sql` para propietario obligatorio, URL única y backfill de datos existentes.
- **Frontend**: formulario de alta/edición de proyecto y panel secundario de revisores solo para el propietario.
- **Documentación**: ADR 0007, actualización de `openspec/project.md`, `docs/modelos/arquitectura.md` y `README.md`.
- **Fuera de alcance**: borrado o archivado de proyectos, transferencia de propiedad, invitación o consentimiento del revisor, notificaciones, ejecuciones y hallazgos fuera de la asignación.
