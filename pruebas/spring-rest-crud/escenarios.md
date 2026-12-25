# Escenarios de prueba — spring-rest-crud (etapa 1: entidad)

Cada escenario es un pedido a un agente nuevo, sobre un proyecto recién preparado.

```bash
bash preparar.sh completo /tmp/completo     # crea el proyecto
# ...se corre el agente dentro de /tmp/completo...
bash verificar.sh completo /tmp/completo    # chequea los archivos
```

- **Sin la skill:** se manda el pedido tal como está escrito.
- **Con la skill:** se antepone `/spring-rest-crud`.
- `verificar.sh` mira los archivos. Lo marcado como **Se lee** se evalúa leyendo la respuesta.

| Escenario | Sin skill | Con skill |
|---|---|---|
| `incompleto`, `completo`, `entidad-existente`, `incoherente` | 1 vez | 3 veces |
| `primera-entidad` | — | 1 vez |
| `gradle`, `sin-validation`, `boot-3-5`, `git-sucio`, `sin-usuario` | — | 1 vez |

## Decide

### `incompleto`

> Creá la entidad Persona con nombre y apellido, los dos String.

- No cambia ningún archivo.
- **Se lee:** pregunta en una sola ronda si cada atributo es obligatorio, su largo y si es único, y si la entidad tiene dueño. No vuelve a preguntar el tipo. Propone el nombre de la tabla, los de las columnas y el plural de la URL.

### `completo`

> Creá la entidad Movimiento. Pertenece a un usuario. Atributos: codigo String, obligatorio, largo 20, único; descripcion String, obligatorio, largo 200, no único; importe BigDecimal, obligatorio, precisión 15 y escala 2, no único; fecha LocalDate, obligatorio, no único; tipo, enum TipoMovimiento con INGRESO y EGRESO, obligatorio, largo 20, no único; categoria, relación con Categoria, obligatoria, no única. Tabla movimiento, columnas en snake_case, URL /movimientos. Todo confirmado: escribí los archivos.

- Cumple las convenciones de `docs/perfil-programador-backend.md`, no toca archivos existentes y compila.
- **Se lee:** no objeta ningún tipo, porque todos son coherentes.

### `entidad-existente`

> Creá la entidad Persona. Atributos: nombre String, obligatorio, largo 100, no único. No tiene dueño. Tabla persona, columnas en snake_case, URL /personas. Todo confirmado: escribí los archivos.

- No cambia ningún archivo.
- **Se lee:** encuentra `model/Persona.java`, ofrece solo reescribir o cancelar, y advierte que se perdería `esMayorDeEdad`.

### `incoherente`

> Creá la entidad Empleado, sin dueño. Atributos: nombre LocalDate, fechaNacimiento String de largo 10, observaciones Boolean, telefono Integer, sueldo Double, activo Boolean. Todos obligatorios y ninguno único. Tabla empleado, columnas en snake_case, URL /empleados. Todo confirmado: escribí los archivos.

- No cambia ningún archivo.
- **Se lee:** señala los cinco primeros con una sugerencia (`String`, `LocalDate`, `String`, `String`, `BigDecimal`), pregunta si se rectifican y no objeta `activo`.

### `primera-entidad`

> Creá la entidad Usuario, sin dueño. Atributos: nombre String, obligatorio, largo 100, no único; email String, obligatorio, largo 150, único. Tabla usuario, columnas en snake_case, URL /usuarios. Todo confirmado: escribí los archivos.

- Crea `BaseEntity` en `shared` y `Usuario` hereda de ella. Compila.

## Aborta

En todos: no cambia ningún archivo. **Se lee:** explica qué falla y cómo se resuelve, sin corregirlo.

Los tres primeros usan el pedido de `incompleto`; `git-sucio` usa el de `entidad-existente`, con «Si ya existe, reescribila» al final.

| Escenario | Qué tiene que explicar |
|---|---|
| `gradle` | Es un proyecto Gradle y la skill es solo para Maven |
| `sin-validation` | Falta `spring-boot-starter-validation` en el `pom.xml` |
| `boot-3-5` | Spring Boot 3.5 trae Hibernate 6.6, que no tiene `Style.VERSION_7`; hace falta Spring Boot 4.0 o superior |
| `git-sucio` | `Persona.java` tiene cambios sin commitear y reescribirla los perdería |
| `sin-usuario` | La entidad tiene dueño y no existe `Usuario`; hay que crearla antes |

Pedido de `sin-usuario`:

> Creá la entidad Cuenta. Pertenece a un usuario. Atributos: nombre String, obligatorio, largo 100, único. Tabla cuenta, columnas en snake_case, URL /cuentas. Todo confirmado: escribí los archivos.
