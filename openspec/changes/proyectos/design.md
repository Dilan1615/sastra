# Design — Proyectos, propiedad y revisores

## Context

Ver `proposal.md` para la motivación. El estado actual:

- `Proyecto` existe con `propietario` opcional (`@JoinColumn(name = "propietario_id")`), `urlRepositorio` sin restricción de unicidad y una relación `@ManyToMany` con `Desarrollador` para revisores (`proyecto_revisor`).
- `ProyectoService` solo lista y obtiene proyectos; no hay alta, edición ni gestión de revisores.
- `ProyectoRepository.findAccesibles` incluye `p.propietario is null`, y `AccesoProyectos` devuelve `DISPONIBLE` para esos proyectos. Cualquier usuario autenticado puede reclamarlos al registrar la primera autorización.
- `DemoDataSeeder` crea un proyecto sin propietario cuando la tabla está vacía.
- `V2__autorizaciones.sql` define `proyecto.propietario_id` como nullable y no tiene índice único sobre `url_repositorio`.
- La spec de `hallazgos` contiene el requisito “Asignación de revisores”, pero la asignación no tiene endpoint ni interfaz.
- El frontend lista proyectos y muestra “Sin propietario” para `DISPONIBLE`; no hay formulario de alta ni panel de revisores.

Restricciones:

- El acceso a código y resultados es solo para el propietario y los revisores autenticados.
- Una rama no puede estar cubierta por más de una autorización `ACTIVA`; esta change no cambia esa regla.
- No hay servicio de correo: la asignación de revisor es interna y por correo exacto de una cuenta existente.
- `proyectos` se implementa antes o junto con `autorizaciones-ajustes`, que elimina la asignación implícita de propietario.

## Goals / Non-Goals

**Goals:**

- Permitir crear y editar proyectos con validación y URL de repositorio única.
- Fijar al creador como propietario y eliminarlo como estado opcional o reclamable.
- Mover la asignación de revisores a `proyectos`, con gestión exclusiva del propietario.
- Exponer propietario y revisores en la API y en la interfaz.
- Migrar los datos existentes sin perder autorizaciones.

**Non-Goals:**

- Borrado o archivado de proyectos, transferencia de propiedad y cambio de propietario.
- Invitación, consentimiento o notificación al revisor.
- Autenticación externa, directorio de usuarios o búsqueda por nombre/correo parcial.
- Ejecuciones, escaneos, hallazgos, exportación CSV y notificaciones.

## Decisions

### 1. Propiedad obligatoria desde la creación

`Proyecto.propietario` pasa a ser obligatorio. El creador autenticado queda como propietario en la misma transacción del alta y no cambia por autorizaciones ni por edición. No se implementa transferencia de propiedad.

**Alternativas:** mantener `DISPONIBLE` y asignar al primer usuario que registra una autorización (es el comportamiento actual, pero permite reclamar proyectos ajenos y mezcla alta con autorización); permitir proyectos sin propietario administrados por un rol global (agrega un actor y permisos que la spec no define).

**Consecuencia:** todo proyecto tiene exactamente un propietario; las autorizaciones se registran sobre un propietario existente.

### 2. Alta y edición de proyectos

- `POST /api/proyectos` crea el proyecto con `nombre`, `urlRepositorio` y `tecnologia`; responde `201` y el `ProyectoResponse` con el creador como propietario.
- `PUT /api/proyectos/{id}` edita los mismos campos; solo el propietario; responde `200` con el proyecto actualizado.
- Validación: nombre no vacío y máximo 160 caracteres, URL no vacía y máximo 500 con formato `http(s)://`, tecnología no vacía y máximo 80.
- La URL se normaliza con `trim` y se compara de forma exacta; un índice único en la base y una comprobación en el servicio devuelven `409` con un mensaje claro cuando ya existe.
- La edición no cambia al propietario ni toca autorizaciones.

**Alternativas:** `PATCH` parcial (más complejo para tres campos obligatorios); permitir que cualquier revisor edite (contradice la propiedad); unicidad por proyecto (no evita duplicados globales).

### 3. Revisores opcionales administrados por el propietario

- `GET /api/proyectos/{id}/revisores`: propietario y revisores del proyecto.
- `POST /api/proyectos/{id}/revisores` con `{ "correo": "..." }`: solo propietario; resuelve una cuenta activa por correo exacto (normalizado a minúsculas); responde `201` si se crea y `200` si ya era revisor.
- `DELETE /api/proyectos/{id}/revisores/{desarrolladorId}`: solo propietario; responde `204`.
- El propietario no puede asignarse a sí mismo; la cuenta inactiva o inexistente se rechaza con un error que no revela el directorio.
- La operación bloquea la fila del proyecto (`findByIdForUpdate`) para serializar asignaciones concurrentes; la PK compuesta `(proyecto_id, desarrollador_id)` es la última defensa y un duplicado se resuelve como idempotente (`200`) en lugar de `409`.
- El revisor obtiene acceso de lectura al proyecto, sus autorizaciones, su PDF y sus hallazgos; no edita el proyecto ni gestiona revisores.

**Alternativas:** endpoints planos `/api/revisores` (pierden el contexto y complican la autorización); asignar por ID de usuario (obliga a conocer IDs internos); invitación por correo (fuera de alcance, no hay servicio de correo); mantener la asignación en `hallazgos` (duplica una regla de acceso por proyecto).

### 4. Eliminación de `DISPONIBLE` y del acceso reclamable

Se elimina `RolProyecto.DISPONIBLE`, la condición `p.propietario is null` de `findAccesibles` y la rama correspondiente de `AccesoProyectos`. Un usuario que no es propietario ni revisor recibe `403`; un proyecto sin propietario no existe en el flujo vigente.

**Alternativas:** conservar `DISPONIBLE` solo para lectura (mantiene un estado que la spec ya no justifica y complica la interfaz); convertir los proyectos huérfanos en “sin propietario” y ocultarlos (deja datos inaccesibles sin resolver la causa).

### 5. Migración `V3__proyectos.sql`

La migración debe ejecutarse en este orden para no perder datos:

1. Crear un índice único sobre `proyecto.url_repositorio` después de comprobar que no hay duplicados; si los hay, la migración falla y se resuelven manualmente.
2. Backfill de `propietario_id` desde la autorización más antigua de cada proyecto (`MIN(creado_en)` o `MIN(id)` como desempate).
3. Eliminar los proyectos de demostración sin autorizaciones y sin propietario (`url_repositorio` del seed) para no bloquear el `NOT NULL`.
4. Verificar que no queden proyectos con `propietario_id` nulo; si quedan, abortar la migración con un mensaje explícito.
5. Aplicar `ALTER TABLE proyecto ALTER COLUMN propietario_id SET NOT NULL`.
6. Añadir la restricción única de `url_repositorio` si no se creó antes como índice.

**Alternativas:** asignar los proyectos huérfanos al primer usuario (dato arbitrario y peligroso); dejar la columna nullable y validar solo en el servicio (la base seguiría permitiendo estados inválidos); borrar todos los proyectos sin autorizaciones (pierde datos legítimos).

**Consecuencia:** los proyectos demo sin autorizaciones desaparecen; los proyectos con autorizaciones conservan su propietario histórico.

### 6. Seed solo para demostración

`DemoDataSeeder` deja de crear proyectos sin propietario. Solo se ejecuta con `app.seed-demo=true` explícito y, si existe al menos un `Desarrollador` activo, crea el proyecto demo con ese usuario como propietario; si no hay cuentas, registra un aviso y no crea nada. El seed no crea credenciales ni usuarios.

**Alternativas:** crear un usuario demo con contraseña fija (riesgo de credenciales conocidas); mantener el seed actual (viola la propiedad obligatoria); eliminar el seed (pierde la ayuda local, pero es aceptable).

### 7. Contrato de API y errores

- `GET /api/proyectos` y `GET /api/proyectos/{id}` incluyen `propietarioId`, `propietarioNombre` y `revisores: [{ id, nombre, correo }]`.
- `POST /api/proyectos` → `201`; `PUT /api/proyectos/{id}` → `200`; `GET/POST/DELETE` de revisores según lo anterior.
- Errores con `ProblemDetail`: `400` validación o cuenta inactiva, `401` sin sesión, `403` sin permiso, `404` proyecto o cuenta inexistente, `409` URL duplicada; una asignación concurrente se resuelve como idempotente.
- El propietario se expone con nombre para la interfaz; no se expone el hash de contraseña ni datos de autenticación.

### 8. Interfaz

- `ProyectosPage` agrega el alta y la edición de proyectos para el propietario, muestra propietario y conteo de revisores, y conserva “Ver autorizaciones”.
- El panel de revisores es secundario: un modal reutilizable lista nombre y correo, permite agregar por correo y quitar con confirmación; solo lo ve el propietario.
- El revisor ve el proyecto y la lista de revisores sin acciones de edición, alta o baja.
- El usuario ajeno no ve el proyecto; el listado no muestra “Sin propietario”.

### 9. Pruebas

- Backend: alta válida, URL duplicada, datos inválidos, sin sesión, edición por propietario/revisor/ajeno, propiedad obligatoria, acceso, asignación válida, correo inexistente, cuenta inactiva, propietario como revisor, duplicado, quitar y quitar no asignado, y concurrencia.
- Frontend: alta y edición, panel de revisores del propietario, error de correo y vista del revisor sin acciones.
- Migración: probar con un proyecto con autorización (backfill) y con el proyecto demo sin autorización (borrado), y verificar que un propietario nulo restante aborta.

## Risks / Trade-offs

- **Borrado de proyectos demo** → solo afecta al seed sin autorizaciones; se documenta en la migración y se recomienda respaldo antes de desplegar.
- **Backfill ambiguo** → se elige la autorización más antigua; si el proyecto tuvo varias, el propietario es el primero que autorizó, que es la regla histórica.
- **URL única global** → dos equipos no pueden registrar el mismo repositorio; es intencional para evitar duplicados de proyecto.
- **Sin transferencia de propiedad** → si el propietario deja la organización, el proyecto queda sin administración; se resolverá en una change futura.
- **Sin consentimiento del revisor** → un usuario puede ser asignado sin aceptar; se acepta porque el acceso es de solo lectura y la asignación es interna.
- **Correos visibles** → propietario y revisores ven nombre y correo de los demás; colaboran en el mismo proyecto y el dato ya era visible en la asignación.

## Migration Plan

- `V3__proyectos.sql` con el orden del punto 5; ejecutar en desarrollo sobre una copia y verificar el conteo de proyectos antes/después.
- Orden de despliegue: `proyectos` antes de `autorizaciones-ajustes`; ambas pueden ir en la misma release.
- Rollback: restaurar el respaldo de la base; no se puede revertir el borrado de proyectos demo sin él.
- Documentación: ADR 0007, actualización de `openspec/project.md`, `docs/modelos/arquitectura.md`, `README.md` y registro IAGen.

## Open Questions

- Transferencia de propiedad y política para proyectos cuyo propietario se desactiva: fuera de alcance, requiere change propia.
- Normalización de URLs (mayúsculas, `.git`, barra final): se compara el texto tal como se guarda; una normalización más agresiva puede añadirse después.
