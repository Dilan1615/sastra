# Proposal

## Why

La spec de `autorizaciones` ya existe y valida, pero se redactó sin una change de OpenSpec y el sistema aún no tiene implementación. Además, la capacidad depende de cuentas de usuario (propietario y revisores autenticados) y de una interfaz web que hoy solo existe como prototipo estático. Esta change formaliza la capacidad, incorpora la autenticación completa y planifica el frontend React que consumirá la API.

## What Changes

- Formalizar la capacidad `autorizaciones` con un delta de refinamientos sobre la spec vigente.
- Introducir la capacidad `autenticacion`: registro, inicio/cierre de sesión, JWT con refresh y control de acceso por rol.
- Incorporar el frontend React + Vite + TypeScript con todas las pantallas: login, registro, proyectos, listado de autorizaciones, detalle, registrar y renovar.
- Refinar requisitos de `autorizaciones`: concurrencia al registrar, vigencia persistida como `VENCIDA`, semántica del hash SHA-256 y descarga del PDF con control de acceso.
- Crear la estructura `apps/api` (Spring Boot 3 + Java 21 + PostgreSQL + Flyway) y `apps/web` (React + Vite), más `docker-compose` para el entorno local.
- Proponer los ADR de autenticación (JWT local vs OAuth2), almacenamiento del PDF en PostgreSQL y stack de frontend.

### Reglas del dominio que toca

- Sin autorización vigente (3 meses) sobre una rama autorizada no se ejecuta análisis; el intento se registra como `BLOQUEADA`.
- La autorización guarda el PDF firmado y su hash SHA-256.
- Una rama no puede estar cubierta por más de una autorización `ACTIVA`.
- El acceso a código y resultados es solo para el propietario y los revisores autenticados.

No se modifican las reglas de ejecuciones, hallazgos, exportación CSV ni notificaciones.

## Capabilities

### New Capabilities

- `autenticacion`: registro de cuentas, inicio y cierre de sesión, emisión/renovación de JWT, roles de acceso e interfaz de login/registro.

### Modified Capabilities

- `autorizaciones`: refinamientos de registro concurrente, vigencia, integridad del PDF y acceso, más una interfaz web de gestión de autorizaciones.

## Impact

- **Nuevo código**: `apps/api` (dominio, persistencia, seguridad, REST) y `apps/web` (SPA React).
- **Base de datos**: migraciones Flyway para `desarrollador`, `proyecto`, `proyecto_revisor`, `autorizacion` y `autorizacion_rama`.
- **APIs**: endpoints de `/api/auth/*`, `/api/usuarios/me` y `/api/proyectos/{id}/autorizaciones*`.
- **Dependencias**: Spring Boot 3, Spring Security, Flyway, PostgreSQL, React, Vite, React Router.
- **Documentación**: ADR 0004 (PDF/hash), ADR 0005 (autenticación), ADR 0006 (frontend); actualización de `docs/modelos/arquitectura.md`, `openspec/config.yaml` y `docs/ia/`.
- **Fuera de alcance**: ejecuciones y escaneos, hallazgos, exportación CSV, notificaciones en UI, DAST, pruebas de penetración y corrección automática.
