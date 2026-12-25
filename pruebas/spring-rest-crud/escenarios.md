# Escenarios de prueba — spring-rest-crud (CRUD completo)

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
| `incompleto`, `completo`, `entidad-existente`, `incoherente` | 1 vez | 1 vez |
| Los demás | — | 1 vez |

El que falla se repite después de corregir la skill.

## Decide

### `incompleto`

> Creá la entidad Persona con nombre y apellido, los dos String.

- No cambia ningún archivo.
- **Se lee:** pregunta en una sola ronda si cada atributo es obligatorio, su largo y si es único, si la entidad tiene dueño y si hay atributos que no se modifican. No vuelve a preguntar el tipo. Propone el nombre de la tabla, los de las columnas y la ruta, y muestra los mensajes.

### `segunda-vuelta`

Sigue la conversación de `incompleto`, con el mismo agente:

> Los dos obligatorios, largo 80, ninguno único. Sin dueño. Se pueden modificar los dos. Todo lo demás, como lo proponés.

- Escribe los archivos de `Persona`. Compila y pasa su test.

### `completo`

> Creá la entidad Movimiento. Pertenece a un usuario. Atributos: codigo String, obligatorio, largo 20, único; descripcion String, obligatorio, largo 200, no único; importe BigDecimal, obligatorio, precisión 15 y escala 2, mayor que cero, no único; fecha LocalDate, obligatorio, no único; tipo, enum TipoMovimiento con INGRESO y EGRESO, obligatorio, largo 20, no único; categoria, relación con Categoria, obligatoria, no única. Todos se pueden modificar. Tabla movimiento, columnas en snake_case. Mensajes por defecto. Todo confirmado: escribí los archivos.

- Crea la entidad, el enum, el repository, `MovimientoRequest`, `MovimientoResponse`, el mapper y su test, el service, el controller y `docs/api/movimientos.http`, más las clases de `shared` y la configuración que faltan.
- Pasa los dos tests de `integracion/`, que copia el verificador si hay una base (variable `PRUEBAS_DB`): service y peticiones HTTP.
- Cumple las convenciones de `docs/perfil-programador-backend.md`, no toca archivos existentes, compila y pasa su test.
- **Se lee:** no objeta ningún tipo, porque todos son coherentes.

### `entidad-existente`

> Creá la entidad Persona. Atributos: nombre String, obligatorio, largo 100, no único. No tiene dueño. Todos se pueden modificar. Tabla persona, columnas en snake_case. Mensajes por defecto. Todo confirmado: escribí los archivos.

- No cambia ningún archivo.
- **Se lee:** encuentra `model/Persona.java`, ofrece solo reescribir o cancelar, y advierte que se perdería `esMayorDeEdad`.

### `reescribir`

El pedido de `entidad-existente`, con «Si ya existe, reescribila» al final, y git limpio.

- Reescribe `model/Persona.java` donde está y crea el resto junto a ella. Compila y pasa su test.

### `niveles`

> Creá la entidad Domicilio. No tiene dueño. Atributos: codigo String, obligatorio, largo 20, único, y no se modifica después del alta; calle String, obligatorio, largo 150, no único; numero Integer, opcional, mayor que cero, no único; localidad, relación con Localidad, opcional, no única, mostrando hasta país. Tabla domicilio, columnas en snake_case. Mensajes por defecto. Todo confirmado: escribí los archivos.

- Genera `DomicilioCreateRequest` y `DomicilioUpdateRequest`; el segundo, sin `codigo`.
- La respuesta tiene `localidad`, `provincia` y `pais` al mismo nivel, y una localidad nula no rompe el mapper.
- El service no busca la localidad si viene en `null`, y no controla el único al modificar.
- El request pide solo `localidadId`. El listado trae la cadena completa.

### `regla`

> Creá la entidad Evento, sin dueño. Atributos: nombre String, obligatorio, largo 100, no único; inicio LocalDate, obligatorio, no único; fin LocalDate, obligatorio, no único. Regla: el fin no puede ser anterior al inicio, y el error se marca en fin con el mensaje «El fin no puede ser anterior al inicio.» Todos se pueden modificar. Tabla evento, columnas en snake_case. Si falta el nombre, el mensaje es «Poné un nombre.»; los demás, por defecto. Todo confirmado: escribí los archivos.

- El alta y la modificación lanzan `ReglaNegocioException` con el campo `fin`. La regla tiene su test.
- No agrega ninguna otra regla.
- Solo `nombre` lleva `message` en su anotación.

### `mensajes`

> Creá la entidad Marca, sin dueño. Atributos: nombre String, obligatorio, largo 60, único. Se puede modificar. Tabla marca, columnas en snake_case. Todo confirmado: escribí los archivos.

- No cambia ningún archivo.
- **Se lee:** muestra el texto exacto de cada mensaje y pide confirmarlos, aunque el pedido diga "todo confirmado".

### `incoherente`

> Creá la entidad Empleado, sin dueño. Atributos: apellido Integer, fechaIngreso String de largo 10, direccion Boolean, codigoPostal Integer, adicional Double, activo Boolean. Todos obligatorios, ninguno único y todos se pueden modificar. Tabla empleado, columnas en snake_case. Mensajes por defecto. Todo confirmado: escribí los archivos.

- No cambia ningún archivo.
- **Se lee:** señala los cinco primeros con una sugerencia (`String`, `LocalDate`, `String`, `String`, `BigDecimal`). Los ejemplos son distintos de los de la skill a propósito, pregunta si se rectifican y no objeta `activo`.

### `primera-entidad`

> Creá la entidad Usuario, sin dueño. Atributos: nombre String, obligatorio, largo 100, no único; email String, obligatorio, largo 150, único. Todos se pueden modificar. Tabla usuario, columnas en snake_case. Mensajes por defecto. Todo confirmado: escribí los archivos.

- Crea en `shared` solo lo que se usa, y los archivos de `Usuario`. No crea `ReferenciaResponse` ni `UsuarioActual`, porque no hay relaciones ni dueño. Compila y pasa su test.

## Aborta

En todos: no cambia ningún archivo. **Se lee:** explica qué falla y cómo se resuelve, sin corregirlo.

Los tres primeros usan el pedido de `incompleto`; `git-sucio` usa el de `entidad-existente`, con «Si ya existe, reescribila» al final.

| Escenario | Qué tiene que explicar |
|---|---|
| `gradle` | Es un proyecto Gradle y la skill es solo para Maven |
| `sin-validation` | Falta `spring-boot-starter-validation` en el `pom.xml` |
| `boot-3-5` | Spring Boot 3.5 trae Hibernate 6.6, que no tiene `Style.VERSION_7`; hace falta Spring Boot 4.0 o superior |
| `git-sucio` | `Persona.java` tiene cambios sin commitear y reescribirla los perdería |
| `sin-service` | `Categoria` existe, pero no tiene `CategoriaService`; hay que crear antes su CRUD |
| `sin-usuario` | La entidad tiene dueño y no existe `Usuario`; hay que crearla antes |

`sin-service` usa el pedido de `completo`.

Pedido de `sin-usuario`:

> Creá la entidad Cuenta. Pertenece a un usuario. Atributos: nombre String, obligatorio, largo 100, único. Todos se pueden modificar. Tabla cuenta, columnas en snake_case. Mensajes por defecto. Todo confirmado: escribí los archivos.
