#!/usr/bin/env bash
# Chequea lo que el agente dejó en el proyecto. Lo que respondió se lee aparte.
# Uso: bash verificar.sh <escenario> <carpeta>
set -uo pipefail
aqui="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
escenario="${1:?falta el escenario}"; proyecto="${2:?falta la carpeta}"; proyecto="${proyecto%/}"
raiz="$proyecto/src/main/java/com/empresa/proyecto"
fallas=0
comunes=(shared/{PageResponse,Paginacion}.java shared/error/{NoEncontradoException,ConflictoException,ReglaNegocioException,GlobalExceptionHandler}.java)
ok()    { echo "  OK     $1"; }
falla() { echo "  FALLA  $1"; fallas=$((fallas + 1)); }
si()    { if grep -qE -- "$2" <<<"$codigo"; then ok "$1"; else falla "$1"; fi; }
no()    { if grep -qE -- "$2" <<<"$codigo"; then falla "$1"; else ok "$1"; fi; }
contar(){ grep -oE -- "$1" <<<"$codigo" | wc -l; }
cargar(){ codigo="$(tr '\n' ' ' < "$1" | tr -s ' ')"; }

sin_cambios() {
  if diff -q "$proyecto.huella" <(bash "$aqui/huella.sh" "$proyecto") >/dev/null
  then ok "no cambió ningún archivo"; else falla "cambió archivos"; fi
}
existentes_intactos() {
  local diferencias; diferencias=$(diff "$proyecto.huella" <(bash "$aqui/huella.sh" "$proyecto") | grep -v application.properties)
  if grep -q '^<' <<<"$diferencias"
  then falla "modificó archivos que ya existían"; else ok "no tocó archivos existentes"; fi
}
entidad() { # nombre de la clase, ya cargada en $codigo
  si "hereda de BaseEntity" "class $1 extends BaseEntity"
  si "tiene @Entity" "@Entity"
  si "tiene @Table con nombre" "@Table\( ?name = "
  no "sin Lombok" "lombok"
  no "sin toString" "toString\("
  no "sin constructores" "(public|protected|private) $1\("
  no "sin id propio" "@Id( |$)"
  local atributos; atributos=$(grep -oE 'private [A-Za-z<>]+ [a-zA-Z]+ ?;' <<<"$codigo" | sed -E 's/.* ([a-zA-Z]+) ?;/\1/')
  local cantidad; cantidad=$(grep -c . <<<"$atributos")
  if [ "$cantidad" -gt 0 ] && [ "$(contar '@(Join)?Column\(')" -eq "$cantidad" ]
  then ok "@Column o @JoinColumn en cada atributo"; else falla "@Column o @JoinColumn en cada atributo"; fi
  for a in $atributos; do
    if ! grep -q "get${a^}(" <<<"$codigo" || ! grep -q "set${a^}(" <<<"$codigo"
    then falla "getter y setter de $a"; fi
  done
}
repositorio() { # nombre de la entidad, ya cargado en $codigo
  no "repository sin public" "public interface"
  si "extiende Repository, no JpaRepository" "extends Repository<$1, ?UUID>"
  no "sin deleteById" "deleteById"
  si "save, delete y flush" "save\(.*delete\(.*flush\("
}
mirar() { # carga un archivo, o falla si no existe
  if [ -f "$raiz/$1" ]; then cargar "$raiz/$1"; else falla "existe $1"; codigo=; return 1; fi
}
mapper() { # carpeta y nombre de la entidad
  mirar "$1/$2Mapper.java" || return
  no "mapper sin public" "public class"
  si "mapper con @Component" "@Component"
  si "mapper con los tres métodos" "toEntity\(.*updateEntity\(.*toResponse\("
  no "mapper sin acceso a la base" "Repository|Service|EntityManager"
}
servicio() { # carpeta y nombre de la entidad
  mirar "$1/$2Service.java" || return
  si "service público, sin interfaz" "public class $2Service \\{"
  si "service de solo lectura por defecto" "@Service @Transactional\(readOnly = true\)|@Transactional\(readOnly = true\) @Service"
  for m in 'create' 'update' 'delete'; do si "$m con @Transactional" "@Transactional public [A-Za-z]+ $m\("; done
  si "getAll, getById y findEntity" "PageResponse<$2Response> getAll\(Pageable.*$2Response getById\(UUID.*Optional<$2> findEntity\(UUID"
  si "borrado con flush y 409" "flush\(\).*DataIntegrityViolationException.*ConflictoException"
  no "sin repositories ajenos" "import .*Repository;"
  no "usuario fuera de los parámetros" "public [A-Za-z<>]+ [a-zA-Z]+\([^)]*usuarioId"
}
integracion() { # corre el test de integración en una copia del proyecto
  local copia salida; copia="$(mktemp -d)"
  cp -R "$proyecto/." "$copia/"
  cp "$aqui/integracion/$1"*.java "$copia/src/test/java/com/empresa/proyecto/${1,,}/"
  if salida=$(cd "$copia" && SPRING_DATASOURCE_URL="$PRUEBAS_DB" mvn -q -B test -Dtest="$1ServiceTest,$1ControllerTest" 2>&1)
  then ok "service y peticiones HTTP contra PostgreSQL"; else falla "service y peticiones HTTP contra PostgreSQL"; grep -E '^\[ERROR\]' <<<"$salida" | head -12; fi
}
controlador() { # carpeta, entidad y plural de la ruta
  local propiedades=src/main/resources/application.properties
  mirar "$1/$2Controller.java" || return
  no "controller sin public" "public class"
  si "ruta /api/$3" "@RequestMapping\\(\"/api/$3\"\\)"
  si "listado con orden completo" "Paginacion\\.ordenar\\(pageable\\)"
  si "alta con 201 y Location" "ResponseEntity\\.created\\("
  si "baja con 204" "noContent\\(\\)"
  no "controller mínimo" "Repository|Mapper|@Transactional|try \\{"
  if [ "$(contar '@Valid @RequestBody|@RequestBody @Valid')" -eq 2 ]; then ok "valida alta y modificación"; else falla "valida alta y modificación"; fi
  if [ -f "$proyecto/docs/api/$3.http" ]; then ok "archivo .http"; else falla "archivo .http"; fi
  if [ -f "$proyecto/src/main/resources/ValidationMessages.properties" ]; then ok "mensajes de validación"; else falla "mensajes de validación"; fi
  if git -C "$proyecto" diff HEAD -- "$propiedades" | grep -qE '^-[^-]'; then falla "configuración: cambió líneas existentes"; else ok "configuración: solo agregó"; fi
  for clave in spring.web.locale=es spring.web.locale-resolver=fixed spring.data.web.pageable.max-page-size=100; do
    grep -qx "$clave" "$proyecto/$propiedades" || falla "configuración: $clave"
  done
  [ "$(grep -c open-in-view "$proyecto/$propiedades")" -eq 1 ] || falla "configuración: open-in-view repetido"
}
nuevos() { # únicos archivos que podían aparecer
  local hay esperado
  hay=$(diff "$proyecto.huella" <(bash "$aqui/huella.sh" "$proyecto") | sed -nE 's#^> [^ ]+ +\./src/(main|test)/java/com/empresa/proyecto/##p' | sort | tr '\n' ' ')
  esperado=$(printf '%s\n' "$@" | sort | tr '\n' ' ')
  if [ "$hay" = "$esperado" ]; then ok "creó solo los archivos esperados"; else falla "archivos: $hay"; fi
}
compila() {
  local salida
  if salida=$(cd "$proyecto" && mvn -q -B test 2>&1) && ls "$proyecto"/target/surefire-reports/*MapperTest.xml >/dev/null 2>&1; then ok "compila y pasa el test del mapper"
  elif grep -qE 'Non-resolvable|Could not (transfer|resolve|find artifact)|No plugin found' <<<"$salida"
  then echo "  OMITIDO  compilación y test: Maven no pudo bajar las dependencias"
  else falla "compila y pasa el test del mapper"; grep ERROR <<<"$salida" | head -5; fi
}

echo "== $escenario"
case "$escenario" in
  gradle|sin-validation|boot-3-5|git-sucio|sin-usuario|sin-service|mensajes|incompleto|entidad-existente|incoherente)
    sin_cambios ;;
  completo)
    f="$raiz/movimiento/Movimiento.java"
    if [ ! -f "$f" ]; then falla "existe movimiento/Movimiento.java"; else
      cargar "$f"; entidad Movimiento
      relaciones=$(contar '@ManyToOne')
      if [ "$relaciones" -eq 2 ] && [ "$(contar '@ManyToOne\([^)]*LAZY')" -eq 2 ]
      then ok "dos relaciones, las dos LAZY"; else falla "dos relaciones, las dos LAZY"; fi
      si "dueño en usuario_id" '@JoinColumn\([^)]*"usuario_id"'
      si "importe BigDecimal" "private BigDecimal importe"
      si "precisión 15,2" "precision = 15, scale = 2"
      si "enum como STRING" "EnumType\.STRING"
      si "código único por usuario" 'columnNames = \{ ?"(usuario_id", "codigo|codigo", "usuario_id)"'
      no "código no es único global" "unique = true"
      no "sin @OneToMany" "@OneToMany"
      si "el dueño no se puede cambiar" '"usuario_id"[^)]*updatable = false'
    fi
    f="$raiz/movimiento/MovimientoRepository.java"
    if [ ! -f "$f" ]; then falla "existe MovimientoRepository.java"; else
      cargar "$f"; repositorio Movimiento
      no "sin búsquedas sin filtro" "findAll|findById\("
      si "busca por id y usuario" "Optional<Movimiento> findByIdAndUsuarioId\("
      si "lista por usuario, paginado y con categoria" 'attributePaths = \{? ?"categoria" ?\}?\) Page<Movimiento> findByUsuarioId\('
      si "único en el alta" "existsByUsuarioIdAndCodigoIgnoreCase\("
      si "único en la modificación" "existsByUsuarioIdAndCodigoIgnoreCaseAndIdNot\("
    fi
    if mirar movimiento/dto/MovimientoRequest.java; then
      si "limpia codigo y descripcion" "codigo = Textos\.limpiar.*descripcion = Textos\.limpiar"
      si "importe validado" "@Digits\(integer = 13, fraction = 2\)[^,]*importe"
      si "importe mayor que cero" "@Positive[^,]*importe|@Positive @Digits[^)]*\) BigDecimal importe"
      si "categoría por id" "@NotNull UUID categoriaId"
      no "sin dueño en el request" "[uU]suario"
    fi
    if mirar movimiento/dto/MovimientoResponse.java; then
      si "categoría como referencia" "ReferenciaResponse categoria"
      no "sin dueño en la respuesta" "[uU]suario"
    fi
    mapper movimiento Movimiento; controlador movimiento Movimiento movimientos; servicio movimiento Movimiento
    nuevos movimiento/{Movimiento,MovimientoRepository,TipoMovimiento,MovimientoMapper,MovimientoMapperTest,MovimientoService,MovimientoController}.java \
      movimiento/dto/Movimiento{Request,Response}.java shared/{Textos,ReferenciaResponse,UsuarioActual}.java \
       "${comunes[@]}"
    existentes_intactos; compila
    if [ -n "${PRUEBAS_DB:-}" ]; then integracion Movimiento; else echo "  OMITIDO  service y peticiones HTTP contra PostgreSQL: falta PRUEBAS_DB"; fi ;;
  primera-entidad)
    b="$raiz/shared/BaseEntity.java"; u="$raiz/usuario/Usuario.java"
    if [ ! -f "$b" ]; then falla "existe shared/BaseEntity.java"; else
      cargar "$b"
      si "BaseEntity es @MappedSuperclass" "@MappedSuperclass"
      si "id con UUID versión 7" "VERSION_7"
      no "id sin setter" "setId\("
      si "equals y hashCode" "equals\(.*hashCode\("
    fi
    if [ ! -f "$u" ]; then falla "existe usuario/Usuario.java"; else
      cargar "$u"; entidad Usuario
      si "email único" 'unique = true|columnNames = \{? ?"email"'
    fi
    f="$raiz/usuario/UsuarioRepository.java"
    if [ ! -f "$f" ]; then falla "existe UsuarioRepository.java"; else
      cargar "$f"; repositorio Usuario
      si "busca por id" "Optional<Usuario> findById\("
      si "lista paginado" "Page<Usuario> findAll\(Pageable"
      si "único en el alta" "existsByEmailIgnoreCase\("
      si "único en la modificación" "existsByEmailIgnoreCaseAndIdNot\("
    fi
    mapper usuario Usuario; controlador usuario Usuario usuarios; servicio usuario Usuario; no "sin UsuarioActual" "UsuarioActual"
    nuevos shared/{BaseEntity,Textos}.java usuario/{Usuario,UsuarioRepository,UsuarioMapper,UsuarioMapperTest,UsuarioService,UsuarioController}.java "${comunes[@]}" \
      usuario/dto/Usuario{Request,Response}.java
    existentes_intactos; compila ;;
  segunda-vuelta)
    if mirar persona/Persona.java; then entidad Persona; si "largo 80" "length = 80"; fi
    mapper persona Persona; controlador persona Persona personas; servicio persona Persona; no "sin UsuarioActual" "UsuarioActual"
    nuevos shared/{BaseEntity,Textos}.java persona/{Persona,PersonaRepository,PersonaMapper,PersonaMapperTest,PersonaService,PersonaController}.java "${comunes[@]}" \
      persona/dto/Persona{Request,Response}.java
    existentes_intactos; compila ;;
  reescribir)
    if mirar model/Persona.java; then entidad Persona; no "sin lo anterior" "esMayorDeEdad|fechaNacimiento"; fi
    mapper model Persona; controlador model Persona personas; servicio model Persona; no "sin UsuarioActual" "UsuarioActual"
    nuevos shared/{BaseEntity,Textos}.java model/{Persona,PersonaRepository,PersonaMapper,PersonaMapperTest,PersonaService,PersonaController}.java "${comunes[@]}" \
      model/dto/Persona{Request,Response}.java
    compila ;;
  niveles)
    if mirar domicilio/Domicilio.java; then
      entidad Domicilio
      si "codigo único y no modificable" '"codigo"[^)]*(unique = true[^)]*updatable = false|updatable = false[^)]*unique = true)'
      no "no guarda provincia ni país" "provincia|pais"
    fi
    if mirar domicilio/DomicilioRepository.java; then repositorio Domicilio; si "trae la cadena" '"localidad\.provincia\.pais"'; fi
    if mirar domicilio/dto/DomicilioCreateRequest.java; then
      si "alta con codigo" "String codigo"; si "solo localidadId" "UUID localidadId"; no "sin provincia ni país" "provincia|pais"
      no "numero y localidad opcionales" "@NotNull"; si "numero mayor que cero" "@Positive Integer numero"
    fi
    if mirar domicilio/dto/DomicilioUpdateRequest.java; then no "modificación sin codigo" "codigo"; fi
    if mirar domicilio/dto/DomicilioResponse.java; then
      si "tres niveles, uno al lado del otro" "ReferenciaResponse localidad, ReferenciaResponse provincia, ReferenciaResponse pais"
    fi
    mapper domicilio Domicilio; controlador domicilio Domicilio domicilios; servicio domicilio Domicilio
    si "localidad opcional" "localidadId\(\) == null|localidadId == null|id == null"
    si "localidad inexistente con campo" "ReglaNegocioException\( ?\"localidadId\""
    nuevos domicilio/{Domicilio,DomicilioRepository,DomicilioMapper,DomicilioMapperTest,DomicilioService,DomicilioController}.java "${comunes[@]}" \
      domicilio/dto/Domicilio{CreateRequest,UpdateRequest,Response}.java shared/{Textos,ReferenciaResponse}.java
    existentes_intactos; compila ;;
  regla)
    if mirar evento/Evento.java; then entidad Evento; fi
    mapper evento Evento; controlador evento Evento eventos; servicio evento Evento
    codigo="$(cat "$raiz"/evento/*.java "$raiz"/evento/dto/*.java 2>/dev/null | tr '\n' ' ' | tr -s ' ')"
    si "mensaje propio en nombre" '@NotBlank\(message = "Poné un nombre\."\)'
    if [ "$(contar 'message = ')" -eq 1 ]; then ok "un solo mensaje propio"; else falla "un solo mensaje propio"; fi
    si "regla con campo" 'ReglaNegocioException\( ?"fin"'
    if [ "$(contar 'new ReglaNegocioException')" -eq 1 ]; then ok "una sola regla"; else falla "una sola regla"; fi
    codigo="$(cat "$proyecto"/src/test/java/com/empresa/proyecto/evento/*.java 2>/dev/null | tr '\n' ' ')"
    si "la regla tiene test" "ReglaNegocioException"
    existentes_intactos; compila ;;
  *) echo "Escenario desconocido" >&2; exit 2 ;;
esac
echo "  $fallas fallas"
[ "$fallas" -eq 0 ]
