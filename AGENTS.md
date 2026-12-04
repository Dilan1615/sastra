# AGENTS.md — SASTRA

Sistema de análisis de seguridad automatizado con SAST y SCA en pipelines CI/CD.
Stack: Java 21 + Spring Boot 3 + PostgreSQL (detalle en `openspec/project.md`, sección 7).

## Antes de hacer cualquier cosa

1. Lee `openspec/project.md` (problema, alcance, arquitectura, stack, dominio y restricciones).
2. Revisa `openspec/specs/` para ver los requisitos vigentes.
3. Los modelos de referencia (componentes, dominio y flujos) están en `docs/modelos/arquitectura.md` (Mermaid). Si tu propuesta los contradice, señálalo en lugar de ignorarlo.

## Flujo de trabajo: spec → código

- **No escribas código sin una change de OpenSpec aprobada** en `openspec/changes/`.
- Orden natural de las capacidades: `autorizaciones` → `ejecuciones` → `hallazgos` → `exportacion-csv` → `notificaciones`. Sin autorización no hay ejecución, y sin ejecución no hay hallazgos.
- Al terminar una change, archívala en `openspec/changes/archive/`.

## Estructura del repositorio

```
.agents/skills/   skills (context7-mcp, grill-me, grilling)
openspec/         requisitos (project.md, specs/, changes/)
docs/
  modelos/        modelo de arquitectura y dominio (arquitectura.md, Mermaid)
  decisiones/     ADRs (0001-stack.md, ...)
  ia/             prompts.md y verificacion.md (protocolo IAGen)
```

`apps/`, `pipeline/` e `infra/` se crean cuando se apruebe la primera change que los necesite. No los generes por adelantado.

## Skills

- `grill-me` / `grilling`: úsalas para interrogar decisiones abiertas (plataforma CI/CD, Trivy vs. Grype, JWT vs. OAuth2, frontend) antes de proponerlas.
- `context7-mcp`: úsala para consultar documentación actualizada de Spring, Flyway, PDFBox, Bouncy Castle, Semgrep y Trivy en lugar de asumir APIs de memoria.

## Reglas del dominio que no se negocian

- Sin autorización vigente (3 meses) sobre una rama autorizada, **no se ejecuta análisis**. El intento se registra como `BLOQUEADA`.
- Estados de ejecución: `COMPLETADA`, `COMPLETADA_PARCIAL`, `FALLIDA`, `BLOQUEADA`.
- Toda ejecución registra: commit, herramienta con versión y configuración, hora de inicio/fin, duración y causa del error si falla.
- Los hallazgos solo se clasifican como `VULNERABILIDAD_CONFIRMADA` o `FALSO_POSITIVO`, con revisor y fecha de revisión.
- Los análisis manuales usan la misma estructura que los automatizados.
- La autorización guarda el PDF firmado y su hash SHA-256.
- DAST, pruebas de penetración y corrección automática están **fuera de alcance**.

## Convenciones

- Idioma: español para specs, documentación y nombres del dominio (Desarrollador, Autorización, Ejecución, Escaneo, Hallazgo).
- Commits pequeños y descriptivos, uno por cambio lógico.
- No inventes requisitos: si algo no está en `project.md` ni en una spec, pregunta.

## Uso de IA (protocolo IAGen)

- La IA propone; el modelo final es responsabilidad del ingeniero.
- Registra en `docs/ia/prompts.md` los prompts relevantes y en `docs/ia/verificacion.md` los errores detectados y sus correcciones.