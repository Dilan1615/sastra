# Spec Delta

## REMOVED Requirements

### Requirement: Asignación de revisores

El propietario SHALL poder asignar uno o más revisores a su proyecto; además del propietario, solo los revisores asignados pueden clasificar hallazgos de ese proyecto.

#### Scenario: Asignar revisor

- **WHEN** el propietario asigna un revisor al proyecto
- **THEN** el revisor obtiene acceso de lectura y clasificación sobre los hallazgos del proyecto

**Reason**: La asignación de revisores es una regla de acceso por proyecto y no una regla de hallazgos. Mantenerla en dos capacidades duplicaba el requisito y permitía que divergieran.

**Migration**: La asignación y remoción de revisores se define ahora en la spec `proyectos`; el acceso de lectura y clasificación de hallazgos para revisores asignados se conserva en los requisitos `Acceso` y `Clasificación` de esta misma spec.
