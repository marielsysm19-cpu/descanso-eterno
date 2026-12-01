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

- 96 comprobaciones HTTP aprobadas.
- 5 pruebas JavaScript aprobadas.
- 25 pruebas E2E aprobadas.
- 17 historias de usuario con cobertura E2E.
- 5 pruebas JUnit aprobadas.
- 1 prueba de concurrencia aprobada.
- 132 comprobaciones automatizadas aprobadas.

## Evidencias

https://github.com/marielsysm19-cpu/descanso-eterno/actions/runs/46724081582

## Matriz de auditoria historica QA01

- 83 casos disenados.
- 24 completamente aprobados.
- 32 parcialmente comprobados.
- 27 pendientes.

Consultar Matriz_Auditoria_Final.xlsx.

## Limitaciones

- Concurrencia basica aprobada; quedan escenarios adicionales.
- Mapa verificado mediante estructura y URL.
- Integracion continua implementada.
- Sin despliegue continuo automatizado a produccion.

