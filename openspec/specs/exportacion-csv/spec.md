# Exportación CSV

## Purpose

Exportar los hallazgos de una ejecución o commit a CSV para revisión y auditoría, incluyendo propietario, revisor, clasificación y fecha de revisión.

## Requirements

### Requirement: Exportación bajo demanda

El sistema SHALL generar el CSV solo cuando el usuario lo solicita; no se genera automáticamente al finalizar una ejecución.

#### Scenario: Exportar

- **WHEN** el propietario o revisor selecciona proyecto y commit
- **THEN** el sistema genera el CSV con los hallazgos disponibles

### Requirement: Contenido

El CSV SHALL incluir: id del hallazgo, herramienta, tipo, archivo o componente, versión del componente, severidad, CWE, CVE, clasificación, propietario, revisor, fecha de revisión y modalidad de la ejecución (automática/manual).

#### Scenario: Hallazgo no revisado

- **WHEN** un hallazgo no fue clasificado
- **THEN** las columnas de clasificación, revisor y fecha de revisión quedan vacías

### Requirement: Sin hallazgos

El sistema SHALL entregar un CSV solo con encabezados cuando no haya hallazgos.

#### Scenario: Commit sin hallazgos

- **WHEN** el commit no tiene hallazgos
- **THEN** el CSV contiene solo la fila de encabezados

### Requirement: Alcance

El sistema SHALL exportar hallazgos de ejecuciones `COMPLETADA` o `COMPLETADA_PARCIAL`; no exporta ejecuciones `FALLIDA` ni `BLOQUEADA`.

#### Scenario: Parcial

- **WHEN** la ejecución es `COMPLETADA_PARCIAL`
- **THEN** se exportan los hallazgos del escaneo completado

### Requirement: Clasificación en la app

El sistema SHALL usar la app como fuente de verdad de la clasificación; el CSV es un artefacto de salida y no se reimporta para clasificar.

#### Scenario: Revisión

- **WHEN** el revisor clasifica en la app y luego exporta
- **THEN** el CSV refleja la clasificación persistida
