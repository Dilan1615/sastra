# ADR 0005 — Autenticación con JWT y sesión rotativa

- **Estado:** Aceptada
- **Fecha:** 2026-12-13

## Contexto

La aplicación web necesita identificar al Desarrollador para atribuir proyectos, autorizaciones y revisiones. `docs/decisiones/0001-stack.md` dejó abierta la elección entre JWT propio y OAuth2. El sistema debe funcionar en local sin depender de un proveedor externo y debe servir a una SPA.

## Decisión

- Autenticación local con correo y contraseña.
- Contraseñas hasheadas con BCrypt (coste 12); nunca se almacenan ni se registran en texto plano.
- Token de acceso JWT firmado con HS256, vida de 15 minutos, enviado en `Authorization: Bearer` y mantenido en memoria por la SPA.
- Token de renovación opaco de 32 bytes, vida de 7 días, almacenado hasheado (SHA-256) en `refresh_token` y entregado en cookie `HttpOnly`, `Secure` en producción, `SameSite=Strict` y `Path=/api/auth`.
- Rotación estricta: cada renovación revoca el token usado y emite uno nuevo.
- Cierre de sesión: revoca el token de renovación y borra la cookie.
- Roles: el JWT transporta el rol global (`DESARROLLADOR`); la autorización fina por proyecto (propietario o revisor) se resuelve contra la base de datos en cada operación.
- La API es stateless (`SessionCreationPolicy.STATELESS`) y no usa CSRF porque el token de acceso viaja en cabecera y la cookie solo se usa en `/api/auth`.

## Alternativas descartadas

- **OAuth2 con GitHub:** añade dependencia de un proveedor externo y configuración de una aplicación; se pospone para una versión posterior. No cambia las specs.
- **Refresh token en `localStorage`:** más simple, pero expuesto a XSS.
- **Sesión con cookie para todo:** obliga a CSRF y complica la SPA.

## Consecuencias

- Un token de acceso robado sigue siendo válido hasta 15 minutos; se mitiga con TTL corto y rotación del refresh.
- El frontend debe recuperar la sesión al recargar llamando a `/api/auth/refresh` (la cookie no es legible por JavaScript).
- La cookie exige same-origin en producción (nginx) y el proxy de Vite en desarrollo.
