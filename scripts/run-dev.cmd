@echo off
rem Arranca ProyectaSaber en desarrollo (HTTP local en localhost:8080).
set "JAVA_HOME=C:\Program Files\Eclipse Adoptium\jdk-17.0.21.10002-hotspot"
cd /d "%~dp0.."
call mvnw.cmd spring-boot:run -Dspring-boot.run.jvmArguments="-Dmicursos.dev.httpLocal=true"
