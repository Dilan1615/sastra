# SASTRA

Sistema de análisis de seguridad automatizado con SAST y SCA en pipelines CI/CD, con una aplicación web de gestión de autorizaciones.

- Requisitos: `openspec/project.md` y `openspec/specs/`.
- Arquitectura y dominio: `docs/modelos/arquitectura.md`.
- Decisiones: `docs/decisiones/`.
- Registro del uso de IA: `docs/ia/prompts.md` y `docs/ia/verificacion.md`.

## Estado del proyecto

La change `autorizaciones` está archivada e implementada: autenticación JWT, proyectos accesibles, ciclo de autorizaciones con PDF verificado, job de vencimiento y SPA de login, registro, proyectos y autorizaciones.

Hay dos changes activas, con backend y frontend implementados y pendientes de verificación manual y archivado:

- `proyectos`: alta y edición de proyectos, propiedad obligatoria, URL única y revisores opcionales. La SPA incluye el alta y la edición desde el listado y el panel de revisores por correo, con baja confirmada.
- `autorizaciones-ajustes`: fecha y vencimiento fijados por el servidor, renovación con las mismas ramas, hash calculado por el servidor y eliminación de `DISPONIBLE`. El formulario web ya no pide fecha ni hash, y la renovación muestra las ramas bloqueadas.

El orden de implementación es `proyectos` y después `autorizaciones-ajustes`, porque la segunda elimina la asignación implícita de propietario. Los ADR 0007 y 0008 documentan esas decisiones. La migración `V3__proyectos.sql` hace el backfill del propietario y aplica las nuevas restricciones.

## Estructura

```
apps/api    API REST (Java 21 + Spring Boot 3 + PostgreSQL + Flyway)
apps/web    SPA (React + Vite + TypeScript)
openspec/   requisitos, specs y changes
docs/       modelos, decisiones y registro IAGen
```

## Entorno local

Requisitos: Java 21, Node 22, Docker y Docker Compose.

```bash
cp .env.example .env
docker compose up -d postgres
```

PostgreSQL queda en `localhost:5433` (para no chocar con instalaciones locales) y la API en `localhost:8090`.

El proyecto de demostración solo se siembra con `SEED_DEMO=true`; por defecto no se crea. Si se habilita, usa como propietario la primera cuenta activa y no crea usuarios.

### API

```bash
cd apps/api
./mvnw spring-boot:run
```

### Web

```bash
cd apps/web
npm ci
npm run dev
```

La SPA queda en `http://localhost:5173` y el proxy de Vite envía `/api` a `http://localhost:8090`.

### Todo con Docker

```bash
docker compose up --build
```

La web queda en `http://localhost:5173` y la API en `http://localhost:8090`.

### OpenCode (MCP)

`opencode.json` no se versiona porque contiene claves. Usa la plantilla y exporta las variables en tu shell:

```bash
cp opencode.example.jsonc opencode.json
export CONTEXT7_API_KEY="tu-clave"
export STITCH_API_KEY="tu-clave"
```

## Pruebas

```bash
cd apps/api && ./mvnw verify
cd apps/web && npm test
cd apps/web && npm run build
```

Las pruebas del backend usan Testcontainers (requieren Docker).

## OpenSpec

```bash
openspec list
openspec status --change proyectos
openspec status --change autorizaciones-ajustes
openspec validate proyectos --type change --strict
openspec validate autorizaciones-ajustes --type change --strict
openspec validate --specs --strict
```
