# Descanso Eterno

Sistema web de gestion de servicios funerarios desarrollado durante cuatro sprints, con 17 historias de usuario.

![QA CI](https://github.com/marielsysm19-cpu/descanso-eterno/actions/workflows/qa-ci.yml/badge.svg?branch=main)

## Funcionalidades

- Gestion de clientes responsables.
- Registro de personas fallecidas.
- Servicios funerarios.
- Reservas y cancelaciones.
- Recojo y traslado.
- Seguimiento de servicios.
- Pagos.
- Solicitudes de asistencia.
- Usuarios, roles y permisos.
- Panel de indicadores.

## Tecnologias

| Componente | Tecnologia |
|---|---|
| Frontend | HTML, CSS y JavaScript |
| Backend | Java 17 y Spring Boot |
| Base de datos | PostgreSQL 17 |
| Construccion | Maven |
| Pruebas API | Python |
| Pruebas frontend | Node.js |
| Pruebas E2E | Playwright |
| Integracion continua | GitHub Actions |
| Planificacion | Jira |
| Control de versiones | Git y GitHub |

## Resultados de automatizacion

| Suite | Aprobadas | Fallidas |
|---|---:|---:|
| API - Python | 96 | 0 |
| JavaScript - DOM simulado | 5 | 0 |
| Playwright - E2E | 25 | 0 |
| JUnit | 5 | 0 |
| Concurrencia | 1 | 0 |
| Total | 132 | 0 |

Las pruebas E2E cubren las 17 historias de usuario.
Los resultados corresponden a las suites ejecutadas, no a todos
los criterios de aceptacion ni a los 83 casos disenados.

## Documentacion y pruebas

- [Plan agil](docs/integracion/Descanso_Eterno_Plan_Agil_CON_NOMBRES_HU%20%281%29.xlsx)
- [Matriz de auditoria](docs/auditoria/Matriz_Auditoria_Final.xlsx)
- [Ciclo DevOps](docs/auditoria/DEVOPS.md)
- [Pruebas API](docs/integracion/probar_api.py)
- [Pruebas JavaScript](docs/auditoria/pruebas_frontend.cjs)
- [Pruebas Playwright](docs/auditoria/pruebas_navegador.py)
- [Pipeline CI](.github/workflows/qa-ci.yml)
- [Resultados de GitHub Actions](https://github.com/marielsysm19-cpu/descanso-eterno/actions)

## Ejecutar el sistema

Requisitos: Java 17, Maven y PostgreSQL 17.

Crear una base de datos llamada descanso_eterno.
Desde PowerShell, ejecutar:

```powershell
powershell -ExecutionPolicy Bypass -File .\EJECUTAR.ps1
```

Introducir las credenciales solicitadas por el script.

Acceder a http://localhost:8000/sistema.html

Usuario administrador inicial: admin@descansoeterno.pe

La contrasena se establece durante la inicializacion.

## Equipo de desarrollo

Distribucion original de responsabilidades:

- Frontend: Marielsys y Michelle.
- Backend: Diego y Cesar.
- Base de datos: Rodrigo.
- Pruebas: Josema.

## Alcance de calidad

Sistema validado mediante pruebas automatizadas de API,
frontend y navegador real.

Las pruebas se ejecutan sobre una base PostgreSQL aislada.
Quedan pendientes casos adicionales de la matriz,
pruebas adicionales de concurrencia y validacion formal de criterios de Jira.

El proyecto implementa integracion continua (CI).
No incluye despliegue continuo automatizado a produccion.


## Mejoras QA03

- Documentos obligatorios: DNI, CE, pasaporte y RUC.
- Autocompletado mediante Factiliza.
- Validaciones de fechas y logica funeraria.
- Disponibilidad de recursos e inventario.
- Seguridad y registro de auditoria.
- Pruebas unitarias y de concurrencia.

[Reglas de negocio QA03](docs/auditoria/VALIDACIONES.md)

[Evidencias del pipeline aprobado](https://github.com/marielsysm19-cpu/descanso-eterno/actions/runs/46724081582)

Las 132 comprobaciones corresponden a distintas suites.
Factiliza fue simulada en CI; las consultas reales se verifican por separado.
