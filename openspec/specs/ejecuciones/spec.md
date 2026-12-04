# Ejecuciones

## Purpose

Registrar y ejecutar análisis SAST/SCA automáticos y manuales, con trazabilidad de commit, herramientas, tiempos, errores y estado, y permitir la comparación entre ambos tipos.

## Requirements

### Requirement: Disparo automático

El sistema SHALL iniciar una ejecución automática con `PUSH` a la rama principal o con `PR_ABIERTO`/`PR_ACTUALIZADO` cuando estén autorizadas tanto la rama origen como la rama destino. La rama principal es configurable (por defecto `main`).

#### Scenario: Push autorizado

- **WHEN** llega un push a la rama principal autorizada
- **THEN** se crea una ejecución automática con disparador `PUSH`, commit y rama

#### Scenario: PR autorizado

- **WHEN** se abre o actualiza un PR y tanto la rama origen como la rama destino están autorizadas
- **THEN** se crea una ejecución automática con disparador `PR_ABIERTO` o `PR_ACTUALIZADO`, commit, rama destino, rama origen e identificador del PR

#### Scenario: PR con rama no autorizada

- **WHEN** se abre o actualiza un PR y la rama origen o la rama destino no está autorizada
- **THEN** no se ejecutan los análisis y se registra una ejecución `BLOQUEADA` con causa `SIN_AUTORIZACION`

### Requirement: Ejecución manual

El sistema SHALL registrar una ejecución manual iniciada por un desarrollador con la misma estructura que una automática: commit, herramienta/versión/configuración, hora de inicio/fin, duración, estado, causa de error y hallazgos.

#### Scenario: Manual válida

- **WHEN** el desarrollador ejecuta la CLI sobre un commit autorizado
- **THEN** se registra una ejecución manual con ejecutor, escaneos y hallazgos

### Requirement: Verificación de autorización

El sistema SHALL verificar la autorización antes del primer escaneo. Para `PUSH` exige la rama pusheada; para PR exige la rama origen y la rama destino. Si no hay cobertura, la ejecución queda `BLOQUEADA`, sin escaneos, y se registra la causa.

#### Scenario: Bloqueo

- **WHEN** la rama aplicable no está autorizada o la autorización venció
- **THEN** la ejecución queda `BLOQUEADA` con causa `SIN_AUTORIZACION` y no se ejecutan SAST/SCA

### Requirement: Estados de ejecución

El sistema SHALL calcular el estado final así:

- `COMPLETADA`: todos los escaneos terminaron correctamente.
- `COMPLETADA_PARCIAL`: al menos un escaneo completó y al menos uno falló.
- `FALLIDA`: ningún escaneo completó, incluido el fallo antes del primer escaneo.
- `BLOQUEADA`: no se autorizó el análisis; no tiene escaneos.

#### Scenario: Parcial

- **WHEN** SAST completa y SCA falla
- **THEN** la ejecución queda `COMPLETADA_PARCIAL` y conserva los hallazgos del escaneo completado

#### Scenario: Falla antes de escanear

- **WHEN** no se puede obtener el código o inicializar las herramientas
- **THEN** la ejecución queda `FALLIDA` con 0 escaneos y causa

### Requirement: Escaneos

El sistema SHALL registrar por escaneo: herramienta, versión, archivo de configuración, hora de inicio/fin en UTC, duración en segundos, estado (`COMPLETADO`/`FALLIDO`) y causa de error si falla. Una ejecución puede tener 0..* escaneos.

#### Scenario: Escaneo fallido

- **WHEN** una herramienta falla
- **THEN** el escaneo queda `FALLIDO` con su causa y la ejecución se calcula según la regla de estados

### Requirement: Duración total

El sistema SHALL calcular `duracionTotal` como la diferencia entre el fin del último escaneo y el inicio del primer escaneo; si no hay escaneos, es 0.

#### Scenario: Cálculo

- **WHEN** una ejecución tiene escaneos con horas de inicio/fin
- **THEN** `duracionTotal` refleja el intervalo total, no la suma de escaneos paralelos

### Requirement: Comparación automática vs manual

El sistema SHALL comparar, para un mismo commit, una ejecución automática y una manual, mostrando el número de hallazgos `VULNERABILIDAD_CONFIRMADA` y la `duracionTotal`. Solo se comparan ejecuciones `COMPLETADA` o `COMPLETADA_PARCIAL`.

#### Scenario: Comparación

- **WHEN** el usuario selecciona un commit con ejecución automática y manual finalizadas
- **THEN** la app muestra ambas métricas y la diferencia

### Requirement: Trazabilidad

El sistema SHALL registrar commit, rama, disparador, identificador de PR (si aplica), herramienta/versión/configuración, tiempos, estado y causa de error de cada ejecución. La ejecución expone estos datos agregados de sus escaneos.

#### Scenario: Consulta

- **WHEN** el propietario o revisor consulta una ejecución
- **THEN** ve toda la trazabilidad registrada
