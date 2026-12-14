# ADR 0007 — Proyectos con propietario y revisores opcionales

- **Estado:** Propuesta (se acepta al archivar la change `proyectos`)
- **Fecha:** 2026-12-13
- **Change:** `openspec/changes/proyectos/`
- **Spec:** `openspec/changes/proyectos/specs/proyectos/spec.md`

## Contexto

Hoy `Proyecto` nace sin propietario (`propietario_id` nullable), el listado incluye esos proyectos como `DISPONIBLE` y cualquier usuario autenticado puede reclamarlos al registrar la primera autorización. No existen endpoints de alta, edición ni gestión de revisores; el único proyecto disponible es un seed de demostración. La regla de asignación de revisores vive en la spec `hallazgos`, aunque es una regla de acceso por proyecto.

## Decisión

- Todo proyecto tiene exactamente un propietario desde su creación; el creador es el propietario y no cambia por autorizaciones ni por edición.
- Se agregan `POST /api/proyectos` y `PUT /api/proyectos/{id}`; solo el propietario edita.
- `url_repositorio` es única a nivel global.
- Se elimina `RolProyecto.DISPONIBLE` y la reclamación implícita. El acceso queda para el propietario y los revisores asignados; el revisor tiene solo lectura.
- La asignación de revisores se mueve de `hallazgos` a `proyectos`: lista, alta por correo exacto de una cuenta activa y baja, exclusivamente por el propietario. El propietario no puede asignarse a sí mismo.
- `V3__proyectos.sql` hace backfill del propietario desde la autorización más antigua, elimina el proyecto demo sin autorizaciones y aplica `NOT NULL` y unicidad de URL.
- El seed solo se ejecuta con `app.seed-demo=true` y usa un `Desarrollador` existente como propietario; no crea usuarios ni credenciales.

## Alternativas descartadas

- **Mantener `DISPONIBLE`:** permite reclamar proyectos ajenos y mezcla el alta del proyecto con la autorización.
- **Propietario nullable validado solo en el servicio:** la base seguiría admitiendo estados inválidos y la migración no sería verificable.
- **Asignación de revisores en `hallazgos`:** duplica una regla de acceso por proyecto y permite que las dos specs diverjan.
- **Invitación por correo:** requiere un servicio de correo fuera del alcance.
- **Transferencia de propiedad en esta change:** agrega reglas y auditoría que la spec no define; queda para una change futura.

## Consecuencias

- Los proyectos existentes con autorización conservan como propietario al primer autorizante; los demos sin autorización se eliminan.
- Un proyecto cuyo propietario se desactiva queda sin administración hasta que exista transferencia de propiedad (fuera de alcance).
- El revisor no puede editar el proyecto ni gestionar revisores; el acceso de lectura se conserva en `autorizaciones` y `hallazgos`.
- La unicidad de URL impide registrar dos proyectos para el mismo repositorio, aunque sean de equipos distintos.
- Se actualizan `openspec/project.md`, `docs/modelos/arquitectura.md` y `README.md` al archivar la change.
