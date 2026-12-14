# ADR 0008 — Autorizaciones con fecha, ramas y hash en el servidor

- **Estado:** Propuesta (se acepta al archivar la change `autorizaciones-ajustes`)
- **Fecha:** 2026-12-13
- **Change:** `openspec/changes/autorizaciones-ajustes/`
- **Spec:** `openspec/changes/autorizaciones-ajustes/specs/autorizaciones/spec.md`

## Contexto

La implementación actual acepta una `fecha` enviada por el cliente, permite renovar con ramas distintas a las autorizadas y pide un hash SHA-256 opcional en el formulario. Esas tres libertades pueden alargar la vigencia, ampliar el alcance sin una autorización nueva y confundir el hash del cliente con el almacenado. Además, la primera autorización asigna propietario a un proyecto `DISPONIBLE`, lo que mezcla el alta del proyecto con la autorización.

## Decisión

- El servidor fija la `fecha` en UTC y calcula `fechaVencimiento = fecha + 3 meses`; no se acepta `fecha` del cliente.
- La renovación exige exactamente las mismas ramas normalizadas y solo se permite desde `ACTIVA`; una `VENCIDA` exige una autorización nueva.
- El servidor calcula el SHA-256 al registrar o renovar; el cliente no envía hash. La descarga lo recalcula y rechaza la entrega si difiere.
- El propietario debe existir antes de registrar; esta change elimina la asignación implícita y el rol `DISPONIBLE`. Depende de `proyectos` (ADR 0007).
- No hay auditoría persistente de intentos fallidos; se registran en el log. La entrega de notificaciones pertenece a `notificaciones`.

## Alternativas descartadas

- **Fecha del cliente con ventana de retroactividad configurable:** fue la propuesta de la change descartada `revisores-autorizaciones`; reabre la posibilidad de alargar la vigencia y depende de una configuración que puede quedar laxa.
- **Permitir cambiar ramas al renovar:** contradice la spec y mezcla renovación con registro nuevo.
- **Permitir subconjuntos de ramas:** regla intermedia difícil de explicar y auditar.
- **Hash declarado por el cliente:** el servidor ya puede calcularlo; comparar ambos agrega un dato redundante y una fuente de confusión.
- **Entidad de intentos fallidos:** no hay requisito que la respalde; queda como change futura si se necesita auditoría.

## Consecuencias

- **BREAKING (API):** desaparecen `fecha` y `hashSha256` de `POST .../autorizaciones` y `.../{autorizacionId}/renovar`; los clientes que los envíen ya no alteran la vigencia ni el hash, y renovar con otras ramas recibe error.
- El formulario deja de pedir fecha y hash; el detalle y el listado muestran los valores calculados.
- La renovación muestra las ramas como solo lectura.
- Los proyectos existentes deben tener propietario antes de desplegar esta change; el orden es `proyectos` y luego `autorizaciones-ajustes`.
- Actualiza parcialmente el ADR 0002 (vigencia y renovación) y el ADR 0004 (hash calculado por el servidor).
