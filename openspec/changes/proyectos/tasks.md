# Tasks

## 0. Dependencia y preparación

- [x] 0.1 Confirmar que `proyectos` se implementa antes o junto con `autorizaciones-ajustes`, porque esta última elimina la asignación implícita de propietario; verificar el orden en el plan de despliegue.
- [x] 0.2 Revisar `V2__autorizaciones.sql`, `Proyecto`, `ProyectoRepository` y `AccesoProyectos` para enumerar los puntos que asumen `propietario` nulo o `DISPONIBLE`; anotarlos para actualizarlos en las tareas siguientes.
- [ ] 0.3 Respaldar la base de desarrollo y contar proyectos con y sin autorizaciones antes de escribir `V3__proyectos.sql`; verificar los conteos al terminar la migración.

## 1. Migración y persistencia

- [x] 1.1 Crear `V3__proyectos.sql` con el backfill de `propietario_id` desde la autorización más antigua de cada proyecto; verificar con un proyecto con dos autorizaciones que se elige la más antigua.
- [x] 1.2 Añadir el índice único de `url_repositorio` y abortar con un mensaje claro si existen duplicados; verificar que dos proyectos con la misma URL fallen en la base.
- [x] 1.3 Eliminar el proyecto demo sin autorizaciones y sin propietario, y aplicar `NOT NULL` a `propietario_id`; verificar que la migración falla si queda algún proyecto huérfano distinto del demo.
- [x] 1.4 Ajustar `Proyecto` (`propietario` obligatorio, sin cambios en la relación de revisores) y `ProyectoRepository` (`findAccesibles` sin `p.propietario is null`, `findByIdForUpdate` disponible); verificar con `./mvnw -q -DskipTests compile`.

## 2. Alta, edición y acceso

- [x] 2.1 Agregar `ProyectoRequest` con validación de nombre, URL y tecnología, y los métodos `crear` y `editar` en `ProyectoService`; verificar alta válida, URL duplicada y datos inválidos.
- [x] 2.2 Exponer `POST /api/proyectos` (`201`) y `PUT /api/proyectos/{id}` (`200`) en `ProyectoController`; verificar que solo el propietario pueda editar y que un revisor o ajeno reciba `403`.
- [x] 2.3 Quitar `DISPONIBLE` de `RolProyecto`, de `AccesoProyectos` y de la respuesta de proyecto; verificar que un proyecto sin propietario no sea accesible ni reclamable.
- [x] 2.4 Ajustar `DemoDataSeeder` para no crear proyectos sin propietario: solo con `app.seed-demo=true`, usando el primer `Desarrollador` activo como propietario o registrando un aviso si no existe.
- [x] 2.5 Añadir pruebas de integración de alta, edición, propiedad obligatoria, acceso del propietario, del revisor y del ajeno; verificar con `./mvnw test`.

## 3. Revisores

- [x] 3.1 Agregar `RevisorRequest`, `RevisorResponse` y `revisores` en `ProyectoResponse`; ampliar `findAccesibles` con `left join fetch p.revisores` para evitar N+1.
- [x] 3.2 Implementar `listarRevisores`, `asignarRevisor` (por correo exacto, cuenta activa, sin propietario ni duplicados) y `quitarRevisor` en `ProyectoService`, con bloqueo de la fila del proyecto.
- [x] 3.3 Exponer `GET`, `POST` y `DELETE /api/proyectos/{id}/revisores` en `ProyectoController` con los códigos `200/201/204/400/403/404`; el `409` de URL duplicada se cubre en el alta del proyecto. Verificar cada caso con MockMvc.
- [x] 3.4 Cubrir con pruebas asignación válida, duplicada, propietario como revisor, cuenta inactiva, correo inexistente, revisor y ajeno con `403`, quitar y quitar no asignado; verificar que el revisor vea el proyecto en solo lectura.
- [ ] 3.5 Retirar “Asignación de revisores” de `openspec/specs/hallazgos/spec.md` al archivar y confirmar que el delta de `proyectos` no duplica el requisito; verificar con `openspec validate proyectos --strict`.

## 4. Frontend

- [x] 4.1 Agregar `Revisor`, `ProyectoRequest` y los métodos `crearProyecto`, `editarProyecto`, `revisores`, `agregarRevisor` y `quitarRevisor` en `apps/web/src/api`; verificar con `npm run build`.
- [x] 4.2 Implementar en `ProyectosPage` el alta y la edición de proyectos para el propietario, con validación y errores del servidor; verificar que el listado refleje los datos actualizados.
- [x] 4.3 Agregar el panel secundario de revisores con conteo, alta por correo y baja con confirmación; verificar que el propietario vea las acciones y el revisor no.
- [x] 4.4 Quitar la etiqueta “Sin propietario” y ajustar `types.ts`/`RolProyecto`; verificar que la vista de un usuario ajeno no muestre proyectos.
- [x] 4.5 Añadir pruebas de frontend de alta, edición, panel de revisores y vista del revisor sin acciones; verificar con `npm test`.

## 5. Documentación y specs

- [x] 5.1 Crear `docs/decisiones/0007-proyectos.md` con propiedad, URL única, revisores y migración; verificar que enlace con la spec `proyectos`.
- [x] 5.2 Actualizar `docs/modelos/arquitectura.md` (propietario `1`, sin `DISPONIBLE`, relación `Proyecto → revisores` y flujo de acceso); verificar que los diagramas Mermaid son válidos.
- [x] 5.3 Actualizar `openspec/project.md` (propiedad desde el alta, URL única, revisores opcionales) y `README.md` (alta de proyectos y panel de revisores); verificar que los comandos documentados se ejecutan tal como están escritos.
- [x] 5.4 Actualizar `docs/ia/prompts.md` y `docs/ia/verificacion.md` con las decisiones de esta change y los errores detectados al implementarla.

## 6. Verificación de integración

- [x] 6.1 Ejecutar `./mvnw verify` en `apps/api` con PostgreSQL de Testcontainers y confirmar que pasan autenticación, proyectos y autorizaciones.
- [x] 6.2 Ejecutar `npm test` y `npm run build` en `apps/web` y confirmar los flujos de alta, edición, revisores y acceso de solo lectura.
- [x] 6.3 Ejecutar `openspec validate proyectos --strict` y `openspec validate --specs --strict`; confirmar que la change queda lista para implementar.
- [ ] 6.4 Levantar `docker compose up --build` y verificar manualmente: un usuario crea un proyecto y queda como propietario, una URL duplicada se rechaza, el propietario agrega y quita un revisor, y el revisor ve el proyecto sin acciones de gestión.

## Workflow follow-up

- Archivar la change cuando la implementación y las verificaciones estén completas.
- Al archivar, sincronizar `openspec/specs/proyectos/spec.md`, retirar el requisito de revisores de `openspec/specs/hallazgos/spec.md` y revisar que no queden referencias a `DISPONIBLE`.
