# Spec Delta

## Purpose

Permitir que los desarrolladores creen una cuenta, inicien y cierren sesión, y accedan a la aplicación según su rol de propietario o revisor.

## ADDED Requirements

### Requirement: Registro de cuenta

El sistema SHALL permitir crear una cuenta de Desarrollador con nombre, correo único y contraseña que cumpla la política de seguridad configurada. La contraseña SHALL almacenarse con hash y nunca en texto plano.

#### Scenario: Registro válido

- **WHEN** una persona envía nombre, correo no registrado y una contraseña válida
- **THEN** el sistema crea la cuenta y permite iniciar sesión

#### Scenario: Correo duplicado

- **WHEN** el correo enviado ya pertenece a una cuenta
- **THEN** el sistema rechaza el registro e indica el conflicto

#### Scenario: Contraseña débil

- **WHEN** la contraseña no cumple la política configurada
- **THEN** el sistema rechaza el registro con un mensaje que explica el requisito incumplido

### Requirement: Inicio de sesión

El sistema SHALL autenticar a un Desarrollador con correo y contraseña y SHALL devolver un token de acceso y un token de renovación solo si las credenciales son válidas.

#### Scenario: Credenciales válidas

- **WHEN** el usuario envía correo y contraseña correctos
- **THEN** el sistema devuelve los tokens y el perfil del usuario con su rol

#### Scenario: Credenciales inválidas

- **WHEN** el correo no existe o la contraseña no coincide
- **THEN** el sistema rechaza el acceso sin revelar cuál dato falló

#### Scenario: Cuenta desactivada

- **WHEN** el usuario está desactivado
- **THEN** el sistema rechaza el acceso aunque la contraseña sea correcta

### Requirement: Sesión con JWT

El sistema SHALL emitir un token de acceso de vida corta y un token de renovación de vida más larga. La renovación SHALL emitir un nuevo par de tokens e invalidar el token de renovación usado.

#### Scenario: Renovación válida

- **WHEN** el cliente presenta un token de renovación vigente y no revocado
- **THEN** el sistema devuelve un nuevo token de acceso y un nuevo token de renovación

#### Scenario: Token vencido o revocado

- **WHEN** el token de acceso o el de renovación está vencido, revocado o es inválido
- **THEN** el sistema responde no autorizado y el cliente debe volver a iniciar sesión

### Requirement: Cierre de sesión

El sistema SHALL permitir cerrar la sesión revocando el token de renovación del usuario autenticado.

#### Scenario: Cierre de sesión

- **WHEN** el usuario autenticado cierra sesión
- **THEN** el token de renovación queda revocado y no puede volver a usarse

### Requirement: Acceso autenticado

El sistema SHALL exigir un token de acceso válido para toda la API de gestión y SHALL autorizar cada operación según el rol del usuario sobre el proyecto.

#### Scenario: Sin token

- **WHEN** una petición a la API de gestión no incluye token
- **THEN** el sistema responde no autorizado

#### Scenario: Token de otro usuario

- **WHEN** el token es válido pero el usuario no es propietario ni revisor del proyecto
- **THEN** el sistema responde prohibido

### Requirement: Interfaz de acceso

El frontend SHALL ofrecer pantallas de inicio de sesión y registro, mostrar los errores de validación y redirigir a la vista de proyectos tras autenticarse.

#### Scenario: Inicio desde la interfaz

- **WHEN** el usuario envía credenciales válidas en la pantalla de inicio de sesión
- **THEN** la aplicación lo redirige a la vista de proyectos y conserva la sesión

#### Scenario: Error de credenciales en la interfaz

- **WHEN** el usuario envía credenciales inválidas
- **THEN** la pantalla muestra un mensaje de error y permite reintentar sin perder el correo ingresado

#### Scenario: Acceso sin sesión

- **WHEN** un visitante sin sesión abre una ruta protegida
- **THEN** la aplicación lo redirige a la pantalla de inicio de sesión
