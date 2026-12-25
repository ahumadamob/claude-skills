#!/usr/bin/env bash
# Lista los archivos de un proyecto con su hash, sin .git, target ni .claude.
cd "${1:?falta la carpeta}" || exit 2
find . \( -name .git -o -name target -o -name .claude \) -prune -o -type f -print | LC_ALL=C sort |
  while IFS= read -r f; do printf '%s  %s\n' "$(git hash-object "$f")" "$f"; done
