# Perfil del programador — Backend

## Build

- Maven.

## Organización de paquetes

- Los paquetes se organizan **por funcionalidad**, no por capa técnica.
- Cada entidad tiene su paquete con todo lo suyo:

  ```
  <paquete-base>/
    persona/
      Persona.java
      PersonaController.java
      PersonaService.java
      PersonaRepository.java
      PersonaMapper.java
      dto/
        PersonaCreateRequest.java
        PersonaUpdateRequest.java
        PersonaResponse.java
    shared/
      BaseEntity.java
      PageResponse.java
      error/          → manejo global de errores (@RestControllerAdvice)
  ```

- `shared` contiene solo lo que usan varias funcionalidades.
- Lo que una funcionalidad expone a las demás son su **service** y su **entidad**; la entidad se expone porque la necesitan las relaciones de JPA.
- El repository, el mapper, el controller y los DTOs son **internos**: otra funcionalidad nunca los importa.
- La visibilidad lo hace cumplir: el repository, el mapper y el controller no llevan `public`, y usarlos desde otro paquete no compila. Los DTOs sí lo llevan, porque están en el subpaquete `dto`.
- Un CRUD nuevo se arma copiando la estructura de uno existente.

## Idioma de los nombres

- Los métodos que se repiten igual en todas las entidades van **en inglés**, como los de Spring: `getAll`, `getById`, `create`, `update`, `delete`, `findEntity`; en el mapper, `toEntity`, `updateEntity`, `toResponse`.
- Todo lo que habla del negocio va **en español**: clases, atributos y métodos con reglas (`cerrarPeriodo`).
- `find...` devuelve `Optional`; `get...` falla si no encuentra.

## Controllers

- Los endpoints reciben y devuelven **solo DTOs**. Nunca usan entidades, ni como parámetro ni como respuesta.
- El controller es mínimo: recibe el request, llama al service y devuelve la respuesta.
- El controller **no** usa mappers, repositories ni lógica de negocio.
- Rutas: `/api/` y el plural en español, en minúsculas y con guiones (`/api/tipos-documento`).
- `POST` responde 201 con `Location`; `DELETE`, 204; el resto, 200. La modificación es con `PUT` y lleva el registro completo.

## Services

- **Sin interfaz ni `Impl`.** Con una sola implementación, la interfaz es un archivo más que no aporta nada: Spring y Mockito trabajan directo con la clase. Se agrega solo cuando haya dos implementaciones reales, por ejemplo un `Notificador` por email y otro por WhatsApp.

- **Toda** la lógica de negocio va en el service, incluso en los CRUD simples, aunque ahí el service quede casi trivial.
- Los métodos que usa el controller reciben DTOs de entrada y devuelven DTOs de salida.
- El mapeo se hace **dentro del service**, con la transacción abierta.
- En una modificación, el service:
  1. busca la entidad;
  2. le aplica los cambios con el mapper;
  3. devuelve el response.

  No hace falta llamar a `save()`: JPA guarda los cambios de una entidad que trajo de la base.

  ```java
  @Transactional
  public PersonaResponse update(UUID id, PersonaRequest request) {
      Persona persona = repository.findById(id)
              .orElseThrow(() -> new NoEncontradoException("La persona no existe."));
      mapper.updateEntity(persona, request);
      return mapper.toResponse(persona);
  }
  ```

- Las funcionalidades se comunican entre sí **solo a través del service**, nunca del repository.
- Si otra funcionalidad necesita la entidad, el service ofrece `findEntity(id)`, que devuelve un `Optional`: quien llama decide qué error corresponde. Ese método es solo para otros services, nunca para un controller.
- `spring.jpa.open-in-view=false`: un acceso a una relación lazy fuera de la transacción tiene que fallar enseguida, no quedar escondido.

## Base de datos

- PostgreSQL.
- **Etapa de modelado:** el esquema lo genera Hibernate (`spring.jpa.hibernate.ddl-auto=create`), con datos de prueba cargados desde `data.sql`.
- **Fin del modelado:** se pasa a Flyway, con scripts SQL versionados, y `ddl-auto` queda en `validate`. El cambio se hace antes de guardar el primer dato real que no se quiera perder.

## Entidades

- Todas heredan de `BaseEntity` (`@MappedSuperclass`), que contiene **solo el `id`**. Si se pide que una entidad no herede, primero hay que definir su PK.
- El `id` es `UUID`, versión 7, generado con `@UuidGenerator(style = UuidGenerator.Style.VERSION_7)`. Requiere Spring Boot 4.0 o superior (Hibernate 7).
- El `id` tiene getter pero **no setter**: lo asigna Hibernate.
- `@Table` y `@Column` se escriben **siempre**, con `name` y `nullable` explícitos, más `length` en los String y `precision`/`scale` en los BigDecimal.
- Las tablas se nombran en singular (`tipo_documento`).
- Las relaciones son `@ManyToOne(fetch = FetchType.LAZY)`. Los enums se guardan con `EnumType.STRING`. Los montos son `BigDecimal`.
- Nombres de columnas:
  - La PK se llama siempre `id`.
  - Las FK se llaman `<tabla>_id` (por ejemplo, `persona_id`).
- `equals` y `hashCode` se definen una sola vez, en `BaseEntity`.
- El dueño (`usuario_id`) lleva `updatable = false`: un registro nunca cambia de dueño.
- Los atributos son privados, con getter y setter escritos a mano. **No se usa Lombok.**
- No se escriben constructores: el compilador agrega el vacío que exige JPA. Si se agrega uno con parámetros, hay que escribir también el vacío, como `protected`.
- No se escribe `toString`: podría disparar cargas lazy.
- **No** se agregan campos "por las dudas":
  - Sin fecha de creación: si hace falta, se obtiene del UUIDv7 con `uuid_extract_timestamp(id)`.
  - Sin fecha de modificación: se agrega solo cuando exista un uso concreto.
  - Sin `@Version`. Ante ediciones simultáneas, **el último que guarda gana**.

## Repositories

- Extienden `Repository`, **no** `JpaRepository`, y declaran solo los métodos permitidos. Así no existe un `findAll()` o `findById()` que se saltee el filtro por usuario: usarlo no compila.
- En las entidades con dueño, toda búsqueda recibe el `usuarioId`: `findByIdAndUsuarioId`, `findByUsuarioId`.
- Los listados devuelven siempre `Page`, con `@EntityGraph` para las relaciones, salvo el dueño. Evita una consulta extra por cada fila.
- Por cada atributo único hay dos `exists`: uno para el alta y otro para la modificación, que excluye al propio registro (`AndIdNot`).
- Los únicos de texto no distinguen mayúsculas (`IgnoreCase`): "Comida" y "comida" son el mismo nombre. El UNIQUE de la base sí las distingue; se ajusta al pasar a Flyway.
- Sin `deleteById`: el service busca con el filtro y después borra.
- Los filtros de búsqueda se agregan solo cuando una pantalla los necesita. Si son varios y opcionales, con `Specification`.

## Borrado

- El borrado es **físico**, con FK restrictivas.
- Si un registro está en uso, no se borra y la API responde 409 con un mensaje claro.
- **No** hay borrado lógico genérico.
- Si una entidad necesita "dejar de usarse" sin perder su historial, se le agrega un campo de negocio (por ejemplo, `activa`), decidido entidad por entidad.

## DTOs y mappers

- Los DTOs son **records** de Java, en el subpaquete `dto`. Se llaman `Request` y `Response`: el nombre dice si entran o salen, y el paquete ya dice que son DTOs.
- El dueño no aparece en ningún DTO. El `id` va solo en la respuesta; en la modificación viaja en la URL.
- El listado y el detalle usan el mismo `Response`.
- Los enums viajan con su nombre (`"INGRESO"`) y las fechas en formato ISO.
- Los DTOs de entrada son:
  - `<Entidad>Request`, si todos los atributos se pueden modificar.
  - `<Entidad>CreateRequest` y `<Entidad>UpdateRequest`, si alguno no se modifica después del alta.
- **Los textos se limpian** en el record de entrada, con `Textos.limpiar`: sin espacios en las puntas, y un texto vacío pasa a `null`.
- Los números declaran su signo: mayor que cero, cero o más, o cualquiera.
- El DTO de salida es `<Entidad>Response`.
- Las entidades nunca salen por la API.
- Los mappers se escriben a mano, uno por funcionalidad. Reciben las relaciones ya buscadas por el service; no acceden a la base.
- **Cada mapper tiene un test** que verifica que se copian todos los campos.

### Relaciones en la respuesta

Por cada relación se aplica la primera fila que coincida:

| # | Cómo está en la entidad | En el JSON |
|---|---|---|
| 1 | `@Embedded`, o `@OneToMany` / `@OneToOne` con `orphanRemoval = true` | Anidado completo, y adentro se aplica esta misma tabla |
| 2 | `@ManyToOne` | `ReferenciaResponse(id, nombre)`, un único record en `shared` |
| 3 | `@OneToMany` sin `orphanRemoval` | No va: se pide en su propio endpoint |

- Al crear la relación se decide con una pregunta: **si borro el padre, ¿el hijo tiene que borrarse también?** Si la respuesta es sí, lleva `orphanRemoval = true`.
- Los niveles superiores (Localidad → Provincia → País) van **al lado**, no adentro: `localidad`, `provincia`, `pais`.
- Por defecto se muestra solo el primer nivel. Mostrar más es una decisión de cada entidad.
- El `nombre` sale del atributo `nombre` del destino. Si no lo tiene, se define cuál lo representa.
- Si dos relaciones producen el mismo campo, el nivel superior lleva adelante el nombre de la relación: `origenProvincia`, `destinoProvincia`.
- El `@EntityGraph` del listado trae la cadena que se muestra: `"localidad.provincia.pais"`.

### Relaciones en la entrada

- El request lleva solo el id de la relación directa: `localidadId`. Los niveles superiores se deducen.

## Validaciones (tres niveles)

1. **DTO de entrada:** formato del dato (obligatorio, largo, patrón), con Bean Validation y `@Valid` en el controller. Responde 400 con el error de cada campo.
2. **Entidad o service:** reglas de negocio que se cumplen siempre (por ejemplo, "fecha de fin posterior a la de inicio").
3. **Base de datos:** NOT NULL, UNIQUE, FK y CHECK, como última red.

Los textos salen de `src/main/resources/ValidationMessages.properties`, uno por proyecto. Los de un solo campo van en su anotación. Se confirman antes de escribir el código.

Los mensajes van **siempre en español**, sin importar el idioma del navegador:

```properties
spring.web.locale=es
spring.web.locale-resolver=fixed
```

## Respuestas de la API

- **Éxito:** se devuelve el DTO directamente, sin envoltorio.
- **Listados:** siempre paginados, con `PageResponse<T>` (contenido, página, tamaño y total).
- **Errores:** siempre `ProblemDetail`. Si corresponden a campos del request, agregan `errors`: el nombre del campo y la **lista** de sus mensajes.

  ```json
  {
    "status": 400,
    "title": "Bad Request",
    "detail": "Hay datos inválidos.",
    "errors": {
      "codigo": ["Es obligatorio."],
      "importe": ["Tiene que ser mayor que cero.", "Admite hasta 13 enteros y 2 decimales."]
    }
  }
  ```

  Las claves se llaman igual que los campos del request, para que el front marque cada control del formulario. Tiene la misma forma en 400, 409 y 422.
- `status` y `title` repiten lo que ya dice HTTP. Se dejan porque son parte del estándar (RFC 9457) y así los errores propios y los de Spring tienen la misma forma. El front no los usa.
- El código HTTP indica el resultado. No se usan campos como `success`.

## Listados

- `page`, `size` y `sort` son opcionales: página 0, 20 registros, lo más nuevo primero. El máximo es 100 por página.
- Se ordena por cualquier atributo propio de la entidad. Uno inexistente, o de una relación, responde 400.
- Siempre se desempata por `id`: sin un orden completo, un registro puede repetirse entre páginas. Lo resuelve `Paginacion.ordenar`.
- `PageResponse` tiene `content`, `page`, `size`, `totalElements` y `totalPages`.

## Transacciones

- Cada service lleva `@Transactional(readOnly = true)` a nivel de clase.
- Los métodos que escriben llevan su propio `@Transactional`.
- **Nunca** se pone `@Transactional` en controllers ni en repositories.

## Excepciones

- Los `throw` van en el service. También pueden ir en un método de la entidad, cuando la regla protege su propio estado.
- Todas las excepciones propias extienden `RuntimeException`, para que `@Transactional` haga rollback.
- Solo existen tres excepciones propias:

  | Excepción | Cuándo | HTTP |
  |---|---|---|
  | `NoEncontradoException` | El id no existe | 404 |
  | `ConflictoException` | Registro en uso o duplicado | 409 |
  | `ReglaNegocioException` | No se cumple una regla de negocio, o el request menciona algo que no existe (`categoriaId`) | 422 |

- **400 o 422:** es 400 si el error se detecta mirando solo el request, y 422 si hay que consultar la base o una regla. La constante de Spring es `HttpStatus.UNPROCESSABLE_CONTENT`.
- `ConflictoException` y `ReglaNegocioException` llevan, si corresponde, el **campo** del request que causó el error. Sale en `errors`, con la misma forma que las validaciones, para que el front marque el campo.
- No se crean excepciones propias para errores de formato. Esos los lanza Spring (`MethodArgumentNotValidException`) y responden 400.
- El mensaje de la excepción está en español y es el que ve el usuario (va en el `detail` del `ProblemDetail`). No se usa un catálogo de códigos de error.
- **Duplicados previsibles** (por ejemplo, un nombre UNIQUE): se consultan antes en el service y se lanza `ConflictoException`. La restricción de la base queda como red de seguridad.
- **Borrar un registro en uso:** no se consulta antes, porque eso invertiría las dependencias entre funcionalidades. Se borra, se fuerza `flush()` y, si la base rechaza el borrado, la `DataIntegrityViolationException` se convierte en `ConflictoException`:

  ```java
  @Transactional
  public void delete(UUID id) {
      Categoria categoria = getEntity(id);
      try {
          repository.delete(categoria);
          repository.flush();
      } catch (DataIntegrityViolationException e) {
          throw new ConflictoException("La categoría está en uso y no se puede eliminar.");
      }
  }
  ```

## Manejo global de errores

- `GlobalExceptionHandler` con `@RestControllerAdvice`, en `shared/error`.
- Traduce cada excepción a un `ProblemDetail`:
  - `MethodArgumentNotValidException` → 400, con el campo `errors` y el detalle de cada campo.
  - `HttpMessageNotReadableException` → 400. Ocurre antes de validar, por ejemplo con `"fecha": "hola"` o un valor que no existe en el enum.
  - Las tres excepciones propias → su código, según la tabla. Si traen campo, va en `errors`.
  - `DataIntegrityViolationException` no traducida en el service → 409, con un mensaje genérico.
  - `Exception` → 500, con un mensaje neutro. Nunca se devuelve el stack trace; el detalle se registra en el log.

## Usuarios (sin seguridad)

- Existe la entidad `Usuario`. Las entidades que tienen dueño llevan `usuario_id`. Puede haber entidades comunes a todos, sin dueño.
- **Cada usuario ve solo lo suyo**, en las entidades con dueño.
- El usuario actual se obtiene **solo** del componente `UsuarioActual`, en `shared`. Por ahora lo lee del header `X-Usuario-Id`, y el frontend tiene un selector de usuario.
- El usuario **nunca** viaja en la URL: nada de `/usuarios/{id}/categorias`.
- Los services filtran siempre por el usuario actual (por ejemplo, `findByIdAndUsuarioId`).
- Pedir un registro de otro usuario responde **404**, no 403, para no revelar que existe.
- En las entidades con dueño, las restricciones UNIQUE son por usuario: `UNIQUE(usuario_id, nombre)`.
- ⚠️ El header se puede falsificar trivialmente y **no sirve para producción**. Cuando llegue Spring Security, se cambia solo `UsuarioActual`; los services no cambian.

## Tests

- Todos los tests se escriben con JUnit, viven en `src/test/java` con la misma organización por funcionalidad y se ejecutan con `mvn test`.
- **Unitarios** (`<Clase>Test`): sin Spring ni base de datos. Prueban los mappers y los métodos con reglas de negocio.
- **Integración de API** (`<Entidad>ApiTest`): `@SpringBootTest` + MockMvc contra PostgreSQL en Docker (Testcontainers con `@ServiceConnection`). Cubren por cada entidad:
  - Alta: correcta, datos inválidos (400) y duplicado (409).
  - Obtener: existe (200), no existe (404) y es de otro usuario (404).
  - Listar: paginación, orden y que solo traiga lo del usuario actual.
  - Modificar: correcta, no existe (404) y regla rota (422).
  - Eliminar: correcta y registro en uso (409).

  Cada test crea su propio usuario, así los datos no se pisan entre tests.
- Requieren Docker Desktop (o Rancher Desktop) encendido.

### Etapas

- **Durante el moldeado:** solo tests unitarios, más verificación manual con los archivos `.http`.
- **Fin del moldeado:** es el mismo hito que el paso a Flyway. Se escriben los tests de integración de todas las entidades **antes** de cargar datos reales.

### Ejecución (para ahorrar salida)

- En `src/test/resources/application.properties`:

  ```properties
  spring.main.banner-mode=off
  spring.jpa.show-sql=false
  logging.level.root=WARN
  logging.level.org.testcontainers=WARN
  ```

- Durante el desarrollo se ejecuta solo la clase afectada: `mvn -q test -Dtest=<Clase>`.
- Al terminar una tarea se ejecuta la suite completa: `mvn -q test`.
- Ante un fallo, se lee solo el reporte de la clase que falló, en `target/surefire-reports/`.
- Maven se ejecuta siempre con `-q`.

## Pruebas manuales

- Cada funcionalidad tiene su archivo `.http` en `docs/api/` (por ejemplo, `categorias.http`), con las peticiones de cada endpoint.
- Lo genera el agente junto con el endpoint.

## Pendiente de definir

- Filtros de los listados: se definen cuando una pantalla los necesite.
- Exportar el contrato OpenAPI con springdoc.
- Seguridad: fuera del proyecto chico. Se define para la app de presupuestos.
