# Perfil del programador — Arquitectura

## Estructura general

- Backend y frontend separados, en **un solo repositorio** (monorepo):

  ```
  /backend    → API REST en Spring Boot
  /frontend   → SPA en Angular
  /docs       → documentación, decisiones y contrato de API
  ```

- La comunicación entre front y back es **solo por la API REST**.

## Contrato de API

- **El backend define el contrato.** Lo genera springdoc-openapi a partir de los controllers y los DTOs, incluidas sus validaciones.
- El contrato se exporta a `docs/api/openapi.yaml` (desde `/v3/api-docs.yaml`) cada vez que cambia un endpoint o un DTO, y **se commitea**.
- Todo cambio en `openapi.yaml` que aparezca en un diff se revisa como un **cambio de contrato**, porque puede romper el frontend.
- El cliente TypeScript del frontend se **genera** a partir de `docs/api/openapi.yaml` y no se escribe a mano.

## Responsabilidades

- **Backend:** reglas de negocio, validaciones definitivas, persistencia y seguridad.
- **Frontend:** presentación y validaciones de usabilidad. No contiene reglas de negocio.

## Por qué

- Deja lista la API para una futura versión móvil.
- El contrato es el límite entre el agente de backend y el de frontend: ninguno adivina lo que espera el otro.
- Generar el contrato desde el backend evita mantener dos fuentes y permite que los DTOs sean records escritos a mano.

## Detalle por parte

- Backend: ver `perfil-programador-backend.md`.

## Pendiente de definir

- Despliegue: separado, o el Angular compilado servido desde Spring Boot (no cambia la arquitectura).
- Exportación automática del contrato en el build (por ahora es manual).
