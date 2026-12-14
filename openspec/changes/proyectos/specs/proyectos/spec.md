# Spec Delta

## Purpose

Gestionar el alta y edición de proyectos, fijar al propietario desde su creación y administrar el acceso del propietario y de revisores opcionales.

## ADDED Requirements

### Requirement: Crear proyecto

El sistema SHALL permitir a un Desarrollador autenticado crear un proyecto con nombre, URL de repositorio y tecnología. El creador SHALL quedar registrado como propietario. La URL de repositorio SHALL ser única a nivel global.

#### Scenario: Alta válida

- **WHEN** un Desarrollador autenticado envía nombre, URL de repositorio y tecnología válidos
- **THEN** el sistema crea el proyecto y lo asocia al creador como propietario

#### Scenario: URL duplicada

- **WHEN** la URL de repositorio ya pertenece a otro proyecto
- **THEN** el sistema rechaza el alta e indica el conflicto

#### Scenario: Datos inválidos

- **WHEN** falta el nombre, la URL o la tecnología, o la URL no tiene un formato válido
- **THEN** el sistema rechaza el alta con un error de validación

#### Scenario: Sin sesión

- **WHEN** una petición de alta no incluye un token válido
- **THEN** el sistema responde no autorizado

### Requirement: Editar proyecto

El sistema SHALL permitir al propietario editar el nombre, la URL de repositorio y la tecnología de su proyecto. Ningún otro usuario SHALL poder editar el proyecto.

#### Scenario: Edición del propietario

- **WHEN** el propietario envía cambios válidos
- **THEN** el sistema actualiza el proyecto y conserva la propiedad

#### Scenario: Revisor intenta editar

- **WHEN** un revisor asignado intenta editar el proyecto
- **THEN** el sistema responde prohibido

#### Scenario: Usuario ajeno intenta editar

- **WHEN** un usuario autenticado que no es propietario ni revisor intenta editar el proyecto
- **THEN** el sistema responde prohibido

### Requirement: Propiedad obligatoria

Todo proyecto SHALL tener exactamente un propietario desde su creación. El propietario SHALL ser el Desarrollador que creó el proyecto y no SHALL cambiar por el registro de autorizaciones.

#### Scenario: Proyecto creado con propietario

- **WHEN** se crea un proyecto
- **THEN** queda asociado al Desarrollador creador como su único propietario

#### Scenario: Registro de autorización no cambia al propietario

- **WHEN** el propietario registra una autorización
- **THEN** la autorización se asocia al propietario existente sin modificarlo

### Requirement: Acceso al proyecto

El sistema SHALL dar acceso total al propietario y acceso de lectura a los revisores opcionales asignados. Cualquier otro usuario autenticado SHALL recibir prohibido.

#### Scenario: Acceso del propietario

- **WHEN** el propietario consulta su proyecto
- **THEN** el sistema le permite verlo, editarlo y gestionar sus autorizaciones y revisores

#### Scenario: Acceso del revisor

- **WHEN** un revisor asignado consulta el proyecto
- **THEN** el sistema le permite verlo y consultar sus autorizaciones y hallazgos, sin editar ni gestionar

#### Scenario: Acceso de un usuario ajeno

- **WHEN** un usuario autenticado que no es propietario ni revisor consulta el proyecto
- **THEN** el sistema responde prohibido

### Requirement: Gestión opcional de revisores

El propietario SHALL poder asignar revisores opcionales por el correo exacto de una cuenta activa y quitarlos. El propietario es el revisor principal y no SHALL asignarse a sí mismo. La gestión de revisores es secundaria y solo el propietario SHALL realizarla.

#### Scenario: Asignación válida

- **WHEN** el propietario indica el correo de una cuenta activa que no es el propietario ni un revisor ya asignado
- **THEN** el sistema registra al Desarrollador como revisor del proyecto y lo devuelve en la lista de revisores

#### Scenario: Correo inexistente

- **WHEN** el propietario indica un correo que no pertenece a ninguna cuenta
- **THEN** el sistema rechaza la asignación con un error que indica que la cuenta no existe

#### Scenario: Cuenta inactiva

- **WHEN** el propietario indica el correo de una cuenta desactivada
- **THEN** el sistema rechaza la asignación sin habilitar acceso al proyecto

#### Scenario: Propietario como revisor

- **WHEN** el propietario intenta asignarse a sí mismo como revisor
- **THEN** el sistema rechaza la operación porque el propietario ya tiene acceso total

#### Scenario: Asignación duplicada

- **WHEN** el propietario indica el correo de un Desarrollador que ya es revisor del proyecto
- **THEN** el sistema no crea una asignación nueva y mantiene una sola

#### Scenario: Revisor intenta gestionar revisores

- **WHEN** un revisor asignado intenta asignar o quitar un revisor
- **THEN** el sistema responde prohibido

#### Scenario: Usuario ajeno intenta gestionar revisores

- **WHEN** un usuario autenticado que no es propietario ni revisor intenta asignar o quitar un revisor
- **THEN** el sistema responde prohibido

#### Scenario: Quitar revisor

- **WHEN** el propietario quita a un revisor asignado
- **THEN** el sistema elimina la asignación y el revisor deja de ver el proyecto

#### Scenario: Quitar revisor no asignado

- **WHEN** el propietario intenta quitar a un Desarrollador que no es revisor del proyecto
- **THEN** el sistema responde que la asignación no existe

### Requirement: Interfaz de proyectos

El frontend SHALL listar los proyectos accesibles y permitir al propietario crear y editar proyectos. El panel de revisores SHALL ser secundario y visible solo para el propietario; el revisor SHALL ver la lista sin acciones de gestión.

#### Scenario: Alta desde la interfaz

- **WHEN** un Desarrollador autenticado completa el formulario de alta
- **THEN** el proyecto aparece en su listado como propietario

#### Scenario: Edición desde la interfaz

- **WHEN** el propietario edita un proyecto desde su ficha
- **THEN** el listado refleja los datos actualizados

#### Scenario: Panel de revisores del propietario

- **WHEN** el propietario abre el panel secundario de revisores
- **THEN** puede ver, agregar por correo y quitar revisores con confirmación

#### Scenario: Revisor sin acciones

- **WHEN** un revisor asignado abre la ficha del proyecto
- **THEN** ve los revisores pero no las acciones de edición, alta ni baja
