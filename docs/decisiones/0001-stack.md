# ADR 0001 — Stack base

- **Estado:** Aceptada (con opciones abiertas)
- **Fecha:** 2026-12-04

## Contexto

El sistema combina un pipeline CI/CD, una API y una aplicación web para gestionar autorizaciones, ejecuciones, hallazgos, exportación y notificaciones.

## Decisión

- Backend: Java 21 + Spring Boot 3.
- Persistencia: PostgreSQL + Spring Data JPA + Flyway.
- Autenticación: Spring Security + JWT (u OAuth2 con GitHub, pendiente de ADR).
- Pipeline: GitHub Actions o GitLab CI (pendiente de ADR).
- SAST: Semgrep + Bandit. SCA: Trivy o Grype (pendiente de ADR).
- Exportación CSV: Apache Commons CSV.
- Firma PDF / hash: Apache PDFBox + Bouncy Castle.
- Despliegue: Docker + docker-compose.

## Consecuencias

- Las opciones marcadas con “/” u “o” requieren ADR antes de implementarse.
- El stack queda alineado con `openspec/project.md`, sección 7.
