# Tasks

## 1. Bootstrap del monorepo

- [x] 1.1 Crear `apps/api` con Maven, Java 21 y Spring Boot 3 (web, validation, data-jpa, security, flyway, postgresql, testcontainers); verificar que `./mvnw -q -DskipTests package` termina sin errores.
- [x] 1.2 Crear `apps/web` con Vite, React y TypeScript; verificar que `npm ci && npm run build` genera `dist/`.
- [x] 1.3 Añadir `docker-compose.yml` con PostgreSQL, API y web, y un `.env.example`; verificar que `docker compose config` es válido y que `docker compose up -d postgres` deja la base saludable.
- [x] 1.4 Reescribir `README.md` con los comandos de arranque y pruebas; verificar que cada comando documentado se ejecuta tal como está escrito.

## 2. Autenticación backend

- [x] 2.1 Crear la migración Flyway `V1__autenticacion.sql` y las entidades/repositorios `Desarrollador` y `RefreshToken`; verificar con un test Testcontainers que el esquema arranca y que el correo es único.
- [x] 2.2 Implementar registro con BCrypt y validación; verificar los escenarios de registro válido, correo duplicado y contraseña débil con tests de servicio.
- [x] 2.3 Implementar login, refresh rotativo y logout con refresh token hasheado; verificar credenciales válidas, inválidas, cuenta desactivada, renovación y revocación con tests.
- [x] 2.4 Configurar `SecurityFilterChain` stateless, filtro JWT y respuestas `ProblemDetail` 401/403; verificar con MockMvc que una ruta protegida sin token y con token de otro usuario falla como indica la spec.
- [x] 2.5 Escribir el ADR 0005 (JWT local vs OAuth2, hashing y vigencias), actualizar `openspec/config.yaml` con la capability `autenticacion` y registrar prompt/verificación en `docs/ia/`; verificar que el ADR existe y que `openspec validate --specs` sigue pasando.

## 3. Autorizaciones: dominio y persistencia

- [x] 3.1 Crear la migración `V2__autorizaciones.sql` con `proyecto`, `proyecto_revisor`, `autorizacion` y `autorizacion_rama`, incluido el índice único parcial `(proyecto_id, rama) WHERE activa`; verificar con Testcontainers que dos ramas activas iguales violan el constraint.
- [x] 3.2 Implementar el registro de autorización con asignación de propietario, PDF/hash, ramas y bloqueo transaccional del proyecto; verificar los escenarios de registro válido, documento faltante/alterado, rama cubierta y registro concurrente.
- [x] 3.3 Implementar renovación y revocación con la máquina de estados `ACTIVA → REVOCADA | RENOVADA | VENCIDA`; verificar que los estados finales no vuelven a `ACTIVA` y que las ejecuciones pasadas no se tocan.
- [x] 3.4 Implementar el job de vencimiento, la evaluación perezosa y la consulta de cobertura por rama (incluido PR con rama origen y destino); verificar con reloj controlado que una autorización vencida no habilita análisis y libera sus ramas.
- [x] 3.5 Actualizar `docs/modelos/arquitectura.md` (campos de `Desarrollador`, `proyecto_revisor`, `documentoPdf`, estados y transiciones), escribir el ADR 0004 (PDF en PostgreSQL y SHA-256) y registrar la verificación en `docs/ia/`; verificar que los diagramas Mermaid son válidos y coherentes con el modelo.

## 4. API REST de autorizaciones

- [x] 4.1 Implementar controladores y DTOs para listar, consultar, registrar, renovar y revocar; verificar cada operación con MockMvc y códigos 200/201/400/404/409.
- [x] 4.2 Implementar la carga multipart del PDF (tamaño, tipo y firma `%PDF`), el cálculo del hash en servidor y la descarga con re-verificación; verificar los tests de documento alterado y descarga verificada.
- [x] 4.3 Aplicar el control de acceso de propietario y revisor, incluido el modo solo lectura del revisor; verificar 403 para ajenos y que el revisor no puede renovar ni revocar.
- [x] 4.4 Publicar los eventos `AutorizacionRegistrada`, `AutorizacionRenovada`, `AutorizacionRevocada` y `AutorizacionVencida`; verificar con un listener de prueba que se emiten en cada transición.

## 5. Frontend: base y autenticación

- [x] 5.1 Montar el shell de la SPA, las rutas de React Router y los tokens visuales de `.stitch/DESIGN.md` en CSS; verificar que `npm run build` pasa y que el shell renderiza las rutas sin errores de consola.
- [x] 5.2 Implementar el cliente API tipado, el contexto de sesión con access token en memoria y refresh con cookie, y las guardas de ruta; verificar con MSW la recuperación de sesión al recargar y la redirección a `/login`.
- [x] 5.3 Implementar las pantallas de login y registro con validación, errores y redirección a proyectos; verificar con React Testing Library los escenarios de éxito, credenciales inválidas y correo duplicado.
- [x] 5.4 Escribir el ADR 0006 (React + Vite frente a Vue y Thymeleaf), actualizar `openspec/config.yaml` con el frontend resuelto y registrar prompt/verificación en `docs/ia/`; verificar que el ADR y el contexto actualizado son coherentes.

## 6. Frontend: autorizaciones

- [x] 6.1 Implementar el listado de proyectos y el listado de autorizaciones con estado, vigencia, ramas y hash; verificar los escenarios de listado y vista de revisor con tests de componente.
- [x] 6.2 Implementar el detalle de autorización y la descarga del PDF; verificar que el detalle muestra la ficha completa y que la descarga usa el endpoint verificado.
- [x] 6.3 Implementar el formulario de registro con PDF, hash y ramas, incluido el error de rama cubierta y la actualización del listado; verificar los escenarios de registro y de conflicto con MSW.
- [x] 6.4 Implementar renovación y revocación con confirmación y actualización del estado; verificar el escenario de revocación con confirmación.
- [x] 6.5 Ocultar o deshabilitar las acciones de registrar, renovar y revocar para el revisor; verificar que la vista de revisor no expone esas acciones.

## 7. Integración y verificación final

- [x] 7.1 Ejecutar el flujo completo con `docker compose up`: registrarse, iniciar sesión, registrar una autorización con PDF y consultarla; verificar el resultado observable en la web y en la base.
- [x] 7.2 Ejecutar `./mvnw verify`, `npm test` y `npm run build`; verificar que las tres suites terminan en verde.
- [x] 7.3 Ejecutar `openspec validate autorizaciones --strict` y `openspec validate --specs`; verificar que no hay errores ni advertencias.
- [x] 7.4 Revisar que `docs/ia/prompts.md` y `docs/ia/verificacion.md` registran los prompts y errores de esta change; verificar que las entradas corresponden a las tareas ejecutadas.

## Workflow follow-up

- Archivar la change en `openspec/changes/archive/` cuando el apply y la revisión estén completos.
- Verificar que el archivo crea `openspec/specs/autenticacion/spec.md` y actualiza `openspec/specs/autorizaciones/spec.md` sin duplicar requisitos.
