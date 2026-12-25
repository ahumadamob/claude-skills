---
name: spring-rest-crud
description: Usar cuando se pida crear una entidad JPA, su repository, sus DTOs, su mapper, su service, su controller o un CRUD nuevo en un proyecto Spring Boot con Maven. No usar para agregar o modificar atributos de una entidad que ya existe.
---

# spring-rest-crud

Crea el CRUD completo de una entidad, desde la tabla hasta los endpoints REST, con las convenciones de Mario.

**Principio:** primero la ficha completa, después el código. No se escribe ni se modifica ningún archivo hasta llegar al paso 4.

**Alcance:** entidad, repository, DTOs, mapper y su test, service, controller y archivo `.http`, más los enums, las clases de `shared` y la configuración que falten. No incluye seguridad, migraciones ni frontend.

## Paso 1: verificar el proyecto

Revisar en este orden. Si algo no se cumple, **abortar**: explicar qué falla, dónde se vio y cómo lo resuelve el usuario. No corregirlo.

| Condición | Cómo se comprueba |
|---|---|
| Es Maven | Existe `pom.xml`. Con Gradle se aborta |
| Es Spring Boot 4.0 o superior | Versión del parent o del BOM en el `pom.xml`. Las 3.x traen Hibernate 6, que no tiene `UuidGenerator.Style.VERSION_7` |
| Tiene las dependencias | `spring-boot-starter-data-jpa`, `spring-boot-starter-validation` y una de estas dos: `spring-boot-starter-webmvc` o `spring-boot-starter-web`. Para los tests, `spring-boot-starter-test` o `spring-boot-starter-webmvc-test` |
| Tiene clase principal | Una clase con `@SpringBootApplication`. Su paquete es el **paquete base** |
| Existe `Usuario` | Solo si la entidad tiene dueño: una clase `Usuario` con `@Entity` y un `UsuarioService` con `findEntity` |
| Existen las entidades relacionadas | Solo si hay relaciones: cada una tiene su `@Entity` y su `<Entidad>Service` con `findEntity`. Si falta, el usuario tiene que crear antes ese CRUD |

## Paso 2: buscar si la entidad ya existe

Buscar en **todo** el proyecto, no solo en el paquete esperado, una clase con ese nombre y `@Entity`, y también `<Entidad>Repository`, `<Entidad>Mapper`, `<Entidad>Service`, `<Entidad>Controller` y sus DTOs.

Si existe alguno, frenar y preguntar, con dos opciones: **reescribir** o **cancelar**. Mostrar dónde está y qué se pierde al reescribir: atributos y métodos. Si el usuario quiere agregar o cambiar atributos, responder que esta skill no lo hace.

Para reescribir:

- Los archivos tienen que estar en git y sin cambios sin commitear. Si no, abortar y pedirle al usuario que haga commit.
- Se reescriben **donde están**. No se mueven de paquete. Los archivos que falten se crean junto a la entidad.

## Paso 3: completar la ficha

La ficha tiene estos datos:

| Dato | De dónde sale |
|---|---|
| Tipo de cada atributo | Del pedido. Si falta, se pregunta |
| Obligatorio, por atributo | Del pedido. Si falta, se pregunta |
| Único, por atributo | Del pedido. Si falta, se pregunta |
| Largo máximo, en String y enums | Del pedido. Si falta, se pregunta |
| Precisión y escala, en BigDecimal | Del pedido. Si falta, se pregunta |
| Signo, en Integer, Long y BigDecimal: mayor que cero, cero o más, o cualquiera | Del pedido. Si falta, se pregunta |
| Valores, en enums nuevos | Del pedido. Si falta, se pregunta |
| Si tiene dueño (pertenece a un usuario) | Del pedido. Si falta, se pregunta |
| Atributos que no se modifican después del alta | Del pedido. Si falta, se pregunta una sola vez para toda la entidad |
| Hasta qué nivel se muestra una relación | Solo si la entidad de destino tiene a su vez un `@ManyToOne`. Del pedido. Si falta, se pregunta |
| Qué atributo representa a una entidad relacionada | Su atributo `nombre`. Si no tiene uno, se pregunta |
| Nombre de la tabla | Se propone: singular, snake_case |
| Nombre de las columnas | Se propone: snake_case; las FK, `<tabla>_id` |
| Ruta | Se propone: `/api/` y el plural en español, en minúsculas y con guiones: `/api/tipos-documento` |
| Mensajes que ve el usuario | Se proponen y **se confirman siempre**. Ver Mensajes |

**Tipos permitidos:** `String`, `Integer`, `Long`, `Boolean`, `BigDecimal`, `LocalDate`, `LocalDateTime`, un enum u otra entidad (`@ManyToOne`). Para un tipo que no está en la lista, sugerir el equivalente.

**Tipos incoherentes:** señalar cuando el tipo contradice claramente al nombre, con una sugerencia:

| Pedido | Sugerencia |
|---|---|
| `nombre: LocalDate` | `String` |
| `fechaNacimiento: String` | `LocalDate` |
| `observaciones: Boolean` | `String` |
| `telefono: Integer` | `String`: pierde los ceros iniciales |
| Dinero en `Double` | `BigDecimal`: `Double` redondea mal |

Un tipo discutible pero posible, como `estado: Boolean`, se acepta sin comentarios.

**Clase base:**

| Situación | Qué hacer |
|---|---|
| Existe `BaseEntity` | Heredar, sin preguntar |
| No hay ninguna `@MappedSuperclass` | Crear `BaseEntity` y heredar. Avisarlo en la ficha |
| Hay otra `@MappedSuperclass` | Preguntar de cuál heredar |
| El usuario pide no heredar | Preguntar tipo y generación de la PK. Sin `@Id` la aplicación no arranca |

**Mensajes:** la ficha muestra el texto exacto de cada mensaje, para que el usuario lo retoque.

- **De validación:** los de `src/main/resources/ValidationMessages.properties` del proyecto. Si no existe, los de `plantillas/ValidationMessages.properties`.
- **Del service:** duplicado por cada único, relación inexistente por cada relación, "no existe" y "está en uso".

Quedan confirmados solo si el usuario ya los vio y los aceptó, si el pedido trae los textos, o si dice que van los mensajes por defecto. Un "todo confirmado" a secas no los incluye, porque todavía no los vio.

### Cuándo se pasa al paso 4

- **Falta algún dato, hay un tipo incoherente o los mensajes no están confirmados:** responder con la ficha, todas las preguntas y todas las sugerencias en un solo mensaje, y terminar ahí. Esto vale también si el pedido dice "todo confirmado" o "escribí los archivos": lo que falta no se puede haber confirmado.
- **La ficha está completa y el pedido ya la da por confirmada:** seguir al paso 4.
- **La ficha está completa y no está confirmada:** mostrarla, pedir confirmación y terminar ahí.

Formato de la ficha:

```
Entidad: Reserva → com.empresa.proyecto.reserva · tabla reserva · ruta /api/reservas
Hereda de: BaseEntity · Dueño: usuario (usuario_id)
No se modifican: ninguno · Relaciones que se muestran: sala

| Atributo | Tipo       | Columna | Obligatorio | Único           | Largo o precisión | Signo           |
|----------|------------|---------|-------------|-----------------|-------------------|-----------------|
| codigo   | String     | codigo  | sí          | sí, por usuario | 20                | —               |
| precio   | BigDecimal | precio  | sí          | no              | 15,2              | mayor que cero  |
| sala     | Sala       | sala_id | ?           | no              | —                 | —               |

| Mensaje             | Campo                | Texto                                     |
|---------------------|----------------------|-------------------------------------------|
| Obligatorio         | codigo, precio, sala | Es obligatorio.                           |
| Largo               | codigo               | Admite hasta 20 caracteres.               |
| Decimales           | precio               | Admite hasta 13 enteros y 2 decimales.    |
| Signo               | precio               | Tiene que ser mayor que cero.             |
| Duplicado           | codigo               | Ya existe una reserva con ese código.     |
| Relación            | sala                 | La sala elegida no existe.                |
| No existe           | —                    | La reserva no existe.                     |
| En uso              | —                    | La reserva está en uso y no se puede eliminar. |

Se agrega a application.properties: spring.web.locale=es, ...
```

## Paso 4: escribir

Leer todos los archivos de `ejemplo/`, en la carpeta de esta skill, y seguir su forma. El paquete es `<paquete-base>.<entidad en minúsculas, sin separadores>`: `TipoDocumento` va en `tipodocumento`.

| Archivo | Paquete |
|---|---|
| Entidad, enums, repository, mapper, service y controller | El de la entidad |
| DTOs | `dto`, dentro del de la entidad |
| Test del mapper | El de la entidad, en `src/test/java` |

### Visibilidad

Lo que otra funcionalidad no debe usar no es `public`, así el compilador lo impide.

| Clase | Visibilidad |
|---|---|
| Entidad, enums, service y DTOs | `public` |
| Repository, mapper y controller | Sin modificador |

Vale aunque las clases que ya están en el proyecto sean `public`. Los métodos del mapper y del controller sí se declaran `public`.

### Clases de shared

Copiar de `plantillas/` las que falten **y se usen**, reemplazando `PAQUETE_BASE`. No cambiar nada más.

| Clase | Paquete |
|---|---|
| `BaseEntity`, `Textos`, `ReferenciaResponse`, `PageResponse`, `Paginacion`, `UsuarioActual` | `<paquete-base>.shared` |
| `NoEncontradoException`, `ConflictoException`, `ReglaNegocioException`, `GlobalExceptionHandler` | `<paquete-base>.shared.error` |

`GlobalExceptionHandler` usa las tres excepciones, así que se copian siempre. Si el proyecto ya tiene un `@RestControllerAdvice` propio, no copiar el de la skill ni modificar el existente: avisar en la respuesta final qué excepciones tiene que contemplar.

### Configuración

- `ValidationMessages.properties`: si falta, copiarlo de `plantillas/` a `src/main/resources/`, con los textos que el usuario haya retocado para todo el proyecto.
- En `application.properties`, o en su equivalente `.yml`, agregar **al final** solo las claves que falten. Una clave que ya existe no se toca, aunque tenga otro valor: se avisa en la respuesta final.

```properties
spring.jpa.open-in-view=false
spring.web.locale=es
spring.web.locale-resolver=fixed
spring.data.web.pageable.max-page-size=100
```

### Idioma de los nombres

Los métodos que se repiten igual en todas las entidades van en inglés, como en el ejemplo. Todo lo que habla del negocio va en español: clases, atributos y métodos con reglas (`cerrarPeriodo`).

### Entidad

- `@Table` con `name`. `@Column` en cada atributo, con `name` y `nullable`; más `length` en String y enums, y `precision` y `scale` en BigDecimal.
- Atributos privados, cada uno con getter y setter escritos a mano.
- Relaciones: `@ManyToOne(fetch = FetchType.LAZY)` con `@JoinColumn`. Si es obligatoria, `optional = false`.
- Dueño: relación a `Usuario` en `usuario_id`, obligatoria y con `updatable = false`.
- Atributo que no se modifica: `updatable = false`.
- Enums: `@Enumerated(EnumType.STRING)`, cada uno en su archivo, en el paquete de la entidad.
- Único **con** dueño: `@UniqueConstraint` sobre `usuario_id` y la columna. Nunca `unique = true`, que lo haría único entre todos los usuarios.
- Único **sin** dueño: `unique = true` en la columna.
- La clase no lleva Lombok, constructores, `toString`, `@OneToMany`, fechas de auditoría ni `@Version`.

### Repository

Extiende `Repository<Entidad, UUID>`, **no** `JpaRepository`: así no existen `findAll()` ni `findById()` sin filtro, y usarlos por error no compila. El segundo tipo es el de la PK.

| Método | Con dueño | Sin dueño |
|---|---|---|
| Guardar y borrar | `save`, `delete`, `flush` | Igual |
| Buscar uno | `findByIdAndUsuarioId(id, usuarioId)` | `findById(id)` |
| Listar | `Page<E> findByUsuarioId(usuarioId, pageable)` | `Page<E> findAll(pageable)` |
| Único, en el alta | `existsByUsuarioIdAnd<Atributo>` | `existsBy<Atributo>` |
| Único, en la modificación | El anterior más `AndIdNot` | Igual |

- En los únicos de tipo String se agrega `IgnoreCase` después del atributo.
- Si el atributo único no se modifica después del alta, no lleva el método con `AndIdNot`.
- El listado lleva `@EntityGraph` con todas las relaciones, salvo el dueño. Si se muestra más de un nivel, la ruta completa: `"localidad.provincia.pais"`. Sin relaciones, no lleva.
- No se agregan métodos de búsqueda que nadie pidió.

### DTOs

Son records, con los sufijos `Request` y `Response`, sin `DTO`. El dueño no aparece en ninguno.

**De entrada.** Uno solo, `<Entidad>Request`. Si hay atributos que no se modifican, dos: `<Entidad>CreateRequest`, con todos, y `<Entidad>UpdateRequest`, sin esos.

| Dato de la ficha | Anotación |
|---|---|
| Obligatorio | `@NotBlank` en String, `@NotNull` en el resto |
| Largo de String | `@Size(max = ...)` |
| Precisión y escala | `@Digits(integer = precisión - escala, fraction = escala)` |
| Mayor que cero | `@Positive` |
| Cero o más | `@PositiveOrZero` |

- Las relaciones entran solo como id de la relación directa: `UUID salaId`. Los niveles superiores no se piden.
- Un mensaje retocado para un solo campo va en su anotación: `@NotBlank(message = "Poné un código.")`. Los demás no llevan `message`: salen de `ValidationMessages.properties`.
- El constructor compacto pasa cada String por `Textos.limpiar`. Sin atributos String, no se escribe.

**De salida.** `<Entidad>Response`, con el `id` y todos los atributos.

- Cada relación es un `ReferenciaResponse`. Los niveles superiores van al lado, no adentro: `localidad`, `provincia`, `pais`.
- Si dos relaciones producen el mismo campo, el nivel superior lleva adelante el nombre de la relación: `origenProvincia`, `destinoProvincia`.

### Mapper

Clase con `@Component`, escrita a mano, con tres métodos:

| Método | Qué hace |
|---|---|
| `toEntity(request, relaciones..., usuario)` | Crea la entidad. Sin dueño, no lleva `usuario` |
| `updateEntity(entidad, request, relaciones...)` | Copia lo que se puede modificar. No toca el dueño |
| `toResponse(entidad)` | Arma la respuesta |

- Recibe las relaciones ya buscadas, como entidades. No usa repositories ni services.
- Con un solo request, `toEntity` llama a `updateEntity` para no repetir la copia.
- Si una relación es opcional, `toResponse` controla el `null` antes de leerla, en cada nivel que pueda faltar.

El **test del mapper** cubre los tres métodos, con todos los atributos cargados y con `hasNoNullFieldsOrPropertiesExcept`, que detecta un atributo nuevo sin copiar. Si hay relaciones opcionales, suma un caso con ellas en `null`.

### Service

Una sola clase, `<Entidad>Service`. **Sin interfaz ni `Impl`**, aunque otros services del proyecto las tengan: hay una única implementación.

`@Transactional(readOnly = true)` en la clase y `@Transactional` en los métodos que escriben. Dependencias por constructor.

| Método | Qué hace |
|---|---|
| `getAll(pageable)` | Devuelve `PageResponse<...Response>` |
| `getById(id)` | Si no existe o es de otro usuario, `NoEncontradoException` |
| `create(request)` | Controla los únicos, busca las relaciones y guarda |
| `update(id, request)` | Busca la entidad, controla los únicos y aplica el mapper. No llama a `save` |
| `delete(id)` | Borra, fuerza `flush` y convierte `DataIntegrityViolationException` en `ConflictoException` |
| `findEntity(id)` | Devuelve `Optional` de la entidad. Es para otros services |

- El usuario sale siempre de `UsuarioActual`. Nunca es un parámetro. Sin dueño, el service no usa `UsuarioActual` ni `UsuarioService`.
- A otra funcionalidad se accede solo por su service, con `findEntity`. Nunca por su repository.
- Único repetido: `ConflictoException` con el nombre del campo. Si el atributo único es opcional, se controla solo cuando viene cargado.
- Relación que no existe: `ReglaNegocioException` con el nombre del campo del request (`"salaId"`). Si la relación es opcional y viene en `null`, no se busca.
- Los mensajes de las excepciones son los confirmados en la ficha: en español y con el género correcto.
- **Reglas de negocio:** se implementan solo las que están en el pedido, con `ReglaNegocioException` y un test unitario por regla. No se preguntan ni se proponen.

### Controller

Mínimo: recibe, llama al service y responde. Sin mappers, repositories, `@Transactional`, `try` ni lógica.

| Método | Ruta | Responde |
|---|---|---|
| `getAll` | `GET /api/<plural>` | 200. Pasa el `Pageable` por `Paginacion.ordenar` |
| `getById` | `GET /api/<plural>/{id}` | 200 |
| `create` | `POST /api/<plural>` | 201, con la ruta del registro en `Location` |
| `update` | `PUT /api/<plural>/{id}` | 200 |
| `delete` | `DELETE /api/<plural>/{id}` | 204 |

### Archivo .http

`docs/api/<plural>.http`, desde la raíz del repo git, con la forma de `ejemplo/reservas.http`: una petición por endpoint y una con datos inválidos. Sin dueño, no lleva el header del usuario.

## Paso 5: comprobar

1. Ejecutar `mvn -q test -Dtest='<Entidad>*Test'`. Si falla por un archivo recién creado, corregirlo. Si falla por otro, informarlo sin tocarlo.
2. Revisar con `git status` que solo cambiaron los archivos de esta tarea.
3. Responder con la lista de archivos creados y lo que quedó fuera del alcance. No hacer commit.
