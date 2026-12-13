# Design

## Context

Ver `proposal.md` para la motivación. El repositorio solo contiene specs y documentación: no existe `apps/` ni código de aplicación. Las pantallas de autorizaciones existen como diseños Stitch (`.stitch/designs/`) y un prototipo navegable estático (`site/public/index.html`), con el sistema visual en `.stitch/DESIGN.md`. La spec vigente de `autorizaciones` ya está aprobada y valida; esta change la refina y añade `autenticacion` y el frontend.

Restricciones que condicionan el diseño:

- Stack fijado en `openspec/project.md`: Java 21, Spring Boot 3, PostgreSQL, Flyway, Docker.
- JWT vs OAuth2 y el frontend estaban abiertos (ADR 0001); este diseño los resuelve con ADR.
- El PDF firmado y su SHA-256 son obligatorios.
- Una rama no puede estar cubierta por más de una autorización `ACTIVA`.

## Goals / Non-Goals

**Goals:**

- API REST stateless con autenticación JWT y autorización por rol.
- Dominio de autorizaciones con invariantes de vigencia, cobertura por rama e historial de estados.
- SPA React que cubre login, registro, proyectos y el ciclo completo de autorizaciones.
- Estructura reproducible en local con `docker-compose`.

**Non-Goals:**

- Asignación de revisores desde la UI o la API: en esta change se cargan por seed/migración; su gestión será otra change.
- Validación criptográfica de la firma del PDF: solo se verifica el hash SHA-256. PDFBox/Bouncy Castle quedan para una change posterior.
- Notificaciones en la UI, ejecuciones, escaneos, hallazgos, CSV y pipeline.
- Variante móvil; los diseños son desktop.

## Decisions

### 1. Monorepo `apps/api` + `apps/web`

- `apps/api`: Maven, Java 21, Spring Boot 3, capas `domain`, `application`, `infrastructure`, `web`.
- `apps/web`: React + Vite + TypeScript, organizada por `api/`, `auth/`, `routes/`, `components/`, `pages/`, `styles/`.
- `docker-compose.yml` en la raíz con PostgreSQL, API y web (build de producción servido por nginx).
- **Alternativas**: Gradle (válido, pero Maven es el default de Spring Initializr y no aporta ventaja aquí); Thymeleaf (menos interacción y no reutiliza los diseños); repos separados (más fricción para un proyecto pequeño).

### 2. Autenticación local con JWT y refresh rotativo

- Registro con correo único y contraseña hasheada con BCrypt (coste 12).
- Login devuelve un access token de 15 minutos en el cuerpo y un refresh token de 7 días en cookie `HttpOnly`, `Secure`, `SameSite=Strict`.
- El refresh token se guarda hasheado en `refresh_token`, con rotación: cada renovación invalida el anterior.
- Logout revoca el refresh token y borra la cookie.
- Spring Security con `SecurityFilterChain` stateless, filtro JWT y `@PreAuthorize` para roles.
- **Alternativas**: OAuth2 con GitHub (menos control y requiere configurar una app externa; se pospone y queda documentado en ADR 0005); refresh en `localStorage` (más simple pero expuesto a XSS); sesión con cookie (requiere CSRF y complica la SPA). El access token en memoria + refresh en cookie reduce la exposición.
- **Consecuencia**: un access token robado sigue siendo válido hasta 15 minutos; es el trade-off de no consultar la BD en cada petición.

### 3. Modelo de datos

Migraciones Flyway separadas por capacidad:

- `V1__autenticacion.sql`: `desarrollador` (`id`, `nombre`, `correo` único, `password_hash`, `activo`, `creado_en`), `refresh_token` (`id`, `desarrollador_id`, `token_hash`, `expira_en`, `revocado`, `creado_en`).
- `V2__autorizaciones.sql`: `proyecto` (`id`, `nombre`, `url_repositorio`, `tecnologia`, `propietario_id`), `proyecto_revisor` (`proyecto_id`, `desarrollador_id`), `autorizacion` (`id`, `proyecto_id`, `desarrollador_id`, `fecha`, `fecha_vencimiento`, `estado`, `documento_pdf bytea`, `hash_sha256`, `creado_en`, `actualizado_en`), `autorizacion_rama` (`autorizacion_id`, `proyecto_id`, `rama`, `activa`).
- Índice único parcial `(proyecto_id, rama) WHERE activa` para la invariante de no solape.
- El propietario se asigna en la primera autorización si `proyecto.propietario_id` es nulo; si ya existe, solo él puede registrar.
- **Alternativas**: tabla `rama` con periodo de vigencia (más normalizada, pero el índice parcial resuelve lo mismo con menos joins); `documento_pdf` en filesystem o S3 (más eficiente para archivos grandes, pero añade respaldo y borrado; el tamaño máximo aquí es 10 MB).

### 4. Estados y vigencia

- `EstadoAutorizacion`: `ACTIVA`, `REVOCADA`, `VENCIDA`, `RENOVADA`.
- Transiciones: `ACTIVA → REVOCADA | RENOVADA | VENCIDA`. Los estados finales no vuelven a `ACTIVA`.
- Un job `@Scheduled` diario marca `VENCIDA` las `ACTIVA` con `fecha_vencimiento` anterior a hoy y desactiva sus ramas. Además, toda lectura y el verificador de cobertura evalúan la fecha, de modo que un retraso del job no habilita análisis.
- Renovar crea una autorización nueva y pasa la anterior a `RENOVADA` en la misma transacción.
- **Alternativas**: calcular `VENCIDA` solo al vuelo (menos escrituras, pero la UI y las notificaciones necesitan un estado visible); estado en una vista (complejidad sin beneficio).

### 5. Invariante de cobertura y concurrencia

- Registrar bloquea la fila del proyecto (`SELECT ... FOR UPDATE`) y valida solape dentro de la transacción; el índice único parcial es la última defensa.
- Un conflicto devuelve 409 con la rama en conflicto; un fallo de validación devuelve 400.
- **Alternativas**: validar solo en el servicio (carrera entre peticiones); constraint de exclusión por rango de fechas (correcto pero complicado con revocaciones que acortan la vigencia).

### 6. PDF y hash

- El servidor calcula el SHA-256 del archivo recibido al registrar; si el cliente envía un hash declarado, debe coincidir.
- Se valida tamaño máximo (10 MB), `Content-Type` y firma `%PDF`; se almacena en `bytea`.
- En la descarga se recalcula el hash y se compara con el almacenado; una discrepancia se rechaza y se registra en el log de auditoría.
- **Alternativas**: confiar en el hash del cliente (no verificable); guardar el archivo en disco (más simple para streaming, pero rompe la atomicidad con la BD).
- **ADR**: 0004 (almacenamiento del PDF en PostgreSQL y verificación SHA-256).

### 7. API REST

- `/api/auth/registro`, `/api/auth/login`, `/api/auth/refresh`, `/api/auth/logout`.
- `/api/usuarios/me`.
- `/api/proyectos`, `/api/proyectos/{id}/autorizaciones`, `/api/proyectos/{id}/autorizaciones/{autorizacionId}`, `/api/proyectos/{id}/autorizaciones/{autorizacionId}/renovar`, `/api/proyectos/{id}/autorizaciones/{autorizacionId}/revocar`, `/api/proyectos/{id}/autorizaciones/{autorizacionId}/documento`.
- El registro usa `multipart/form-data` (PDF + metadatos).
- Errores con `ProblemDetail` (RFC 7807): 400 validación, 401 sin token, 403 sin permiso, 404 no existe, 409 conflicto de rama, 413 archivo grande.
- **Alternativas**: endpoints anidados bajo proyecto (elegido, refleja la propiedad); endpoint plano `/api/autorizaciones` (más corto, pero pierde el contexto de proyecto).

### 8. Eventos de dominio

- `AutorizacionRegistrada`, `AutorizacionRenovada`, `AutorizacionRevocada`, `AutorizacionVencida` se publican con `ApplicationEventPublisher`.
- Esta change no implementa la UI de notificaciones; los eventos dejan el punto de extensión para la capability `notificaciones`.
- **Alternativas**: outbox transaccional (necesario si hubiera un broker; aquí es un monolito).

### 9. Frontend React

- React + Vite + TypeScript, React Router en modo data con `createBrowserRouter` y loaders/actions.
- Cliente API tipado con `fetch`; el access token vive en memoria y se recupera al recargar con `/api/auth/refresh` (cookie HttpOnly).
- Guardas de ruta con loader que redirige a `/login`; el rol se obtiene de `/api/usuarios/me`.
- Tokens visuales de `.stitch/DESIGN.md` en variables CSS; componentes propios (tabla, badge de estado, chips de rama, ficha de detalle, modal de confirmación).
- Rutas: `/login`, `/registro`, `/proyectos`, `/proyectos/:proyectoId/autorizaciones`, `/proyectos/:proyectoId/autorizaciones/nueva`, `/proyectos/:proyectoId/autorizaciones/:autorizacionId`, `/proyectos/:proyectoId/autorizaciones/:autorizacionId/renovar`.
- **Alternativas**: Tailwind con build (los diseños usan CDN, que no debe ir a producción; se pueden portar los tokens a CSS y evitar la dependencia); Vue (válido, pero el equipo ya tiene los diseños y el prototipo en HTML/CSS y React es la opción recomendada); Thymeleaf (no cubre la interacción requerida).
- **ADR**: 0006 (stack de frontend).

### 10. Pruebas

- Backend: JUnit 5 + MockMvc + Testcontainers PostgreSQL. Un test por escenario de las specs, más pruebas de constraint y concurrencia.
- Frontend: Vitest + React Testing Library + MSW para los flujos de login, listado, registro y revocación.
- Validación de specs con `openspec validate autorizaciones --strict`.

## Risks / Trade-offs

- **PDF en `bytea`**: la BD crece y los backups pesan más → límite de 10 MB, compresión no aplicada y monitoreo del tamaño; si el volumen crece, migrar a object storage.
- **Refresh token en cookie entre orígenes**: CORS con credenciales y `SameSite` pueden fallar en local → proxy de Vite hacia `/api` en desarrollo y nginx same-origin en producción.
- **Access token sin revocación inmediata**: ventana de 15 minutos → TTL corto y rotación estricta del refresh.
- **Job de vencimiento**: si no corre, la evaluación perezosa evita habilitar análisis, pero el estado visible puede retrasarse → job idempotente y prueba con reloj controlado.
- **Concurrencia de ramas**: una validación en servicio sin lock permitiría dos `ACTIVA` → lock + índice único parcial.
- **Alcance amplio (auth + frontend + autorizaciones)**: riesgo de una change demasiado grande → tasks por fases y commits por artefacto; la implementación se hará en el apply.
- **Revisores sin gestión**: se cargan por seed; la UI de asignación queda fuera → documentado como non-goal.
- **Solo hash, no firma**: no se valida la identidad del firmante → declarado fuera de alcance; el hash detecta alteración, no suplantación.

## Migration Plan

- Proyecto greenfield: no hay datos que migrar. Flyway crea el esquema en el primer arranque.
- Desarrollo: `docker compose up` levanta PostgreSQL, API y web; datos de ejemplo con un seed de desarrollo (un propietario, un revisor y un proyecto).
- Producción: build de la web y del jar, migraciones al desplegar. Rollback en desarrollo: recrear el volumen; en producción, restaurar el backup previo.
- La web se sirve same-origin detrás de nginx para evitar CORS con cookies.

## Open Questions

- Proveedor de identidad externo (OAuth2/GitHub) para una versión posterior; no cambia las specs ni las tasks actuales.
- Estrategia de asignación de revisores (invitación, panel del propietario o administración); se resolverá en una change propia.
- Límite definitivo de tamaño de PDF y política de retención; el valor inicial de 10 MB es configurable.
