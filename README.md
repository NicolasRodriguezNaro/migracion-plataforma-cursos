# ProyectaSaber - backend Spring Boot

Migracion incremental de la aplicacion `Web-Cursos` (Java EE + servlets) a
Spring Boot 4.2.1 con Java 17. El proyecto original queda intacto como
referencia; este proyecto usa la misma base de datos (`bd_micurso`) y el mismo
frontend (copiado a `src/main/resources/static`).

## Estructura

```
src/main/java/proyectasaber/
├─ MiCursosApplication.java
├─ controller/        Controladores REST (@RestController). Mismas rutas /api/... que los servlets
├─ service/           Logica de negocio (@Service)
├─ repository/jdbc/   Verificacion de esquema/triggers (EsquemaUtil, EsquemaVerificador)
├─ domain/            Modelo de dominio (entidades JPA, POJOs y enums)
├─ config/            Configuracion: .env, DataSource HikariCP, WebSocket, scheduling, errores, arranque
├─ security/          AuthFilter, HttpsFilter, SesionCookie, Autorizacion, CSP
├─ websocket/         OralLiveHandler (/api/sesion-oral/live)
├─ exception/         Manejo centralizado de errores de la API
└─ util/              Utilidades (ErrorUtil, LogUtil)
src/main/resources/
├─ application.yml    Puerto, context path /MiCurosSof, multipart...
└─ static/            Frontend actual (HTML, CSS, JS, imagenes)
scripts/
├─ run-dev.ps1 / run-dev.cmd   Arranque en desarrollo
└─ smoke-test.mjs              Pruebas de humo de todos los modulos
```

## Requisitos

- JDK 17 (se usa `C:\Program Files\Eclipse Adoptium\jdk-17.0.21.10002-hotspot`)
- MySQL 8.4 con la base `bd_micurso` restaurada
- No hace falta Maven instalado: el proyecto trae Maven Wrapper (`mvnw.cmd`)

## Configuracion

Copiar `.env.example` como `.env` en la raiz del proyecto y completar los datos.
El `.env` no se sube al repositorio.

Para desarrollo local por HTTP se usa:

```
DB_USER=root
DB_PASSWORD=...
APP_URL_BASE=http://localhost:8080/MiCurosSof
APP_HOSTS=localhost,127.0.0.1
HTTPS_FORCE=false
MAIL_MODE=desarrollo
```

## Ejecutar en desarrollo

```powershell
.\scripts\run-dev.ps1
```

O manualmente:

```cmd
set JAVA_HOME=C:\Program Files\Eclipse Adoptium\jdk-17.0.21.10002-hotspot
mvnw.cmd spring-boot:run -Dspring-boot.run.jvmArguments="-Dmicursos.dev.httpLocal=true"
```

Abrir: <http://localhost:8080/MiCurosSof/login.html>

La opcion `-Dmicursos.dev.httpLocal=true` solo es necesaria para permitir el
login por HTTP desde localhost; en produccion con HTTPS no se usa.

## Ejecutar el JAR empaquetado

```cmd
mvnw.cmd -DskipTests package
java -Dmicursos.dev.httpLocal=true -jar target\micursos-spring-1.0.0.jar
```

Ejecutar el JAR desde la raiz del proyecto (o desde una carpeta que contenga el
`.env` y la carpeta `uploads/`). En produccion sin `-Dmicursos.dev.httpLocal=true`,
con `HTTPS_FORCE=true` y TLS terminado en un proxy inverso de confianza
(`PROXY_TRUSTED=true`, `PROXY_LIST=<ip-del-proxy>`) o configurando `server.ssl.*`.

## Pruebas de humo

Con la aplicacion levantada (por `run-dev` o por JAR):

```cmd
node scripts\smoke-test.mjs
```

Recorre paginas estaticas, endpoints publicos, los cuatro roles demo, permisos,
cursos, evaluaciones, certificados, reportes, vistas docente/estudiante/autodidacta,
finanzas, suscripciones, pagos, webhook, el rechazo WebSocket con ticket invalido y
las validaciones de recuperacion de contrasena (`/api/recuperacion`).
No modifica datos: solo inicia y cierra sesiones. Salida esperada:
`77/77 OK, 0 fallos`. Se puede apuntar a otra URL con `BASE_URL=http://host:puerto/MiCurosSof`.

## Almacenamiento de archivos (`/uploads`)

Los PDF subidos se guardan en `./uploads` (relativo a la carpeta desde donde se
ejecuta la app). Se puede cambiar con `-Dmicursos.uploads.dir=RUTA`,
`micursos.uploads.dir` en `application.yml` o la variable `MICURSOS_UPLOADS_DIR`.
Si vienes de una instalacion anterior, copia los archivos ya subidos a esa carpeta
o apunta `micursos.uploads.dir` a la ubicacion anterior (la version con Tomcat
resolvia `uploads` relativo al webapp o `~/micursos_uploads`). El `.env` debe
tener `URL_SIGNING_KEY` (o `SECRETS_MASTER_KEY`) para que los enlaces firmados de
los recursos sean validos.

## Estado de la migracion

| Fase | Modulo | Estado |
|---|---|---|
| 1 | Infraestructura + login / usuarios / contenido | Completa |
| 2 | Cursos, contenido, modulos, temas, recursos y `/uploads` | Completa |
| 3 | Inscripciones y evaluaciones | Completa |
| 4 | Certificados, reportes y vistas docente/estudiante/autodidacta | Completa |
| 5 | Admin y roles | Completa |
| 6 | Finanzas, suscripciones, ordenes, Wompi y webhook | Completa |
| 7 | Sesion oral (WebSocket + IA) y tareas programadas | Completa |
| 8 | Pruebas de humo y empaquetado | Completa |

### Notas de entrega

- Las credenciales Wompi/Gemini de la copia SQL original estan cifradas con la
  clave maestra del equipo de origen. Si no se tiene esa `SECRETS_MASTER_KEY`,
  reingresar las credenciales en Admin -> Configuracion con la clave nueva.
- El frontend no cambio: sigue llamando a `/MiCurosSof/api/...` y
  `/MiCurosSof/api/sesion-oral/live`.
- Recuperacion de contrasena portada en `/api/recuperacion`
  (`solicitar`, `verificarCodigo`, `restablecer`) con las mismas respuestas,
  limites, ticket de un solo uso y revocacion de sesiones del servlet original.
- El proyecto original `Web-Cursos` no fue modificado.

### Migracion a Spring Data JPA (rama `feat/jpa`)

- Infraestructura JPA: `spring-boot-starter-data-jpa`, `ddl-auto=none`,
  `open-in-view=false` y zona UTC, compartiendo el mismo DataSource HikariCP.
- Modulos migrados a entidades + repositorios Spring Data JPA (mismos endpoints
  y mismas respuestas JSON que la version JDBC):
  - Contenido (`centro_ayuda`): `ContenidoAyudaInitializer` + `ContenidoAyudaRepository`.
  - Retroalimentacion de curso (`retroalimentacion_curso`): `RetroalimentacionCursoRepository`.
  - Reportes de desempeno (`reporte_desempeno`): `ReporteDesempenoService` + `ReporteDesempenoRepository`.
  - Tickets de evaluacion oral (`ticket_oral`): `TicketOralStore` como bean Spring + `TicketOralRepository`.
  - Certificados (`certificado`): `CertificadoService` + `CertificadoRepository`.
  - Configuracion del sistema/IA (`configuracion_sistema`, `configuracion_evaluacion_ia`,
    `servicio_evaluacion_ia`): `ConfiguracionSistemaService` (con `ApiKeyIAConverter`),
    `ConfiguracionEvaluacionIAService`, `ServicioEvaluacionIARepository` y
    `ServicioEvaluacionIA` como bean Spring.
  - Planes de suscripcion (`plan_suscripcion`): `PlanSuscripcionService` +
    `PlanSuscripcionRepository` (beneficios TEXT mapeados a lista).
  - Preguntas de evaluacion (`pregunta`): `PreguntaService` +
    `PreguntaRepository` (opciones TEXT en JSON mapeadas a lista).
  - Rutas de aprendizaje (`ruta_aprendizaje`, `curso_en_ruta`):
    `RutaAprendizajeService`, `CursoEnRutaService` y sus repositorios
    (altas y reordenamientos transaccionales con clave unica).
  - Sesiones (`sesion`): `SesionService` + `SesionRepository`
    (token SHA-256; se conservan las operaciones sobre la conexion JDBC en
    transacciones de recuperacion y perfil).
  - Evaluaciones (`evaluacion`, `evaluacion_escrita`, `evaluacion_oral`):
    `EvaluacionRepository` con herencia JOINED y `ContextoOral` como bean Spring.
  - Modulos y temas (`modulo`, `tema`): `ModuloService` + `ModuloRepository` y
    `TemaService` + `TemaRepository`.
  - Configuracion de pagos Wompi (`servicio_pagos_wompi`):
    `ConfiguracionPagosWompiService` + repositorio (secretos cifrados con
    `SecretoCifradoConverter`); `ServicioPagosWompi` recarga desde el servicio.
  - Control de intentos y limites (`intento_login`): `IntentoLoginService`,
    `LimiteAccionService` e `IntentoLoginRepository` (SQL nativo transaccional
    equivalente al DAO original).
  - Cursos y versiones (`curso`, `curso_version`): `CursoJpaService` +
    `CursoRepository` y `CursoVersionService` + `CursoVersionRepository`;
    `AutorizacionDAO` conserva su consulta auxiliar sobre `curso_version`.
  - Inscripciones y temas completados (`inscripcion`, `tema_completado`):
    `InscripcionJpaService` + `InscripcionRepository` y
    `TemaCompletadoRepository` (clave compuesta; altas idempotentes y triggers
    existentes).
  - Resultados de evaluacion (`resultado_evaluacion`):
    `ResultadoEvaluacionJpaService` + `ResultadoEvaluacionRepository`; las
    variantes con `Connection` conservan la transaccion JDBC de
    `SesionOralService`.
  - Recursos multimedia (`recurso_multimedia`):
    `RecursoMultimediaJpaService` + `RecursoMultimediaRepository`;
    `guardarConCuota` conserva la transaccion JDBC con bloqueo del docente y
    control de cuota.
  - Roles y permisos (`rol`, `usuario_rol`, `rol_permiso`, `permiso`):
    `RolJpaService` + `RolSistemaRepository`; el alta de usuarios internos
    conserva la transaccion JDBC y `AutorizacionDAO` mantiene la consulta
    auxiliar de colaborador academico.
  - Usuarios (`usuario`): `UsuarioJpaService` + `UsuarioRegistroRepository`
    (entidad `UsuarioRegistro` traducida a la jerarquia de dominio `Usuario`);
    las variantes con `Connection` conservan las transacciones JDBC de registro
    y perfil.
  - Perfiles (`administrador`, `docente`, `estudiante`, `autodidacta`):
    `PerfilesJpaService` + un repositorio por perfil; las actualizaciones de
    perfil y altas en registro conservan las transacciones JDBC existentes, y
    `aprobarDocente` mantiene la transaccion sobre docente y usuario.
  - Resumen global y recuperacion de contrasena (`usuario`, `curso`,
    `inscripcion`, `certificado`): `ResumenGlobalJpaService` (conteos sobre
    repositorios JPA) y `RecuperacionContrasenaJpaService` (actualizaciones
    JPQL y variantes con `Connection` para el cambio transaccional de
    contrasena y revocacion de sesiones).
  - Sesion de evaluacion oral y mensajes (`sesion_evaluacion_oral`,
    `mensaje_conversacion`): `SesionEvaluacionOralJpaService` +
    `SesionEvaluacionOralRepository` y `MensajeConversacionJpaService` +
    `MensajeConversacionRepository`; las variantes con `Connection` conservan
    los bloqueos `FOR UPDATE` y la consolidacion transaccional del flujo oral.
  - Suscripciones, pagos y facturas (`suscripcion`, `pago`, `factura`):
    `SuscripcionJpaService` + `SuscripcionRepository`, `PagoJpaService` +
    `PagoRepository` y `FacturaJpaService` + `FacturaRepository`; las variantes
    con `Connection` conservan la transaccion unica de confirmacion Wompi
    (suscripcion + pago + factura idempotente) y el alta de suscripcion en el
    registro de usuarios.
  - Autorizacion (`curso`, `curso_version`, `modulo`, `tema`, `evaluacion`,
    `pregunta`, `resultado_evaluacion`, `inscripcion`, `reporte_desempeno`,
    `recurso_multimedia`, `usuario`, `usuario_rol`): `AutorizacionJpaService`
    sobre los repositorios JPA existentes; `Autorizacion` delega en el servicio
    configurado al arranque (`AutorizacionRuntime`) y falla cerrada si no esta
    disponible.
  - Finanzas de creadores (`plan_creador`, `regla_comision`,
    `perfil_financiero_creador`, `suscripcion_creador`,
    `pago_suscripcion_creador`, `metodo_pago_creador`, `orden`,
    `orden_detalle`, `pago_orden`, `movimiento_creador`, `liquidacion`,
    `auditoria_evento`, `evento_wompi`, `configuracion_pagos_terceros`):
    `FinanzasJpaService` + un repositorio Spring Data JPA por entidad; las
    variantes con `Connection` conservan las transacciones JDBC de ordenes,
    suscripciones, liquidaciones y webhooks, y los bloqueos `FOR UPDATE`.
- Todos los DAOs fueron migrados a Spring Data JPA; en `repository/jdbc` solo
  quedan `EsquemaUtil` y `EsquemaVerificador` (verificacion de esquema/triggers).
- Actualizacion a Spring Boot 4.2.1 (rama `feat/spring-boot-4`):
  - `spring-boot-starter-web` -> `spring-boot-starter-webmvc`; se retiro
    `spring-boot-starter-test` (no hay pruebas JUnit en el proyecto).
  - `ErrorPage`/`ErrorPageRegistrar` movidos a
    `org.springframework.boot.web.error`.
  - `server.error.whitelabel.enabled` -> `spring.web.error.whitelabel.enabled`.
  - Dependencias gestionadas: Spring Framework 7.1.1, Hibernate ORM 7.4.18,
    Spring Data JPA 4.2.1 y Tomcat embebido de Spring Boot 4.2.1; se mantienen
    Java 17 y las versiones externas (MySQL Connector 8.4.0, OpenPDF 1.3.30,
    ZXing 3.5.2).
  - Validado con 70/70 endpoints, smoke 77/77, pruebas de escritura y
    restauracion de BD. `@Temporal` de JPA 3.2 genera avisos de deprecacion
    de Hibernate 7 (no bloqueantes; pendiente migrar fechas a `java.time`).
- Verificacion de cada incremento: `mvnw package`, smoke test `77/77 OK` y
  comparacion de respuestas contra la version JDBC.
- `main` (tag `v1.0.0-jdbc`) conserva la version estable con JDBC.
