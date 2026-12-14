# Proposal

## Why

La autorización acepta una fecha enviada por el cliente que puede alargar la vigencia, la renovación admite ramas distintas a las autorizadas originalmente y el formulario pide un hash que el servidor ya puede calcular. Además, la spec promete registrar intentos fallidos y notificar desde autorizaciones, cosas que hoy no ocurren.

## What Changes

- El servidor fija la `fecha` en UTC y calcula `fechaVencimiento` a +3 meses; se elimina el parámetro `fecha` y la ventana de retroactividad.
- Renovar exige exactamente las mismas ramas y solo se permite desde `ACTIVA`; una `VENCIDA` exige autorización nueva.
- El servidor calcula el SHA-256; se elimina `hashSha256` del formulario y se muestra el valor calculado.
- El propietario ya existe al registrar; se elimina la asignación de propietario en la primera autorización.
- Se elimina `DISPONIBLE`; el acceso queda para el propietario y los revisores opcionales, con lectura para estos últimos.
- Se quita "registra el intento fallido" del requisito de integridad; no hay auditoría persistente.
- La notificación de una ejecución bloqueada se delega a `notificaciones`; autorizaciones solo emite el evento.
- **BREAKING** (comportamiento): clientes que envíen fecha o hash ya no alteran la vigencia ni el hash, y renovar con otras ramas recibe error.
- **BREAKING** (API): registrar y renovar dejan de aceptar `fecha` y `hashSha256`.

### Reglas del dominio que toca

- Sin autorización vigente (3 meses) sobre una rama autorizada no se ejecuta análisis; el intento se registra `BLOQUEADA`.
- La autorización guarda el PDF firmado y su hash SHA-256; el hash se calcula en el servidor y se re-verifica al descargar.
- Una rama no puede estar cubierta por más de una autorización `ACTIVA`.
- Los hallazgos se clasifican como `VULNERABILIDAD_CONFIRMADA` o `FALSO_POSITIVO`, con revisor y fecha.

No se modifican las reglas de ejecuciones, escaneos, hallazgos ni exportación CSV; la entrega de notificaciones queda en su propia capacidad.

## Capabilities

### New Capabilities

Ninguna.

### Modified Capabilities

- `autorizaciones`: registro con fecha del servidor y sin asignar propietario, renovación con las mismas ramas, hash calculado, acceso con revisores opcionales, limpieza de intentos fallidos y notificaciones, e interfaces sin fecha ni hash.

## Impact

- **API**: se quitan `fecha` y `hashSha256` de `POST /api/proyectos/{id}/autorizaciones` y de `.../{autorizacionId}/renovar`.
- **Backend**: `AutorizacionService`, `AutorizacionController`, `DatosAutorizacion`, `AppProperties`, `application.yml`, `AccesoProyectos` y `VencimientoJob`.
- **Base de datos**: sin migración nueva; se conserva el esquema de autorizaciones.
- **Frontend**: formularios sin fecha ni hash, visualización de los valores calculados y renovación con ramas bloqueadas.
- **Documentación**: ADR 0008, actualización de los ADR 0002 y 0004, `README.md` y `.env.example`.
- **Fuera de alcance**: auditoría persistente de intentos fallidos, entrega de notificaciones, ejecuciones, escaneos, hallazgos y exportación CSV.
