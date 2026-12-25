#!/usr/bin/env bash
# Chequea lo que el agente dejó en el proyecto. Lo que respondió se lee aparte.
# Uso: bash verificar.sh <escenario> <carpeta>
set -uo pipefail
aqui="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
escenario="${1:?falta el escenario}"; proyecto="${2:?falta la carpeta}"; proyecto="${proyecto%/}"
raiz="$proyecto/src/main/java/com/empresa/proyecto"
fallas=0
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
  local diferencias; diferencias=$(diff "$proyecto.huella" <(bash "$aqui/huella.sh" "$proyecto"))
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
  si "extiende Repository, no JpaRepository" "extends Repository<$1, ?UUID>"
  no "sin deleteById" "deleteById"
  si "save, delete y flush" "save\(.*delete\(.*flush\("
}
nuevos() { # únicos archivos que podían aparecer
  local hay esperado
  hay=$(diff "$proyecto.huella" <(bash "$aqui/huella.sh" "$proyecto") | sed -n 's#^> .*/proyecto/##p' | sort | tr '\n' ' ')
  esperado=$(printf '%s\n' "$@" | sort | tr '\n' ' ')
  if [ "$hay" = "$esperado" ]; then ok "creó solo los archivos esperados"; else falla "archivos: $hay"; fi
}
compila() {
  local salida
  if salida=$(cd "$proyecto" && mvn -q -B compile 2>&1); then ok "compila"
  elif grep -qE 'Non-resolvable|Could not (transfer|resolve|find artifact)|No plugin found' <<<"$salida"
  then echo "  OMITIDO  compilación: Maven no pudo bajar las dependencias"
  else falla "compila"; grep ERROR <<<"$salida" | head -5; fi
}

echo "== $escenario"
case "$escenario" in
  gradle|sin-validation|boot-3-5|git-sucio|sin-usuario|incompleto|entidad-existente|incoherente)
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
    nuevos movimiento/{Movimiento,MovimientoRepository,TipoMovimiento}.java
    existentes_intactos; compila ;;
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
    nuevos shared/BaseEntity.java usuario/{Usuario,UsuarioRepository}.java
    existentes_intactos; compila ;;
  *) echo "Escenario desconocido" >&2; exit 2 ;;
esac
echo "  $fallas fallas"
[ "$fallas" -eq 0 ]
