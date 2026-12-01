# Descanso Eterno — DevOps y evidencias de calidad

Fecha de referencia: 1 de diciembre de 2026. Rama: `integracion-4-sprints`. Base de integración: `27284d2` más el parche QA 01 aplicado localmente. La automatización CI de este paquete queda pendiente de su primera ejecución en GitHub Actions.

## Ciclo DevOps

| Fase | Herramienta / actividad | Evidencia y estado |
|---|---|---|
| Planificar | Jira, Excel del plan ágil, cuatro sprints y 17 HU | Plan ágil disponible; criterios formales de Jira pendientes de verificar |
| Codificar | HTML, CSS, JavaScript, Java; Git | Historial original preservado; rama de integración |
| Construir | Maven, Java 17 (versión objetivo del pom.xml) | BUILD SUCCESS comunicado por el usuario tras QA 01 |
| Probar | Python API, PostgreSQL QA, Node.js | 41 comprobaciones HTTP aprobadas en ejecución local reportada; 4 pruebas JS simuladas aprobadas sobre archivos del parche |
| Integrar | GitHub Actions | Workflow incluido; primera ejecución pendiente |
| Liberar | Commit, revisión de PR y aprobación | Pendiente; no fusionar main hasta revisión |
| Desplegar | Spring Boot local, puerto 8000 habitual y 8001 QA | Instancia QA operativa según ejecución de API; no hay despliegue de producción automatizado |
| Operar y monitorizar | Logs Spring Boot, logs y artefactos de GitHub Actions | Registro local de ejecución; artefactos CI pendientes |
| Retroalimentar | Matriz de auditoría y hallazgos QA | 14 hallazgos iniciales; verificar correcciones y priorizar pendientes |

## Evidencia por historia de usuario

Cobertura de la suite existente, no certificación de todos los criterios de aceptación. La numeración reproduce la matriz preliminar del plan ágil. Los resultados corresponden a la ejecución local comunicada, no a GitHub Actions.

| Sprint | HU | Historia | Prueba API relacionada | Alcance / estado |
|---|---|---|---|---|
| 1 | CV-9 | Registrar cliente responsable | POST clients 200 y duplicado 409 | API aprobada; formulario, mapa y foto pendientes |
| 1 | CV-10 | Registrar persona fallecida | POST deceased 200; fecha futura 400 | API aprobada; interfaz pendiente |
| 1 | CV-13 | Registrar servicio funerario | POST services 200 | API aprobada; interfaz pendiente |
| 1 | CV-16 | Registrar reserva | POST reservations 200; fecha pasada y conflicto 400 | API aprobada; interfaz pendiente |
| 1 | CV-17 | Consultar reserva | Estado y respuestas con reservas; búsqueda JS | Cobertura parcial; consulta visual pendiente |
| 1 | CV-20 | Registrar pago | POST payments 200; reintento, monto y saldo verificados | API aprobada para casos ejecutados; concurrencia pendiente |
| 1 | CV-28 | Iniciar sesión | login 200/401; state 401; logout 200 | API aprobada; interfaz pendiente |
| 1 | CV-29 | Registrar usuarios | POST users 200 y login nuevo usuario | API aprobada; interfaz pendiente |
| 2 | HU05 | Consultar servicios funerarios | state y respuesta services con catálogo | Cobertura parcial; consulta visual pendiente |
| 2 | HU12 | Cambiar estado del servicio funerario | reservations/:id/status 200/400 | Transiciones probadas en reservas; confirmar criterio formal |
| 3 | HU03 | Modificar cliente responsable | PUT clients/:id 200 | API aprobada; verificar formulario |
| 3 | HU09 | Modificar reserva | PUT reservations/:id 200; conserva precio | API aprobada; verificar formulario |
| 3 | HU13 | Consultar estado del servicio funerario | Respuestas de status incluyen reserva | Cobertura parcial; consulta visual pendiente |
| 4 | HU06 | Modificar servicio funerario | PUT services/:id 200 | API aprobada; verificar edición visual |
| 4 | HU11 | Cancelar reserva | cancel 400 con pago; refund y cancel 200 | API aprobada; confirmar política de negocio |
| 4 | HU14 | Consultar historial de estados | Aserción de cuatro entradas del historial | API aprobada; consulta visual pendiente |
| 4 | HU17 | Gestionar roles y permisos | Usuario Operaciones: clientes 403; datos restringidos | Cobertura parcial; falta matriz completa de roles e interfaz |

## Cómo funciona la integración continua

Al hacer push a la rama de integración o main, o abrir/actualizar un PR hacia main, GitHub Actions prepara Java y Node.js, crea PostgreSQL 17 temporal, construye con Maven, ejecuta las pruebas JS simuladas, inicia Spring Boot en el puerto 8001, ejecuta el script API y publica registros como artefacto. La contraseña del workflow es ficticia y solo sirve para ese entorno desechable. No utiliza la base de datos local ni credenciales reales. El script original no se modifica: el workflow adapta su entrada interactiva para CI.

El workflow no realiza un despliegue de producción ni fusiona ramas. No hay pruebas de navegador real en esta automatización. El resultado de CI solo se podrá confirmar al ejecutar el workflow en GitHub. Un BUILD SUCCESS por sí solo no demuestra cobertura de pruebas unitarias; la suite de API se ejecuta por separado.

## Evidencias

- `EVIDENCIA_API_LOCAL.txt`: transcripción del último resultado compartido por el usuario. 41 líneas OK, 0 fallos en esa ejecución. La ejecución anterior falló por autenticación; se reintentó con éxito.
- `EVIDENCIA_JS_QA01.txt`: ejecución de las cuatro pruebas simuladas sobre los archivos adjuntos del parche QA 01.
- `Descanso_Eterno_Matriz_Auditoria(1).xlsx`: matriz de 83 casos, 17 historias y 14 hallazgos; conservar como documento separado. No equiparar las 41 comprobaciones HTTP con 41 casos únicos de esa matriz.
- GitHub Actions: descargar `evidencias-qa-*` cuando exista un run real.

## Pendientes y límites

Validación visual completa, pruebas de concurrencia, trazabilidad exacta de los 83 casos, criterios formales de Jira y ejecución real de CI. No declarar aprobación total ni despliegue continuo de producción. Mantener el mapa y el diseño originales. No modificar la rama main hasta la revisión final.
