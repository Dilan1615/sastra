# ADR 0001 — Stack base

- **Estado:** Aceptada (con opciones abiertas)
- **Fecha:** 2026-12-04
- **Actualización:** el ADR 0005 resolvió la autenticación con JWT local y el ADR 0006 el frontend con React + Vite + TypeScript. Siguen abiertos la plataforma CI/CD y la elección entre Trivy y Grype.

## Contexto

El sistema combina un pipeline CI/CD, una API y una aplicación web para gestionar autorizaciones, ejecuciones, hallazgos, exportación y notificaciones.

## Decisión

- Backend: Java 21 + Spring Boot 3.
- Persistencia: PostgreSQL + Spring Data JPA + Flyway.
- Autenticación: Spring Security + JWT local (resuelto en el ADR 0005).
- Frontend: React + Vite + TypeScript (resuelto en el ADR 0006).
- Pipeline: GitHub Actions o GitLab CI (pendiente de ADR).
- SAST: Semgrep + Bandit. SCA: Trivy o Grype (pendiente de ADR).
- Exportación CSV: Apache Commons CSV.
- Firma PDF / hash: Apache PDFBox + Bouncy Castle.
- Despliegue: Docker + docker-compose.

## Consecuencias

- Las opciones de plataforma CI/CD y de SCA (Trivy vs. Grype) requieren ADR antes de implementarse.
- El stack queda alineado con `openspec/project.md`, sección 7.
