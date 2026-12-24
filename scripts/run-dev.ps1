# Arranca ProyectaSaber en desarrollo (HTTP local en localhost:8080).
# Uso: .\scripts\run-dev.ps1
$ErrorActionPreference = "Stop"

$jdk = "C:\Program Files\Eclipse Adoptium\jdk-17.0.21.10002-hotspot"
if (Test-Path $jdk) { $env:JAVA_HOME = $jdk }

$raiz = Split-Path -Parent $PSScriptRoot
Set-Location $raiz

Write-Host "Iniciando ProyectaSaber (Spring Boot) en http://localhost:8080/MiCurosSof/login.html"
& "$raiz\mvnw.cmd" spring-boot:run "-Dspring-boot.run.jvmArguments=-Dmicursos.dev.httpLocal=true"
