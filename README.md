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
| `spring-rest-crud` | CRUD completo, de la tabla a los endpoints. Probada con 16 escenarios |

## Instalación

```bash
git clone https://github.com/ahumadamob/claude-skills ~/Projects/claude-skills
mkdir -p ~/.claude/skills
ln -s ~/Projects/claude-skills/skills/spring-rest-crud ~/.claude/skills/spring-rest-crud
```

Con el enlace, un `git pull` actualiza la skill. Se usa desde la carpeta de un proyecto Spring Boot:

```
/spring-rest-crud Creá la entidad Tortuga con nombre y especie, los dos String.
```

## Forma de trabajo

1. Se escriben los escenarios de prueba.
2. Se corren **sin** la skill y se anota qué hace mal el agente.
3. Se escribe la skill para corregir eso.
4. Se corren **con** la skill, y se ajusta hasta que pasen.

Cada cambio va en una rama y entra por pull request.
