# Spec Delta

## MODIFIED Requirements

### Requirement: Registrar autorización

El sistema SHALL registrar una autorización para un proyecto con propietario existente, usando el PDF firmado, el hash SHA-256 calculado por el servidor, la fecha UTC del servidor y una lista no vacía de ramas. La fecha de vencimiento SHALL ser la fecha de autorización más 3 meses calendario. El registro no SHALL modificar el propietario del proyecto.

#### Scenario: Registro válido

- **WHEN** el propietario envía un PDF firmado y al menos una rama
- **THEN** el sistema crea la autorización en estado `ACTIVA`, con la fecha UTC del día, vencimiento a 3 meses y el hash SHA-256 calculado

#### Scenario: Documento faltante o alterado

- **WHEN** falta el PDF o el documento no tiene una firma PDF válida
- **THEN** el sistema rechaza el registro y no habilita ninguna rama

#### Scenario: Fecha enviada por el cliente

- **WHEN** el cliente incluye una fecha distinta a la del servidor
- **THEN** el sistema registra la fecha UTC del día y no modifica la vigencia por ese dato

#### Scenario: Rama ya cubierta

- **WHEN** alguna rama ya está cubierta por otra autorización `ACTIVA`
- **THEN** el sistema rechaza el registro indicando la rama en conflicto

#### Scenario: Registro concurrente

- **WHEN** dos registros simultáneos incluyen la misma rama y ninguna autorización la cubre todavía
- **THEN** solo uno se crea `ACTIVA` y el otro se rechaza indicando la rama en conflicto

#### Scenario: Límites de ramas

- **WHEN** se envían cero ramas, más de 100 ramas o un nombre de rama de más de 255 caracteres
- **THEN** el sistema rechaza el registro con un error de validación

#### Scenario: Proyecto sin propietario

- **WHEN** se intenta registrar una autorización en un proyecto sin propietario
- **THEN** el sistema rechaza la operación porque el proyecto no existe en el flujo vigente

### Requirement: Renovar autorización

El sistema SHALL permitir renovar una autorización `ACTIVA` registrando una nueva autorización con nuevo PDF, hash calculado por el servidor, exactamente las mismas ramas y un nuevo periodo de 3 meses desde la fecha UTC del servidor; la anterior pasa a `RENOVADA`. Una autorización `VENCIDA` no SHALL renovarse.

#### Scenario: Renovación

- **WHEN** el propietario renueva una autorización `ACTIVA` con las mismas ramas y un nuevo PDF
- **THEN** la nueva queda `ACTIVA` con vencimiento a 3 meses y la anterior `RENOVADA`

#### Scenario: Ramas distintas en la renovación

- **WHEN** el propietario intenta renovar con un conjunto de ramas distinto al de la autorización renovada
- **THEN** el sistema rechaza la renovación y la autorización anterior permanece `ACTIVA`

#### Scenario: Renovación de una autorización vencida

- **WHEN** el propietario intenta renovar una autorización `VENCIDA`
- **THEN** el sistema rechaza la operación y exige registrar una autorización nueva

### Requirement: Vigencia y cobertura

El sistema SHALL considerar una rama autorizada solo si existe una autorización `ACTIVA` cuya fecha de vencimiento no haya pasado y que incluya exactamente esa rama, comparando el nombre de forma sensible a mayúsculas. Pueden coexistir varias autorizaciones `ACTIVA` si sus ramas no se solapan. Para un PR SHALL exigir que la rama origen y la rama destino estén autorizadas.

#### Scenario: Rama fuera de alcance

- **WHEN** un push afecta una rama no incluida, o un PR tiene una rama origen o destino no incluida, en ninguna autorización activa
- **THEN** el análisis no se ejecuta y se registra una ejecución `BLOQUEADA`

#### Scenario: Coincidencia exacta

- **WHEN** la rama evaluada difiere en mayúsculas o incluye un prefijo como `refs/heads/`
- **THEN** no se considera cubierta por la autorización que contiene el nombre exacto

#### Scenario: Autorización vencida

- **WHEN** la fecha actual supera `fechaVencimiento`
- **THEN** la autorización se considera `VENCIDA`, deja de habilitar análisis y sus ramas quedan libres para una nueva autorización

### Requirement: Validación antes de ejecutar

El sistema SHALL validar la autorización antes de iniciar cualquier escaneo, tanto en ejecuciones automáticas como manuales. Si no hay cobertura, SHALL registrar la ejecución `BLOQUEADA` y emitir el evento de dominio; la entrega de la notificación pertenece a la capacidad `notificaciones`.

#### Scenario: Intento bloqueado

- **WHEN** no hay autorización activa para la rama
- **THEN** se crea una ejecución `BLOQUEADA` con causa `SIN_AUTORIZACION`, sin escaneos, y se emite el evento para notificar al propietario

### Requirement: Integridad del documento

El sistema SHALL calcular el hash SHA-256 del PDF en el servidor al registrarlo o renovarlo, almacenar el documento y su hash, y recalcular el hash al recuperar el documento. Si el hash recalculado difiere del almacenado, SHALL rechazar la entrega. El cliente no SHALL enviar el hash.

#### Scenario: Descarga verificada

- **WHEN** el propietario o un revisor descarga el PDF de una autorización
- **THEN** el sistema entrega el documento solo si el hash recalculado coincide con el almacenado

#### Scenario: Hash inválido

- **WHEN** el hash recalculado al recuperar el documento difiere del hash almacenado
- **THEN** el sistema rechaza la entrega sin registrar un intento fallido

#### Scenario: Hash calculado por el servidor

- **WHEN** el propietario registra o renueva con un PDF y no envía un hash
- **THEN** el sistema calcula el SHA-256 y lo devuelve en la autorización

### Requirement: Acceso

El sistema SHALL permitir consultar autorizaciones y descargar su PDF al propietario del proyecto y a los revisores opcionales asignados. El revisor SHALL tener acceso de solo lectura; solo el propietario SHALL registrar, renovar o revocar. Un usuario autenticado ajeno al proyecto SHALL recibir prohibido.

#### Scenario: Revisor consulta

- **WHEN** un revisor asignado consulta el proyecto
- **THEN** puede ver el estado de las autorizaciones, sin poder revocarlas ni renovarlas

#### Scenario: Descarga autorizada

- **WHEN** el propietario o un revisor asignado solicita el PDF
- **THEN** el sistema entrega el documento verificado

#### Scenario: Propietario gestiona

- **WHEN** el propietario registra, renueva o revoca una autorización
- **THEN** el sistema permite la operación

#### Scenario: Acceso denegado

- **WHEN** un usuario autenticado que no es propietario ni revisor solicita una autorización o su PDF
- **THEN** el sistema responde prohibido

### Requirement: Interfaz de proyectos y autorizaciones

El frontend SHALL mostrar, para el proyecto seleccionado, el listado de autorizaciones con estado, fecha de vencimiento, ramas, hash calculado y acciones según el rol. El alta y edición de proyectos, y la gestión de revisores, se definen en la capacidad `proyectos`.

#### Scenario: Listado de autorizaciones

- **WHEN** el propietario abre un proyecto
- **THEN** ve sus autorizaciones con estado, fecha de vencimiento, ramas y hash calculado, y las acciones registrar, renovar y revocar

#### Scenario: Detalle de autorización

- **WHEN** el usuario abre una autorización
- **THEN** ve su ficha completa y puede descargar el PDF

#### Scenario: Vista de revisor

- **WHEN** un revisor asignado abre el listado o el detalle
- **THEN** ve la información y el PDF, pero no las acciones de registrar, renovar ni revocar

### Requirement: Interfaz de registro y mantenimiento

El frontend SHALL permitir registrar, renovar y revocar autorizaciones mediante formularios que validan el PDF y al menos una rama, muestran los errores del servidor y actualizan el listado tras cada operación. El formulario no SHALL pedir fecha ni hash; SHALL mostrar la fecha y el hash calculados por el servidor.

#### Scenario: Registro desde la interfaz

- **WHEN** el propietario completa el formulario con un PDF y ramas válidas
- **THEN** la autorización aparece en estado `ACTIVA` en el listado con la fecha y el hash calculados

#### Scenario: Renovación con ramas bloqueadas

- **WHEN** el propietario abre la renovación de una autorización
- **THEN** las ramas se muestran como solo lectura y se envían igualmente al servidor

#### Scenario: Error de rama cubierta

- **WHEN** el servidor rechaza el registro porque una rama está cubierta
- **THEN** el formulario muestra la rama en conflicto y conserva los datos ingresados

#### Scenario: Revocación con confirmación

- **WHEN** el propietario confirma la revocación
- **THEN** la autorización pasa a `REVOCADA` y el listado refleja el nuevo estado
