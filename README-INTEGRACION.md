# Descanso Eterno — actualización sobre el Git original

**Paquete de integración, no un clon autocontenido ni una versión certificada.** Conserva el historial y las aportaciones del repositorio original. El instalador clona `https://github.com/marielsysm19-cpu/descanso-eterno.git` en una carpeta nueva y crea una rama `integracion-4-sprints` desde `d2cff2de011d9f5f29275b3d768055d3885abe31`. No envía cambios a GitHub. No modifica la versión Python/SQLite ni los datos existentes.

## 1. Instalar en Windows

Descomprime el archivo. Abre PowerShell dentro de la carpeta que contiene `INSTALAR.ps1` y ejecuta:

```powershell
powershell -ExecutionPolicy Bypass -File .\INSTALAR.ps1
```

Requisitos: Git para Windows, Python 3 (solo para aplicar el parche), conexión a GitHub. Si Git pide autenticación, usa tu cuenta. Si tienes un clon local, puedes usar `py -3 integrar.py --origen "C:\ruta\descanso-eterno" --destino "C:\ruta\descanso-eterno-integrado"`. La carpeta destino debe no existir.

## 2. Configurar la base de datos y Java

Instala JDK 17, Maven 3.9+ y PostgreSQL, o usa una base PostgreSQL dedicada existente. Comprueba `java -version`, `mvn -version` y `git --version`. En PostgreSQL (pgAdmin), crea una base vacía llamada `descanso_eterno`. No ejecutes `database/schema.sql` antiguo (MySQL). Spring inicializa la base con `integracion.sql`. Para PostgreSQL remoto, configura las variables de sesión `DESCANSO_DB_URL` y `DESCANSO_DB_USER` antes de ejecutar, con el JDBC URL y usuario correctos; exige TLS donde corresponda. No uses la base de producción ni expongas su contraseña en el repositorio.

Si ya tienes Docker Desktop, alternativa para base local de pruebas: desde la carpeta de actualización usa `docker compose up -d` después de definir `$env:DESCANSO_DB_PASSWORD` con una contraseña de pruebas. La base queda escuchando solo en localhost. No ejecutes ambas alternativas simultáneamente en el mismo puerto.

## 3. Ejecutar

```powershell
cd .\descanso-eterno-integrado
powershell -ExecutionPolicy Bypass -File .\EJECUTAR.ps1
```

El script solicita contraseña PostgreSQL y contraseña inicial del administrador (12 caracteres como mínimo). El correo por defecto es `admin@descansoeterno.pe`. Si la base ya tiene usuarios, la contraseña inicial no los cambia. No cierres PowerShell. Abre `http://127.0.0.1:8000`. Si aún está activo el servidor Python de la versión anterior, detenlo con Ctrl+C antes de iniciar esta versión.

## 4. Revisar los cambios

```powershell
git status
git log --oneline -15
git diff
```

Se preserva el HTML/CSS/JS del commit original y se modifica la persistencia y navegación. El backend usa Java 17, Spring Boot 3.5.6, JDBC y PostgreSQL. El SQL original y las clases previas permanecen en Git. Los controladores previos incompletos se aíslan bajo el perfil inactivo `legacy-no-integrado`; el nuevo controlador aplica el contrato de la interfaz y autenticación. No activar el perfil legado. No se migran datos de SQLite/localStorage/MySQL. Los roles y políticas de reservas son propuestas a validar con el equipo.

## 5. Pruebas

Con el servidor iniciado y una base de pruebas vacía, ejecuta `py -3 docs/integracion/probar_api.py` dentro del repositorio integrado. Solicita la contraseña del administrador. Genera registros sintéticos y no los elimina; no usar en producción. Completa además las pruebas visuales del archivo `docs/integracion/PRUEBAS.md`.

El alcance se obtuvo del Excel adjunto (17 HU, cuatro sprints). No hay validación de aceptación Jira ni certificación 100%: Maven/PostgreSQL no estaban disponibles en el entorno de empaquetado y no se pudo clonar directamente. Consulta `docs/PRUEBAS.md` para el estado, decisiones y límites.
