# Design — Ajustes de autorizaciones

## Context

Ver `proposal.md` para la motivación. El estado actual del código y de las specs:

- `AutorizacionController` recibe `fecha` y `hashSha256` como parámetros opcionales del formulario multipart, tanto al registrar como al renovar.
- `AutorizacionService.registrar` usa la fecha enviada por el cliente cuando existe y asigna al usuario como propietario del proyecto si `proyecto.propietario` es nulo.
- `AutorizacionService.renovar` acepta cualquier conjunto de ramas; antes de crear la nueva autorización desactiva las ramas de la anterior, de modo que una renovación puede ampliar, reducir o cambiar el alcance.
- `AccesoProyectos` devuelve el rol `DISPONIBLE` cuando el proyecto no tiene propietario y `exigirGestion` deja operar a cualquier usuario autenticado en ese caso.
- El frontend pide fecha y un hash opcional, y permite editar las ramas durante la renovación.
- El evento de una ejecución `BLOQUEADA` no se entrega; la capacidad `notificaciones` todavía no existe.
- La integridad del PDF se verifica al descargar; no hay auditoría persistente de intentos fallidos.

Restricciones:

- La autorización debe conservar el PDF firmado y su hash SHA-256 (regla del dominio).
- Una rama no puede estar cubierta por más de una autorización `ACTIVA`.
- El propietario existe desde la creación del proyecto: esta change depende de `proyectos`.
- Sin código nuevo de notificaciones; solo se emite el evento de dominio.

## Goals / Non-Goals

**Goals:**

- Fijar la fecha y el vencimiento en el servidor, sin aceptar fechas del cliente.
- Exigir exactamente las mismas ramas al renovar y solo desde `ACTIVA`.
- Calcular el SHA-256 en el servidor y dejar de pedirlo en la interfaz.
- Eliminar el estado `DISPONIBLE` y la asignación implícita de propietario.
- Alinear la spec, el frontend y la API con un acceso exclusivo para propietario y revisores opcionales.
- Dejar explícito que la entrega de notificaciones pertenece a `notificaciones`.

**Non-Goals:**

- Alta y edición de proyectos, transferencia de propiedad y gestión de revisores: viven en `proyectos`.
- Auditoría persistente de intentos fallidos de registro o descarga.
- Validación criptográfica de la firma del PDF; solo se valida la firma `%PDF-`, el tipo y el hash.
- Entrega de notificaciones, ejecuciones, escaneos, hallazgos y exportación CSV.

## Decisions

### 1. Fecha y vencimiento fijados por el servidor

Se elimina `fecha` de `DatosAutorizacion`, del formulario multipart y de la interfaz. `registrar` y `renovar` usan `LocalDate.now(clock)` en UTC y calculan `fecha.plusMonths(3)`.

**Alternativas:** aceptar una fecha del cliente dentro de una ventana configurable (fue la propuesta de la change descartada `revisores-autorizaciones`; reabre la posibilidad de alargar la vigencia y depende de configuración); aceptar solo la fecha de hoy enviada por el cliente (sigue confiando en el reloj del cliente).

**Consecuencia:** el parámetro `fecha` desaparece de la API y un cliente que lo envíe lo ignora (el controlador deja de declararlo). La interfaz deja de mostrarlo como campo editable.

### 2. Renovación con exactamente las mismas ramas

Antes de cambiar el estado de la autorización anterior se normalizan las ramas recibidas y se comparan como conjuntos con las ramas persistidas de la autorización renovada. Si difieren, se responde `400` y la transacción no modifica nada. Solo se renueva una autorización `ACTIVA`; una `VENCIDA` exige registrar una autorización nueva.

**Alternativas:** permitir cualquier conjunto (es el comportamiento actual y contradice la spec); permitir subconjuntos (regla intermedia difícil de explicar y de auditar); crear una autorización nueva con otro alcance (es el flujo correcto para cambiar ramas).

**Consecuencia:** el frontend muestra las ramas como solo lectura en la renovación y las envía igualmente; el servidor sigue siendo la autoridad.

### 3. Hash SHA-256 calculado en el servidor

Se elimina `hashSha256` de `DatosAutorizacion`, del formulario multipart y de la interfaz. El servidor calcula el hash al registrar o renovar, lo persiste y lo devuelve en `AutorizacionResponse`. La descarga sigue recalculando el hash y rechaza la entrega si difiere.

**Alternativas:** mantener el hash declarado opcional (permite detectar un error de carga antes de guardar, pero agrega un dato que el servidor ya puede calcular y abre la puerta a confundir el hash del cliente con el almacenado); confiar en el hash del cliente (no verificable).

**Consecuencia:** el formulario solo valida el PDF y las ramas; el hash calculado se muestra en el detalle y en el listado.

### 4. Propietario existente y eliminación de `DISPONIBLE`

`registrar` deja de asignar propietario. `AccesoProyectos` solo reconoce `PROPIETARIO` y `REVISOR`; el rol `DISPONIBLE`, la rama de consulta `p.propietario is null` y la reclamación implícita desaparecen. Un proyecto sin propietario no existe en el flujo vigente y no se puede gestionar.

**Dependencia:** `proyectos` debe crear el proyecto con propietario y migrar los proyectos existentes. Sin esa change, un proyecto sembrado sin propietario quedaría inaccesible; por eso el despliegue de ambas changes va junto.

**Alternativas:** conservar `DISPONIBLE` y la asignación en la primera autorización (es el comportamiento actual, pero impide separar el alta de proyecto de la autorización y deja un proyecto reclamable por cualquier usuario).

**Consecuencia:** el propietario no cambia al registrar autorizaciones; el revisor tiene solo lectura; un usuario ajeno recibe `403`.

### 5. Sin auditoría persistente de intentos fallidos

El requisito de integridad deja de prometer el registro de intentos fallidos. Una descarga con hash inválido o un registro rechazado se registra en el log de la aplicación, no en una tabla de auditoría. La entidad y el esquema no cambian.

**Alternativas:** crear una entidad `IntentoFallido` (fuera del alcance y sin requisito que la respalde); reutilizar `Ejecucion` (mezcla conceptos y no aplica a fallos de registro).

**Consecuencia:** el hueco queda documentado; si se requiere auditoría, será una change propia.

### 6. Notificaciones delegadas

`autorizaciones` solo publica `AutorizacionRegistrada`, `AutorizacionRenovada`, `AutorizacionRevocada` y `AutorizacionVencida`; el evento de una ejecución `BLOQUEADA` lo emite `ejecuciones`. La entrega de la notificación se define en `notificaciones`.

**Alternativas:** notificar desde el servicio de autorizaciones (duplica la responsabilidad y adelanta una capacidad que aún no existe).

### 7. Contrato de API y compatibilidad

- `POST /api/proyectos/{id}/autorizaciones` y `.../{autorizacionId}/renovar` conservan `pdf` y `ramas`; dejan de aceptar `fecha` y `hashSha256`.
- Los errores siguen usando `ProblemDetail`: `400` validación o ramas distintas, `403` sin permiso, `404` proyecto o autorización inexistente, `409` rama cubierta o estado no renovable, `413` PDF demasiado grande.
- **BREAKING:** los clientes que envíen `fecha` o `hashSha256` ya no alteran la vigencia ni el hash; renovar con otras ramas recibe error.

**Alternativas:** mantener parámetros ignorados por compatibilidad (silencia errores y alarga la deuda).

### 8. Interfaz

- `FormularioAutorizacion` elimina los campos de fecha y hash; muestra la fecha y el hash calculados en el detalle y en el listado.
- La renovación muestra las ramas como chips de solo lectura (`ramasBloqueadas`); el registro las mantiene editables.
- El listado de proyectos deja de mostrar “Sin propietario”; el alta y la edición de proyectos pertenecen a `proyectos`.
- La vista de revisor conserva la lectura y el PDF, sin acciones de registrar, renovar ni revocar.

## Risks / Trade-offs

- **Clientes existentes** → la API cambia; el frontend se actualiza en la misma entrega y los errores se documentan como breaking.
- **Proyectos sin propietario** → si `proyectos` no se aplica antes, quedan inaccesibles; se declara la dependencia y se migran en `V3__proyectos.sql`.
- **Renovación rígida** → cambiar ramas exige registrar una autorización nueva; es la regla de la spec y evita solapes accidentales.
- **Sin auditoría de fallos** → no hay evidencia persistente de intentos rechazados; se acepta y se documenta.
- **Fecha del servidor** → un desfase horario del servidor afecta la vigencia; se usa `Clock` y UTC, con pruebas de reloj fijo.
- **Hash calculado** → el usuario no puede comparar un hash propio antes de guardar; el detalle muestra el valor calculado para verificarlo después.

## Migration Plan

- Sin migración Flyway nueva: el esquema de autorizaciones se conserva.
- Orden de despliegue: `proyectos` (crea propietario y migra datos) y luego `autorizaciones-ajustes`; si se aplican juntas, primero la migración de proyectos.
- Rollback: restaurar la versión anterior de la API y del frontend; los datos de autorizaciones no cambian de forma.
- Documentación: ADR 0008, actualización de los ADR 0002 y 0004, `README.md`, `.env.example`, `docs/modelos/arquitectura.md` y registro IAGen.

## Open Questions

- Ninguna bloqueante. La auditoría persistente de intentos fallidos y la entrega de notificaciones quedan fuera y requieren changes propias.
