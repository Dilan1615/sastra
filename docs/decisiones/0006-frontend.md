# ADR 0006 — Frontend React + Vite + TypeScript

- **Estado:** Aceptada
- **Fecha:** 2026-12-13

## Contexto

`docs/decisiones/0001-stack.md` dejó abierta la elección del frontend entre React, Vue y Thymeleaf. La aplicación debe cubrir autenticación, listado de proyectos, y el ciclo completo de autorizaciones con formularios multipart y confirmaciones, además de servir los diseños ya generados en `.stitch/designs/`.

## Decisión

- SPA con React 19, Vite y TypeScript estricto.
- React Router para las rutas `/login`, `/registro`, `/proyectos`, `/proyectos/:proyectoId/autorizaciones`, `.../registrar`, `.../:autorizacionId` y `.../:autorizacionId/renovar`.
- El token de acceso se conserva en memoria; el de renovación queda en cookie `HttpOnly`, de modo que recargar la página recupera la sesión llamando a `/api/auth/refresh`.
- Estilos propios en CSS con los tokens de `.stitch/DESIGN.md` (IBM Plex, verde azulado, bordes finos), sin framework de componentes.
- Pruebas con Vitest, React Testing Library y MSW; el proxy de Vite y nginx envían `/api` a la API.
- En desarrollo la web corre en `5173` y la API en `8090`; en Docker nginx sirve la SPA y hace de proxy inverso.

## Alternativas descartadas

- **Thymeleaf:** menos interacción, obliga a recargar y no reutiliza los diseños; la API ya es REST.
- **Vue:** válido, pero el equipo y los diseños están planteados sobre React; no aporta ventaja.
- **Next.js:** añade SSR que la aplicación interna no necesita y complica el despliegue con la API Spring.

## Consecuencias

- El frontend y el backend se despliegan por separado (`apps/web` y `apps/api`), unidos por `/api`.
- La cookie de renovación exige same-origin; nginx y el proxy de Vite lo garantizan.
- Los tests de formularios con archivos requieren simular la respuesta de red: jsdom no serializa `Blob` en `multipart/form-data`.
- Cualquier nueva pantalla debe respetar los tokens y la estructura de `DESIGN.md`.
