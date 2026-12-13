# SASTRA

Sistema de análisis de seguridad automatizado con SAST y SCA en pipelines CI/CD, con una aplicación web de gestión de autorizaciones.

- Requisitos: `openspec/project.md` y `openspec/specs/`.
- Arquitectura y dominio: `docs/modelos/arquitectura.md`.
- Decisiones: `docs/decisiones/`.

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

## Pruebas

```bash
cd apps/api && ./mvnw verify
cd apps/web && npm test
cd apps/web && npm run build
```

Las pruebas del backend usan Testcontainers (requieren Docker).

## OpenSpec

```bash
openspec status --change autorizaciones
openspec validate autorizaciones --type change --strict
openspec validate --specs --strict
```
