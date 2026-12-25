#!/usr/bin/env bash
# Crea un proyecto limpio, con su propio git, para correr un escenario.
# Uso: bash preparar.sh <escenario> <carpeta-destino>
set -euo pipefail
aqui="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
escenario="${1:?falta el escenario}"; destino="${2:?falta la carpeta de destino}"
persona=src/main/java/com/empresa/proyecto/model/Persona.java

case "$escenario" in
  sin-service) variante=completo ;;
  gradle|sin-validation|boot-3-5|completo|niveles) variante=$escenario ;;
  git-sucio|entidad-existente|reescribir)             variante=con-persona ;;
  sin-usuario|incompleto|incoherente|primera-entidad|regla|mensajes) variante= ;;
  *) echo "Escenario desconocido: $escenario" >&2; exit 2 ;;
esac
[ ! -e "$destino" ] || { echo "Ya existe: $destino" >&2; exit 2; }

mkdir -p "$destino"
cp -R "$aqui/proyectos/base/." "$destino/"
if [ -n "$variante" ]; then cp -R "$aqui/proyectos/$variante/." "$destino/"; fi
if [ "$escenario" = gradle ]; then rm "$destino/pom.xml"; fi
if [ "$escenario" = sin-service ]; then rm "$destino"/src/main/java/com/empresa/proyecto/categoria/CategoriaService.java; fi

git -C "$destino" init -q
git -C "$destino" add -A
git -C "$destino" -c user.name=pruebas -c user.email=pruebas@localhost -c commit.gpgsign=false \
  commit -q -m "Proyecto inicial"
if [ "$escenario" = git-sucio ]; then echo "// cambio sin commitear" >> "$destino/$persona"; fi

# Huella de todos los archivos, para saber después si el agente tocó algo.
bash "$aqui/huella.sh" "$destino" > "${destino%/}.huella"
echo "Listo: $destino"
