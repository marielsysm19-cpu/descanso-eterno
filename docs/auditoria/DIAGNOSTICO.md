# Descanso Eterno — auditoría inicial (01/12/2026)

## Alcance y veredicto
Referencia `integracion-4-sprints` / `27284d2`. ZIP activo localizado en `Descanso_Eterno_Integracion/descanso-eterno-integrado/`. Comparación Git local y GitHub: main `d2cff2d`, integración un commit por delante, 19 archivos afectados, sin retraso. El plan Excel contiene 17 HU: 8, 2, 3, 4 por sprint. Los criterios de la matriz se derivan de las tareas del Excel: no se verificó Jira. No se modificó main ni se publicó código.

**No apto todavía según criterios de salida del usuario (sin certificación funcional).** No se dispone de Maven/PostgreSQL/Docker en el entorno de auditoría. No se ejecutó Java ni API real ni navegador real. No se verificaron los datos del equipo ni se accedió a su localhost. No se detectó pérdida de datos ni fallo P0 mediante ejecución; no es una garantía de ausencia de P0. No se asigna nota de calidad ni se afirma cumplimiento integral.

## Cambios de este bloque
- QA-01 (P1): la API anterior asignaba un ID nuevo a cada pago incluso ante una repetición idéntica dentro del saldo. Con el `requestId` opcional, el frontend conserva una clave durante un reintento y el backend consulta la clave antes de insertar, comprueba que la operación coincida y reutiliza la PK existente. Se conserva compatibilidad con clientes API antiguos sin clave; estos no tienen deduplicación por operación. Reiniciar la página o abrir otro formulario genera una nueva clave; un reintento tras pérdida de respuesta en otra sesión requiere comprobar antes los registros. No se impide realizar dos abonos legítimos del mismo monto con claves distintas.
- QA-02: doble envío público reproducido en DOM simulado. Se protege el formulario y se añade la misma semántica de clave en asistencia. La clave no cambia hasta el éxito en esa página; si se pierde la respuesta y luego se cambian los datos, se rechaza reutilizar la clave ya registrada con otro contenido.
- QA-03/04: se impide reprogramar recojos hacia el pasado o antes de la fecha de fallecimiento y modificar la fecha de muerte a una posterior a un servicio/recojo existente. Se permite actualizar el estado de un recojo vencido conservando la fecha/hora original. Estas decisiones mantienen la lógica temporal que ya existía en el alta y en las reservas. No se ha probado la consulta JDBC ni se han alterado registros históricos.
- QA-05: la búsqueda descarta coincidencias de módulos no permitidos antes de seleccionar una vista.
- QA-06: fecha de la interfaz en `America/Lima`, igual que el backend.
- QA-07: la prueba API exige puerto 8001 y confirmación explícita de BD de pruebas. El guardarraíl no inspecciona la BD conectada; el operador debe comprobar el JDBC URL antes de ejecutar.

Cambios en cuatro archivos existentes: `frontend/system.js`, `frontend/app.js`, `backend/src/main/java/com/descansoeterno/backend/integration/IntegrationApi.java`, `docs/integracion/probar_api.py`. Se añade `docs/auditoria/pruebas_frontend.cjs`, este diagnóstico y el registro de evidencia. HTML, CSS, SQL y las funciones originales `prepareClientForm` y `updateClientMap` no se cambian. Los cinco controladores legados y aportes previos se conservan. El paquete no modifica la base real, no ejecuta SQL ni instaladores y no inicia servicios.

## Pendientes relevantes
QA-08: probar seguridad real, fuerza bruta, CSRF y carga de archivos; el código usa PBKDF2 y sesiones, pero no demuestra seguridad integral. QA-09: confirmar capacidad real por catálogo versus por sala/vehículo. QA-10: confirmar política de devolución completa antes de cancelar y rol responsable. QA-11: botones de edición de registros cerrados visibles; backend rechaza. QA-12: catálogo público estático; confirmar si su dinamismo es requisito original. QA-13: frontend conserva la información previamente renderizada tras error 401 hasta navegación/recarga; revisar expiración. QA-14: medir rendimiento con registros/fotos representativos. No incorporar estas posibles mejoras como requisitos nuevos sin validación.

## Evidencia y métricas
- 83 casos registrados en el Excel de auditoría: 10 aprobados técnicos, 0 fallidos posparche en los casos ejecutados, 2 bloqueados, 71 pendientes.
- 4 pruebas reales de handlers JS en DOM simulado (no navegador); 3 verificaciones de sintaxis; 3 comprobaciones estáticas (diff, mapa, SQL). 10/10 de estas comprobaciones aprobadas, no equivale a 100% funcional.
- Baseline separado: dos peticiones HTTP públicas al enviar dos veces; reproducido antes del parche.
- 0 de 17 HU certificadas de extremo a extremo; no se puede estimar cumplimiento real solo por presencia de código.
- Script API ampliado, no ejecutado; las pruebas manuales y de concurrencia siguen pendientes.

## Aplicación y validación
Usar el script de aplicación del paquete sobre la rama indicada. El script valida commit y huellas normalizadas, crea respaldo antes de escribir, no ejecuta instaladores ni hace commit/push. No reemplazar todo el repositorio. Si hay cambios locales no equivalentes al original, el script se detiene; revisar antes de aplicar manualmente.

1. En PowerShell, desde el repositorio, `git status` y `git log -1 --oneline`.
2. Antes de arrancar el parche: `cd backend`, `mvn clean test`, `cd ..`. No tomar compilación como prueba funcional.
3. Crear en pgAdmin una **base vacía exclusivamente de pruebas**, por ejemplo `descanso_eterno_qa`, nunca sobre la base real. No eliminar ninguna base existente.
4. Abrir PowerShell nueva en repositorio y definir `$env:PORT='8001'`, `$env:DESCANSO_DB_URL='jdbc:postgresql://localhost:5432/descanso_eterno_qa'`. Comprobar nombre de BD. Ejecutar `powershell -ExecutionPolicy Bypass -File .\EJECUTAR.ps1`. Introducir credenciales de prueba solo localmente.
5. En segunda PowerShell del repositorio: `$env:DESCANSO_TEST_URL='http://127.0.0.1:8001/api/'`; `$env:DESCANSO_TEST_DB_CONFIRMED='SI'`; `py -3 .\docs\integracion\probar_api.py`. Introducir contraseña de administrador de pruebas localmente. No compartir contraseñas. El script crea datos sintéticos y no los elimina.
6. Completar el flujo visual de la matriz en `http://localhost:8001/sistema.html` y comprobar el mapa original, foto, permisos y persistencia después de reiniciar. Ejecutar `node docs/auditoria/pruebas_frontend.cjs` si Node está instalado.
7. Revisar evidencia y corregir fallos antes de integrar en main. No se requiere ejecutar los instaladores de integración.
