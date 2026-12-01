$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
if (!(Test-Path 'backend/pom.xml')) { throw 'Ejecuta este script dentro del repositorio generado.' }
if (!(Get-Command java -ErrorAction SilentlyContinue)) { throw 'Instala JDK 17.' }
if (!(Get-Command mvn -ErrorAction SilentlyContinue)) { throw 'Instala Apache Maven y agrégalo a PATH.' }
if (!$env:DESCANSO_DB_URL) { $env:DESCANSO_DB_URL = 'jdbc:postgresql://localhost:5432/descanso_eterno' }
if (!$env:DESCANSO_DB_USER) { $env:DESCANSO_DB_USER = 'postgres' }
function Read-Secret($prompt) {
 $s=Read-Host $prompt -AsSecureString
 $b=[Runtime.InteropServices.Marshal]::SecureStringToBSTR($s)
 try { [Runtime.InteropServices.Marshal]::PtrToStringBSTR($b) } finally { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($b) }
}
if (!$env:DESCANSO_DB_PASSWORD) { $env:DESCANSO_DB_PASSWORD=Read-Secret 'Contraseña PostgreSQL' }
if (!$env:DESCANSO_ADMIN_PASSWORD) { $env:DESCANSO_ADMIN_PASSWORD=Read-Secret 'Contraseña administrador inicial (minimo 12 caracteres)' }
$env:DESCANSO_FRONTEND = (Resolve-Path frontend).Path.Replace('\','/')
Set-Location backend
mvn spring-boot:run
if ($LASTEXITCODE -ne 0) { throw 'Maven terminó con error. Revisa el mensaje.' }
