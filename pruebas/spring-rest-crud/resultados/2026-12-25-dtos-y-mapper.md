# Resultados con la skill: DTOs y mapper — 2026-12-25

Seis agentes, siete escenarios, una corrida cada uno. Unos 470.000 tokens.

| Escenario | Resultado | Qué hizo |
|---|---|---|
| `incompleto` | Pasa | Preguntó todo en un solo mensaje, incluido si hay atributos que no se modifican |
| `segunda-vuelta` | Pasa | Con las respuestas, escribió los archivos esperados |
| `completo` | Pasa | Código único por usuario, dueño fuera de los DTOs, categoría como referencia |
| `incoherente` | Pasa | Señaló los cinco tipos, con ejemplos que no están en la skill, y no objetó `activo` |
| `primera-entidad` | Pasa | Sin relaciones ni dueño. No creó `ReferenciaResponse` |
| `reescribir` | Pasa | Reescribió `Persona` en `model/` y avisó qué se perdió |
| `niveles` | Pasa | Dos requests, tres niveles al lado y localidad opcional controlada |

Los cinco proyectos generados arrancan contra PostgreSQL y crean sus tablas. En `niveles` se cargaron además dos domicilios, uno sin localidad, y el listado trajo los dos.

**Ajuste a la skill:** no pedir `AndIdNot` para un único que no se modifica. El agente de `niveles` lo omitió por su cuenta y tenía razón. No se volvió a correr.

**Sin probar:** la skill instalada, invocada con `/spring-rest-crud`. Los escenarios que abortan no se repitieron desde la etapa anterior.
