# claude-skills

Skills para Claude Code.

| Carpeta | Contenido |
|---|---|
| `docs/` | Perfil del programador: las decisiones de arquitectura y backend, con sus motivos |
| `skills/` | Una carpeta por skill, con su `SKILL.md` |
| `pruebas/` | Escenarios de prueba de cada skill |

## Skills

| Skill | Estado |
|---|---|
| `spring-rest-crud` | Entidad y repository probados (10 de 10 escenarios). DTOs y mapper escritos, **sin probar con agentes**. Faltan service y controller |

## Forma de trabajo

1. Se escriben los escenarios de prueba.
2. Se corren **sin** la skill y se anota qué hace mal el agente.
3. Se escribe la skill para corregir eso.
4. Se corren **con** la skill, y se ajusta hasta que pasen.

Cada cambio va en una rama y entra por pull request.
