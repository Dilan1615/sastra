# Tasks

## 0. Dependencia y preparación

- [x] 0.1 Confirmar que `proyectos` está implementada o se aplica en la misma entrega: `V3__proyectos.sql` debe dejar el propietario obligatorio y migrado antes de quitar la asignación implícita; verificar con un proyecto existente que ya tiene propietario.
- [x] 0.2 Revisar `openspec/specs/autorizaciones/spec.md` y `docs/modelos/arquitectura.md` para identificar las frases que aún describen fecha del cliente, hash declarado, `DISPONIBLE` y asignación de propietario; anotarlas para actualizarlas al archivar.

## 1. Fecha y vencimiento en el servidor

- [x] 1.1 Quitar `fecha` de `DatosAutorizacion` y de los métodos `registrar` y `renovar` de `AutorizacionController`; verificar con `./mvnw -q -DskipTests compile` y con una petición multipart que solo envíe `pdf` y `ramas`.
- [x] 1.2 Usar `LocalDate.now(clock)` en `AutorizacionService.registrar` y `renovar`, calcular `plusMonths(3)` y eliminar cualquier uso de la fecha recibida; verificar con reloj fijo que el vencimiento es exactamente tres meses calendario.
- [x] 1.3 Agregar una prueba de integración que envíe una `fecha` distinta y confirme que el servidor guarda la fecha UTC del día y no altera la vigencia; verificar con `./mvnw test -Dtest=AutorizacionesIntegrationTest`.
- [x] 1.4 Quitar el campo de fecha del frontend (`FormularioAutorizacion`) y mostrar la fecha calculada en el detalle y el listado; verificar con `npm test` y `npm run build`.

## 2. Renovación con las mismas ramas

- [x] 2.1 Normalizar las ramas de la autorización renovada y compararlas como conjuntos antes de cambiar el estado de la anterior; verificar que un conjunto distinto devuelva `400` y que la anterior siga `ACTIVA`.
- [x] 2.2 Rechazar la renovación de una autorización que no esté `ACTIVA`, con `409`, sin crear una autorización nueva; verificar los casos `VENCIDA`, `REVOCADA` y `RENOVADA`.
- [x] 2.3 Añadir pruebas de integración de renovación con las mismas ramas, con ramas distintas, con ramas repetidas y con autorización vencida; verificar con `./mvnw test -Dtest=AutorizacionesIntegrationTest`.
- [x] 2.4 Marcar las ramas como solo lectura en la renovación del frontend y enviarlas igualmente en el `FormData`; verificar que el registro siga permitiendo editarlas.

## 3. Hash calculado por el servidor

- [x] 3.1 Quitar `hashSha256` (o `hashDeclarado`) de `DatosAutorizacion`, del controlador y de la validación de `verificarDocumento`; conservar el cálculo de `Pdf.sha256Hex` y el almacenamiento del hash.
- [x] 3.2 Verificar que `AutorizacionResponse` siga exponiendo el hash calculado y que la descarga recalculado rechace la entrega cuando difiera; cubrir con una prueba que altere el `bytea` almacenado.
- [x] 3.3 Quitar el campo de hash del formulario y mostrar el valor calculado en el detalle y el listado; verificar con `npm test` y `npm run build`.

## 4. Propietario y acceso sin `DISPONIBLE`

- [x] 4.1 Eliminar la asignación `proyecto.setPropietario(usuario)` de `AutorizacionService.registrar`; verificar que registrar sobre un proyecto con propietario no lo modifique.
- [x] 4.2 Quitar `DISPONIBLE` de `RolProyecto`, la rama `p.propietario is null` de `ProyectoRepository.findAccesibles` y el caso correspondiente de `AccesoProyectos`; verificar que un proyecto sin propietario no sea accesible ni reclamable.
- [x] 4.3 Ajustar `ProyectoResponse` y el frontend para no mostrar “Sin propietario”; verificar que el propietario vea las acciones y el revisor solo lectura.
- [x] 4.4 Actualizar las pruebas de acceso: propietario gestiona, revisor consulta y descarga sin gestionar, usuario ajeno recibe `403`; verificar con `./mvnw test`.

## 5. Integridad y notificaciones

- [x] 5.1 Quitar de la spec y de los mensajes cualquier promesa de registrar intentos fallidos; dejar solo el log de la aplicación; verificar que `openspec validate autorizaciones-ajustes --strict` siga pasando.
- [x] 5.2 Confirmar que `autorizaciones` solo publica sus cuatro eventos y que el evento de ejecución `BLOQUEADA` queda para `ejecuciones`; verificar con el listener de prueba existente.
- [x] 5.3 Registrar en `docs/ia/verificacion.md` el hueco de auditoría persistente y la delegación de notificaciones como decisiones conscientes.

## 6. Documentación y specs

- [x] 6.1 Crear `docs/decisiones/0008-autorizaciones-servidor.md` con las decisiones de fecha, ramas, hash y acceso; verificar que enlace con los ADR 0002 y 0004.
- [x] 6.2 Actualizar los ADR 0002 y 0004 para señalar que la fecha y el hash pasan a ser responsabilidad del servidor; verificar que no contradigan el ADR 0008.
- [x] 6.3 Actualizar `docs/modelos/arquitectura.md` (propietario obligatorio, sin `DISPONIBLE`, fecha/hash del servidor) y `README.md` (comportamiento y comandos); verificar que los diagramas Mermaid siguen siendo válidos.
- [x] 6.4 Actualizar `docs/ia/prompts.md` con el prompt y las decisiones de esta change; verificar que la entrada describa el alcance real.

## 7. Verificación de integración

- [x] 7.1 Ejecutar `./mvnw verify` en `apps/api` con PostgreSQL de Testcontainers y confirmar que pasan autenticación, autorizaciones y proyectos.
- [x] 7.2 Ejecutar `npm test` y `npm run build` en `apps/web` y confirmar los flujos de registro, renovación, revocación y vista de revisor.
- [x] 7.3 Ejecutar `openspec validate autorizaciones-ajustes --strict` y `openspec validate --specs --strict`; confirmar que la change queda lista para implementar.
- [ ] 7.4 Levantar `docker compose up --build` y verificar manualmente: no se piden fecha ni hash, la renovación con otras ramas se rechaza, el hash calculado se muestra y un usuario ajeno recibe `403`.

## Workflow follow-up

- Archivar la change cuando `proyectos` y esta implementación estén completas y verificadas.
- Al archivar, sincronizar `openspec/specs/autorizaciones/spec.md` y revisar que no queden referencias a `DISPONIBLE`, hash declarado o fecha del cliente.
