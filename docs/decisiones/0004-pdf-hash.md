# ADR 0004 — PDF firmado y hash SHA-256 en PostgreSQL

- **Estado:** Aceptada, con ajustes propuestos en el ADR 0008
- **Fecha:** 2026-12-13
- **Actualización:** el cliente deja de enviar el hash; el servidor lo calcula al registrar o renovar (ADR 0008, change `autorizaciones-ajustes`).

## Contexto

La autorización firmada es la evidencia que habilita el análisis de un proyecto. Se debe conservar el documento original, demostrar que no fue alterado y servir desde la API a propietarios y revisores. El alcance del proyecto no incluye un almacenamiento de objetos externo.

## Decisión

- El PDF firmado se almacena en la columna `autorizacion.documento_pdf` de tipo `bytea` en PostgreSQL.
- Al registrar se calcula `SHA-256` del contenido y se guarda en `hash_sha256` (hex, 64 caracteres).
- Si el cliente declara un hash, el servidor lo compara con el calculado y rechaza la operación cuando no coincide.
- Se exige firma `%PDF-` y `Content-Type` `application/pdf` o `application/octet-stream`; el tamaño máximo es configurable (`app.pdf.max-bytes`, 10 MB por defecto).
- Al descargar se recalcula el hash del contenido almacenado; si difiere del guardado, se responde `500` y no se entrega el archivo.
- La base de datos es la fuente de verdad del documento y del hash; no hay copia en sistema de archivos.

## Alternativas descartadas

- **Sistema de archivos o volumen:** requiere respaldo y sincronización aparte, y complica las pruebas y el compose.
- **Almacenamiento de objetos (S3/MinIO):** añade infraestructura fuera del alcance de esta change; el hash y la verificación serían iguales.
- **Solo hash sin documento:** impide auditar la autorización firmada.

## Consecuencias

- El respaldo de PostgreSQL incluye los documentos; el tamaño de la base crece con cada autorización (máximo 10 MB por PDF).
- La descarga consume memoria del servidor para recalcular el hash; aceptable con el límite de tamaño.
- Si el documento se altera en la base, la verificación lo detecta y la entrega falla en lugar de servir evidencia corrupta.
- El índice único parcial `(proyecto_id, rama) WHERE activa` garantiza en la base que una rama no esté cubierta por dos autorizaciones activas.
