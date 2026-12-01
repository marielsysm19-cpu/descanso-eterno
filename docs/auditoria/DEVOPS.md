# Ciclo DevOps - Descanso Eterno

## Fases

| Fase | Herramienta | Actividad |
|---|---|---|
| Planificar | Jira | 4 sprints y 17 historias de usuario |
| Codificar | HTML, CSS, JS y Java | Desarrollo del sistema |
| Construir | Maven | Compilacion del backend |
| Probar | Python, Node.js y Playwright | Automatizacion de pruebas |
| Integrar | GitHub Actions | Integracion continua |
| Liberar | Git y GitHub | Control de versiones y revision |
| Desplegar | Spring Boot | Ejecucion local del sistema |
| Operar | PostgreSQL | Persistencia de informacion |
| Monitorizar | Logs y Actions | Revision de resultados |
| Retroalimentar | Auditoria QA | Deteccion y correccion de errores |

## Pipeline automatizado

```mermaid
flowchart TD
    A[Planificacion Jira] --> B[Desarrollo]
    B --> C[Commit y Push]
    C --> D[GitHub Actions]
    D --> E[Construccion Maven]
    E --> F[Pruebas JavaScript]
    F --> G[Pruebas API y PostgreSQL QA]
    G --> H[Pruebas Playwright]
    H --> I[Guardar evidencias]
    I --> J{Pruebas aprobadas?}
    J -->|Si| K[Version candidata]
    J -->|No| L[Corregir errores]
    L --> B
    K --> A

```

## Resultados

- 41 comprobaciones HTTP aprobadas.
- 4 pruebas JavaScript aprobadas.
- 22 pruebas E2E aprobadas.
- 17 historias de usuario con cobertura E2E.
- 67 comprobaciones automatizadas aprobadas.

## Evidencias

https://github.com/marielsysm19-cpu/descanso-eterno/actions/runs/46701805576

## Matriz de auditoria

- 83 casos disenados.
- 24 completamente aprobados.
- 32 parcialmente comprobados.
- 27 pendientes.

Consultar Matriz_Auditoria_Final.xlsx.

## Limitaciones

- Pruebas de concurrencia pendientes.
- Mapa verificado mediante estructura y URL.
- Integracion continua implementada.
- Sin despliegue continuo automatizado a produccion.

