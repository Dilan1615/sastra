# ADR 0002 — Autorizaciones, vigencia y alcance por ramas

- **Estado:** Aceptada, con ajustes propuestos en el ADR 0008
- **Fecha:** 2026-12-04
- **Actualización:** la fecha y el vencimiento pasan a fijarse en el servidor y la renovación exige exactamente las mismas ramas (ADR 0008, change `autorizaciones-ajustes`).

## Contexto

Una autorización firmada habilita el análisis de un proyecto. Se necesita precisar vigencia, renovación, revocación y alcance por ramas.

## Decisión

- Vigencia de 3 meses desde la fecha de autorización.
- Renovación: nueva autorización con nuevo PDF/hash y nuevo periodo; la anterior pasa a `RENOVADA`.
- Revocación: el propietario puede revocar una autorización `ACTIVA`; pasa a `REVOCADA`.
- Pueden coexistir varias autorizaciones `ACTIVA` en un proyecto, pero una rama no puede estar cubierta por más de una autorización activa a la vez.
- Para push se evalúa la rama pusheada. Para PR se exige que la rama origen y la rama destino estén autorizadas; ambas se registran para trazabilidad.
- El PDF se guarda con hash SHA-256; un hash inválido rechaza la autorización.
- Sin cobertura se registra una ejecución `BLOQUEADA` sin escaneos.

## Consecuencias

- `Autorizacion` incorpora `estado`, `fechaVencimiento` y `ramas`.
- El modelo debe permitir `0..*` escaneos para ejecuciones `BLOQUEADA` o `FALLIDA` antes del primer escaneo.
