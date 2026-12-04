# Notificaciones

## Purpose

Notificar al propietario y a los revisores, dentro de la app, los eventos relevantes de ejecuciones y autorizaciones.

## Requirements

### Requirement: Eventos

El sistema SHALL generar notificaciones para: ejecución `COMPLETADA`, `COMPLETADA_PARCIAL`, `FALLIDA`, `BLOQUEADA`, autorización por vencer y autorización vencida/revocada.

#### Scenario: Ejecución parcial

- **WHEN** una ejecución termina `COMPLETADA_PARCIAL`
- **THEN** se notifica al propietario y a los revisores asignados

### Requirement: Destinatarios

El sistema SHALL enviar cada notificación al propietario del proyecto y a los revisores asignados, solo si tienen cuenta autenticada.

#### Scenario: Revisor

- **WHEN** un revisor está asignado al proyecto
- **THEN** recibe las notificaciones del proyecto

### Requirement: Autorización por vencer

El sistema SHALL notificar 7 días antes de `fechaVencimiento` de una autorización `ACTIVA` (valor configurable).

#### Scenario: Aviso

- **WHEN** faltan 7 días o menos para el vencimiento
- **THEN** se genera una notificación `AUTORIZACION_POR_VENCER`

### Requirement: Estado de lectura

El sistema SHALL registrar notificaciones como leídas/no leídas por usuario.

#### Scenario: Marcar leída

- **WHEN** el usuario abre una notificación
- **THEN** queda marcada como leída

### Requirement: Canal

El sistema SHALL entregar las notificaciones dentro de la aplicación; el mecanismo de actualización (polling o WebSocket) se decide en un ADR.

#### Scenario: Consulta

- **WHEN** el usuario abre la app
- **THEN** ve sus notificaciones no leídas
