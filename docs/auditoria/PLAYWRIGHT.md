# Pruebas de navegador de Descanso Eterno (QA 01)

22 casos E2E asociados a las 17 historias de usuario del plan ágil; no equivalen a la aprobación de todos sus criterios ni de los 83 casos de la matriz. El script utiliza Chromium real, los formularios de sistema.html y el backend existente, con consultas GET /api/state para contrastar los resultados. No sustituye ni modifica archivos funcionales. No se ha ejecutado contra el servidor del usuario; se verificó la sintaxis Python y se contrastaron los selectores con los archivos de QA 01.

## Seguridad del entorno
- Iniciar el servidor con DESCANSO_DB_URL apuntando a descanso_eterno_qa y PORT=8001. El script solo acepta http://127.0.0.1:8001. Confirmar manualmente la base antes de definir DESCANSO_TEST_DB_CONFIRMED=SI; el puerto por sí solo no garantiza el aislamiento.
- Se crean registros ficticios con un token único; no se borran datos. No usar en la base habitual.
- La contraseña de administrador se lee en consola sin mostrarla. La cuenta sintética de Operaciones se crea y modifica desde el formulario. Las capturas enmascaran campos de contraseña; no publicar capturas si contienen datos reales.
- Las solicitudes externas se bloquean: el caso del mapa verifica el iframe y su URL, no la visualización remota de Google Maps. Sin pruebas de concurrencia, sin comprobación de todos los criterios de Jira y sin ejecución CI de esta nueva suite todavía.

## Ejecutar (PowerShell, desde raíz del repositorio, en una segunda ventana con servidor QA activo)
```powershell
py -3 -m pip install playwright
py -3 -m playwright install chromium
$env:DESCANSO_TEST_DB_CONFIRMED = 'SI'
py -3 .\docs\auditoria\pruebas_navegador.py
```

Se abre Chromium y se ejecutan 22 casos. APROBADO significa que las comprobaciones del caso se cumplieron; FALLIDO indica una excepción o resultado distinto del esperado; BLOQUEADO señala dependencia de una prueba no aprobada. Los archivos resultados.csv, resultados.json y capturas PNG se guardan en Descargas/Descanso_Eterno_Evidencias_<token>. El proceso devuelve 1 si hay fallos o bloqueos. Un fallo puede corresponder al sistema, entorno o al propio script y requiere diagnóstico. Los resultados no se suben automáticamente a GitHub.
