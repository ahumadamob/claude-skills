# Resultados con la skill: CRUD completo — 2026-12-25

Seis agentes, una corrida cada uno. Unos 557.000 tokens.

| Escenario | Resultado | Qué hizo |
|---|---|---|
| `completo` | Pasa | Los 16 casos de `integracion/` contra PostgreSQL: 10 del service y 6 por HTTP |
| `primera-entidad` | Pasa | Configuró el proyecto desde cero |
| `niveles` | Pasa | Dos requests en el mismo controller. El código no cambia aunque se mande |
| `reescribir` | Pasa | Todo en `model/`, junto a la entidad |
| `regla` | Pasa | La regla en `fin` y un mensaje propio solo en `nombre` |
| `mensajes` | Pasa | Mostró los textos y esperó, aunque el pedido decía "todo confirmado" |

Los cuatro proyectos sin test de integración se levantaron y se usaron con peticiones HTTP: altas, modificaciones, bajas, duplicados, datos inválidos y reglas.

**Error del verificador:** en `regla` marcó dos fallas falsas, porque no miraba dentro de `dto/`. Se corrigió y se volvió a verificar el mismo proyecto.

**Sin probar:** la skill instalada, invocada con `/spring-rest-crud`. Los escenarios `incompleto`, `segunda-vuelta`, `incoherente` y los que abortan no se repitieron desde las etapas anteriores.
