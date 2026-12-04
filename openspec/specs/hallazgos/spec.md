# Hallazgos

## Purpose

Almacenar los hallazgos producidos por SAST/SCA y permitir su clasificación por el propietario o un revisor, conservando la trazabilidad de la revisión.

## Requirements

### Requirement: Registrar hallazgo

El sistema SHALL guardar cada hallazgo asociado a un escaneo con herramienta, tipo (`SAST`/`SCA`), archivo (SAST) o componente y versión (SCA), severidad (`CRITICA`/`ALTA`/`MEDIA`/`BAJA`) e identificador CWE/CVE cuando aplique.

#### Scenario: Hallazgo SAST

- **WHEN** el normalizador recibe un hallazgo SAST
- **THEN** se guarda con archivo y severidad

#### Scenario: Hallazgo SCA

- **WHEN** el normalizador recibe un hallazgo SCA
- **THEN** se guarda con componente, versión y severidad

### Requirement: Clasificación

El sistema SHALL permitir clasificar un hallazgo solo como `VULNERABILIDAD_CONFIRMADA` o `FALSO_POSITIVO`, registrando revisor y fecha de revisión.

#### Scenario: Clasificación válida

- **WHEN** el propietario o un revisor asignado clasifica un hallazgo
- **THEN** se guardan clasificación, revisor y fecha de revisión; si clasifica el propietario, se registra como revisor

#### Scenario: Hallazgo no revisado

- **WHEN** un hallazgo aún no fue clasificado
- **THEN** clasificación, revisor y fecha de revisión son nulos

### Requirement: Revisor distinto del propietario

El sistema SHALL permitir que el revisor sea una persona distinta del propietario del proyecto. El propietario se deriva del proyecto y el revisor se registra al clasificar.

#### Scenario: Revisor externo

- **WHEN** un revisor asignado clasifica un hallazgo de un proyecto que no le pertenece
- **THEN** se registra como revisor sin cambiar el propietario

### Requirement: Asignación de revisores

El propietario SHALL poder asignar uno o más revisores a su proyecto; además del propietario, solo los revisores asignados pueden clasificar hallazgos de ese proyecto.

#### Scenario: Asignar revisor

- **WHEN** el propietario asigna un revisor al proyecto
- **THEN** el revisor obtiene acceso de lectura y clasificación sobre los hallazgos del proyecto

### Requirement: Acceso

El sistema SHALL permitir ver y clasificar hallazgos al propietario y a los revisores asignados al proyecto.

#### Scenario: Acceso de revisor

- **WHEN** un revisor asignado consulta los hallazgos
- **THEN** puede verlos y clasificarlos

### Requirement: Reclasificación

El sistema SHALL permitir reclasificar un hallazgo. Cada cambio agrega una `RevisionHallazgo` con clasificación, revisor y fecha; el hallazgo conserva la última revisión como clasificación vigente y mantiene el historial de modificaciones.

#### Scenario: Cambio de clasificación

- **WHEN** el revisor cambia un falso positivo a vulnerabilidad confirmada
- **THEN** se crea una nueva revisión, el hallazgo actualiza clasificación/revisor/fecha y las revisiones anteriores quedan consultables
