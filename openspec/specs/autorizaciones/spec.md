# Autorizaciones

## Purpose

Gestionar las autorizaciones firmadas que habilitan el análisis de un proyecto y sus ramas, con vigencia de 3 meses, renovación y revocación, y validar su cobertura antes de cada ejecución.

## Requirements

### Requirement: Registrar autorización

El sistema SHALL registrar una autorización con proyecto, desarrollador propietario, documento PDF firmado, hash SHA-256, fecha de autorización, fecha de vencimiento (fecha + 3 meses) y una lista no vacía de ramas. Si es la primera autorización del proyecto, el desarrollador queda registrado como propietario del proyecto.

#### Scenario: Registro válido

- **WHEN** el propietario envía un PDF firmado, el hash coincide y selecciona al menos una rama
- **THEN** el sistema crea la autorización en estado `ACTIVA`

#### Scenario: Documento faltante o alterado

- **WHEN** falta el PDF o el hash SHA-256 no coincide
- **THEN** el sistema rechaza el registro y no habilita ninguna rama

#### Scenario: Rama ya cubierta

- **WHEN** alguna rama ya está cubierta por otra autorización `ACTIVA`
- **THEN** el sistema rechaza el registro indicando la rama en conflicto

#### Scenario: Registro concurrente

- **WHEN** dos registros simultáneos incluyen la misma rama y ninguna autorización la cubre todavía
- **THEN** solo uno se crea `ACTIVA` y el otro se rechaza indicando la rama en conflicto

### Requirement: Renovar autorización

El sistema SHALL permitir renovar una autorización registrando una nueva autorización con nuevo PDF/hash y nuevo periodo de 3 meses; la anterior pasa a `RENOVADA`.

#### Scenario: Renovación

- **WHEN** el propietario registra una nueva autorización para las mismas ramas antes del vencimiento
- **THEN** la nueva queda `ACTIVA` y la anterior `RENOVADA`

### Requirement: Revocar autorización

El sistema SHALL permitir al propietario revocar una autorización `ACTIVA`; la autorización pasa a `REVOCADA` y deja de habilitar análisis.

#### Scenario: Revocación

- **WHEN** el propietario revoca una autorización
- **THEN** la autorización queda `REVOCADA` y las ejecuciones pasadas se conservan

### Requirement: Vigencia y cobertura

El sistema SHALL considerar una rama autorizada solo si existe una autorización `ACTIVA` cuya fecha de vencimiento no haya pasado y que incluya esa rama. Pueden coexistir varias autorizaciones `ACTIVA` en un proyecto si sus ramas no se solapan. Para un PR se requiere que estén autorizadas tanto la rama origen como la rama destino.

#### Scenario: Rama fuera de alcance

- **WHEN** un push afecta una rama no incluida, o un PR tiene una rama origen o destino no incluida, en ninguna autorización activa
- **THEN** el análisis no se ejecuta y se registra una ejecución `BLOQUEADA`

#### Scenario: Autorización vencida

- **WHEN** la fecha actual supera `fechaVencimiento`
- **THEN** la autorización se considera `VENCIDA`, deja de habilitar análisis y sus ramas quedan libres para una nueva autorización

### Requirement: Validación antes de ejecutar

El sistema SHALL validar la autorización antes de iniciar cualquier escaneo, tanto en ejecuciones automáticas como manuales.

#### Scenario: Intento bloqueado

- **WHEN** no hay autorización activa para la rama
- **THEN** se crea una ejecución `BLOQUEADA` con causa `SIN_AUTORIZACION`, sin escaneos, y se notifica al propietario

### Requirement: Integridad del documento

El sistema SHALL calcular el hash SHA-256 del PDF al registrarlo, almacenar el documento y su hash, y recalcular el hash al recuperar el documento; si el hash recalculado difiere del almacenado, el sistema SHALL rechazar la entrega.

#### Scenario: Hash inválido

- **WHEN** el hash calculado difiere del registrado
- **THEN** el sistema rechaza la autorización y registra el intento fallido

#### Scenario: Descarga verificada

- **WHEN** el propietario o un revisor descarga el PDF de una autorización
- **THEN** el sistema entrega el documento solo si el hash recalculado coincide con el almacenado

### Requirement: Acceso

El sistema SHALL permitir consultar autorizaciones y descargar su PDF al propietario del proyecto y a los revisores asignados. El revisor SHALL tener acceso de solo lectura; solo el propietario SHALL registrar, renovar o revocar.

#### Scenario: Revisor consulta

- **WHEN** un revisor asignado consulta el proyecto
- **THEN** puede ver el estado de las autorizaciones, sin poder revocarlas ni renovarlas

#### Scenario: Descarga autorizada

- **WHEN** el propietario o un revisor asignado solicita el PDF
- **THEN** el sistema entrega el documento verificado

#### Scenario: Acceso denegado

- **WHEN** un usuario autenticado que no es propietario ni revisor solicita una autorización o su PDF
- **THEN** el sistema responde prohibido

### Requirement: Interfaz de proyectos y autorizaciones

El frontend SHALL mostrar el listado de proyectos accesibles y, por proyecto, el listado de autorizaciones con estado, vigencia, ramas, hash y acciones disponibles según el rol.

#### Scenario: Listado de autorizaciones

- **WHEN** el propietario abre un proyecto
- **THEN** ve sus autorizaciones con estado, fecha de vencimiento, ramas y hash, y las acciones registrar, renovar y revocar

#### Scenario: Detalle de autorización

- **WHEN** el usuario abre una autorización
- **THEN** ve su ficha completa y puede descargar el PDF

#### Scenario: Vista de revisor

- **WHEN** un revisor asignado abre el listado o el detalle
- **THEN** ve la información y el PDF, pero no las acciones de registrar, renovar ni revocar

### Requirement: Interfaz de registro y mantenimiento

El frontend SHALL permitir registrar, renovar y revocar autorizaciones mediante formularios que validan PDF, hash SHA-256 y al menos una rama, muestran los errores del servidor y actualizan el listado tras cada operación.

#### Scenario: Registro desde la interfaz

- **WHEN** el propietario completa el formulario con PDF, hash y ramas válidas
- **THEN** la autorización aparece en estado `ACTIVA` en el listado

#### Scenario: Error de rama cubierta

- **WHEN** el servidor rechaza el registro porque una rama está cubierta
- **THEN** el formulario muestra la rama en conflicto y conserva los datos ingresados

#### Scenario: Revocación con confirmación

- **WHEN** el propietario confirma la revocación
- **THEN** la autorización pasa a `REVOCADA` y el listado refleja el nuevo estado
