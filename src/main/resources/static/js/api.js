// ============================================
// ProyectaSaber - API Helper
// Funciones para comunicar con los Servlets
// ============================================

const API_BASE = '/MiCurosSof/api';

const API = {
    // ---- USUARIOS ----
    async login(email, contrasena) {
        const params = new URLSearchParams({ accion: 'login', email, contrasena });
        const res = await fetch(`${API_BASE}/usuarios`, {
            method: 'POST', body: params, credentials: 'same-origin'
        });
        return res.json();
    },

    async sesionActual() {
        const res = await fetch(`${API_BASE}/usuarios?accion=sesionActual`, {
            credentials: 'same-origin'
        });
        return res.json();
    },

    async crearUsuario(data) {
        const params = new URLSearchParams(data);
        const res = await fetch(`${API_BASE}/usuarios`, { method: 'POST', body: params });
        return res.json();
    },

    async listarUsuarios() {
        const res = await fetch(`${API_BASE}/usuarios`);
        return res.json();
    },

    async eliminarUsuario(id) {
        const res = await fetch(`${API_BASE}/usuarios?id=${id}`, { method: 'DELETE' });
        return res.json();
    },

    // ---- CURSOS ----
    async listarCursos() {
        const res = await fetch(`${API_BASE}/cursos`);
        return res.json();
    },

    async buscarCurso(id, versionId) {
        const url = versionId
            ? `${API_BASE}/cursos?id=${id}&versionId=${versionId}`
            : `${API_BASE}/cursos?id=${id}`;
        const res = await fetch(url);
        return res.json();
    },

    async crearCurso(data) {
        const params = new URLSearchParams(data);
        const res = await fetch(`${API_BASE}/cursos`, { method: 'POST', body: params });
        return res.json();
    },

    async actualizarCurso(data) {
        const params = new URLSearchParams({ accion: 'actualizarCurso', ...data });
        const res = await fetch(`${API_BASE}/cursos`, { method: 'POST', body: params });
        return res.json();
    },

    async buscarCursosDocente(docenteId) {
        const res = await fetch(`${API_BASE}/cursos?docenteId=${docenteId}`);
        return res.json();
    },

    async cursosAsignados() {
        const res = await fetch(`${API_BASE}/cursos?accion=asignados`);
        return res.json();
    },

    async cursosPendientes() {
        const res = await fetch(`${API_BASE}/admin?accion=cursosPendientes`);
        return res.json();
    },

    async aprobarCurso(id) {
        const params = new URLSearchParams({ accion: 'aprobarCurso', cursoVersionId: id });
        const res = await fetch(`${API_BASE}/admin`, { method: 'POST', body: params });
        return res.json();
    },

    async rechazarCurso(id) {
        const params = new URLSearchParams({ accion: 'rechazarCurso', cursoVersionId: id });
        const res = await fetch(`${API_BASE}/admin`, { method: 'POST', body: params });
        return res.json();
    },

    // ---- MODULOS ----
    async listarModulos(versionId) {
        const res = await fetch(`${API_BASE}/cursos?accion=modulos&versionId=${versionId}`);
        return res.json();
    },

    async crearModulo(data) {
        const params = new URLSearchParams({ accion: 'crearModulo', ...data });
        const res = await fetch(`${API_BASE}/cursos`, { method: 'POST', body: params });
        return res.json();
    },

    async actualizarModulo(data) {
        const params = new URLSearchParams({ accion: 'actualizarModulo', ...data });
        const res = await fetch(`${API_BASE}/cursos`, { method: 'POST', body: params });
        return res.json();
    },

    async eliminarModulo(id) {
        const res = await fetch(`${API_BASE}/cursos?tipo=modulo&id=${id}`, { method: 'DELETE' });
        return res.json();
    },

    // ---- TEMAS ----
    async listarTemas(moduloId) {
        const res = await fetch(`${API_BASE}/cursos?accion=temas&moduloId=${moduloId}`);
        return res.json();
    },

    async crearTema(data) {
        const params = new URLSearchParams({ accion: 'crearTema', ...data });
        const res = await fetch(`${API_BASE}/cursos`, { method: 'POST', body: params });
        return res.json();
    },

    async actualizarTema(data) {
        const params = new URLSearchParams({ accion: 'actualizarTema', ...data });
        const res = await fetch(`${API_BASE}/cursos`, { method: 'POST', body: params });
        return res.json();
    },

    async eliminarTema(id) {
        const res = await fetch(`${API_BASE}/cursos?tipo=tema&id=${id}`, { method: 'DELETE' });
        return res.json();
    },

    // ---- RECURSOS ----
    async listarRecursos(temaId) {
        const res = await fetch(`${API_BASE}/cursos?accion=recursos&temaId=${temaId}`);
        return res.json();
    },

    async subirRecurso(data) {
        const params = new URLSearchParams({ accion: 'subirRecurso', ...data });
        const res = await fetch(`${API_BASE}/cursos`, { method: 'POST', body: params });
        return res.json();
    },

    async subirRecursoArchivo(formData) {
        const res = await fetch(`${API_BASE}/cursos`, { method: 'POST', body: formData });
        return res.json();
    },

    async guardarTemaCompleto(formData) {
        const res = await fetch(`${API_BASE}/cursos`, { method: 'POST', body: formData });
        return res.json();
    },

    async eliminarRecurso(id) {
        const res = await fetch(`${API_BASE}/cursos?tipo=recurso&id=${id}`, { method: 'DELETE' });
        return res.json();
    },

    // ---- CURSO VERSIONES ----
    async listarCursoVersiones(cursoId) {
        const res = await fetch(`${API_BASE}/cursos?accion=versiones&cursoId=${cursoId}`);
        return res.json();
    },

    async obtenerVersionEditable(cursoId) {
        const res = await fetch(`${API_BASE}/cursos?accion=versionEditable&cursoId=${cursoId}`);
        return res.json();
    },

    async crearNuevaVersion(cursoId) {
        const params = new URLSearchParams({ accion: 'crearNuevaVersion', cursoId });
        const res = await fetch(`${API_BASE}/cursos`, { method: 'POST', body: params });
        return res.json();
    },

    async enviarCursoARevision(cursoVersionId) {
        const params = new URLSearchParams({ accion: 'enviarRevision', cursoVersionId });
        const res = await fetch(`${API_BASE}/cursos`, { method: 'POST', body: params });
        return res.json();
    },

    async desactivarCurso(id) {
        const params = new URLSearchParams({ accion: 'desactivarCurso', id });
        const res = await fetch(`${API_BASE}/cursos`, { method: 'POST', body: params });
        return res.json();
    },

    async activarCurso(id) {
        const params = new URLSearchParams({ accion: 'activarCurso', id });
        const res = await fetch(`${API_BASE}/cursos`, { method: 'POST', body: params });
        return res.json();
    },

    async buscarCursoVersion(id) {
        const res = await fetch(`${API_BASE}/cursos?accion=buscarVersion&id=${id}`);
        return res.json();
    },

    // ---- INSCRIPCIONES ----
    async inscribir(estudianteId, idCursoVersion) {
        const params = new URLSearchParams({ accion: 'inscribir', estudianteId, idCursoVersion });
        const res = await fetch(`${API_BASE}/inscripciones`, { method: 'POST', body: params });
        return res.json();
    },

    async verificarInscripcion(estudianteId, idCursoVersion) {
        const res = await fetch(`${API_BASE}/inscripciones?estudianteId=${estudianteId}&idCursoVersion=${idCursoVersion}`);
        return res.json();
    },

    async misInscripciones(estudianteId) {
        const res = await fetch(`${API_BASE}/inscripciones?estudianteId=${estudianteId}`);
        return res.json();
    },

    async listarInscripcionesPorCurso(idCursoVersion) {
        const res = await fetch(`${API_BASE}/inscripciones?idCursoVersion=${idCursoVersion}`);
        return res.json();
    },

    async obtenerStats(estudianteId) {
        const res = await fetch(`${API_BASE}/inscripciones?accion=stats&estudianteId=${estudianteId}`);
        return res.json();
    },

    async obtenerTemasCompletados(idInscripcion) {
        const res = await fetch(`${API_BASE}/inscripciones?accion=temasCompletados&idInscripcion=${idInscripcion}`);
        return res.json();
    },

    async completarTema(idInscripcion, idTema, totalTemas) {
        const params = new URLSearchParams({ accion: 'completarTema', idInscripcion, idTema, totalTemas });
        const res = await fetch(`${API_BASE}/inscripciones`, { method: 'POST', body: params });
        return res.json();
    },

    // ---- EVALUACIONES ----
    async listarEvaluaciones(temaId) {
        const res = await fetch(`${API_BASE}/evaluaciones?accion=porTema&temaId=${temaId}`);
        return res.json();
    },

    async crearEvaluacion(data) {
        const params = new URLSearchParams(data);
        const res = await fetch(`${API_BASE}/evaluaciones`, { method: 'POST', body: params });
        return res.json();
    },

    async crearPregunta(data) {
        const params = new URLSearchParams({ accion: 'crearPregunta', ...data });
        const res = await fetch(`${API_BASE}/evaluaciones`, { method: 'POST', body: params });
        return res.json();
    },

    async listarEvaluacionesPorCurso(cursoId) {
        const res = await fetch(`${API_BASE}/evaluaciones?accion=porCurso&cursoVersionId=${cursoId}`);
        return res.json();
    },

    async buscarEvaluacion(id) {
        const res = await fetch(`${API_BASE}/evaluaciones?id=${id}`);
        return res.json();
    },

    async listarPreguntas(evaluacionId, incluirRespuesta) {
        const url = incluirRespuesta
            ? `${API_BASE}/evaluaciones?preguntasDe=${evaluacionId}&incluirRespuesta=true`
            : `${API_BASE}/evaluaciones?preguntasDe=${evaluacionId}`;
        const res = await fetch(url);
        return res.json();
    },

    async calificarEvaluacion(evaluacionId, respuestas) {
        const params = new URLSearchParams({ accion: 'calificar', evaluacionId });
        Object.keys(respuestas).forEach(pid => {
            params.append('resp_' + pid, respuestas[pid]);
        });
        const res = await fetch(`${API_BASE}/evaluaciones`, { method: 'POST', body: params });
        return res.json();
    },

    async obtenerConfiguracionIA(evaluacionOralId) {
        const res = await fetch(`${API_BASE}/evaluaciones?accion=configuracionIA&evaluacionOralId=${evaluacionOralId}`);
        return res.json();
    },

    async guardarConfiguracionIA(data) {
        const params = new URLSearchParams({ accion: 'guardarConfiguracionIA', ...data });
        const res = await fetch(`${API_BASE}/evaluaciones`, { method: 'POST', body: params });
        return res.json();
    },

    async eliminarConfiguracionIA(id) {
        const params = new URLSearchParams({ accion: 'eliminarConfiguracionIA', id });
        const res = await fetch(`${API_BASE}/evaluaciones`, { method: 'POST', body: params });
        return res.json();
    },

    async generarPromptIA(id) {
        const res = await fetch(`${API_BASE}/evaluaciones?accion=generarPromptIA&id=${id}`);
        return res.json();
    },

    // ---- DOCENTE ----
    async obtenerPerfilDocente(id) {
        const res = await fetch(`${API_BASE}/docente?accion=perfil&id=${id}`);
        return res.json();
    },

    async actualizarPerfilDocente(data) {
        const params = new URLSearchParams({ accion: 'actualizarPerfil', ...data });
        const res = await fetch(`${API_BASE}/docente`, { method: 'POST', body: params });
        return res.json();
    },

    async misReportesDocente(docenteId) {
        const res = await fetch(`${API_BASE}/docente?accion=reportes&docenteId=${docenteId}`);
        return res.json();
    },

    async oralesPendientes() {
        const res = await fetch(`${API_BASE}/docente?accion=oralesPendientes`);
        return res.json();
    },

    async revisarOral(resultadoId, nota) {
        const params = new URLSearchParams({ accion: 'revisarOral', resultadoId, nota });
        const res = await fetch(`${API_BASE}/docente`, { method: 'POST', body: params });
        return res.json();
    },

    async estadisticasDocente(docenteId) {
        const res = await fetch(`${API_BASE}/docente?accion=estadisticas&docenteId=${docenteId}`);
        return res.json();
    },

    async obtenerResumenReporteDocente(id) {
        const res = await fetch(`${API_BASE}/docente?accion=resumenReporte&id=${id}`);
        return res.json();
    },

    // ---- AUTODIDACTA ----
    async listarRutas(autodidactaId) {
        const res = await fetch(`${API_BASE}/autodidacta?accion=rutas&autodidactaId=${autodidactaId}`);
        return res.json();
    },

    async obtenerRuta(id) {
        const res = await fetch(`${API_BASE}/autodidacta?accion=ruta&id=${id}`);
        return res.json();
    },

    async cursosDisponiblesRuta() {
        const res = await fetch(`${API_BASE}/autodidacta?accion=cursosDisponibles`);
        return res.json();
    },

    async crearRuta(data) {
        const params = new URLSearchParams({ accion: 'crearRuta', ...data });
        const res = await fetch(`${API_BASE}/autodidacta`, { method: 'POST', body: params });
        return res.json();
    },

    async actualizarRuta(data) {
        const params = new URLSearchParams({ accion: 'actualizarRuta', ...data });
        const res = await fetch(`${API_BASE}/autodidacta`, { method: 'POST', body: params });
        return res.json();
    },

    async eliminarRuta(id) {
        const params = new URLSearchParams({ accion: 'eliminarRuta', id });
        const res = await fetch(`${API_BASE}/autodidacta`, { method: 'POST', body: params });
        return res.json();
    },

    async agregarCursoRuta(data) {
        const params = new URLSearchParams({ accion: 'agregarCurso', ...data });
        const res = await fetch(`${API_BASE}/autodidacta`, { method: 'POST', body: params });
        return res.json();
    },

    async quitarCursoRuta(idCursoEnRuta) {
        const params = new URLSearchParams({ accion: 'quitarCurso', idCursoEnRuta });
        const res = await fetch(`${API_BASE}/autodidacta`, { method: 'POST', body: params });
        return res.json();
    },

    async cambiarOrdenCursoRuta(data) {
        const params = new URLSearchParams({ accion: 'cambiarOrden', ...data });
        const res = await fetch(`${API_BASE}/autodidacta`, { method: 'POST', body: params });
        return res.json();
    },

    async guardarCursosRuta(rutaId, secuencia) {
        const params = new URLSearchParams({ accion: 'guardarCursosRuta', rutaId, secuencia });
        const res = await fetch(`${API_BASE}/autodidacta`, { method: 'POST', body: params });
        return res.json();
    },

    async obtenerPerfilAutodidacta(id) {
        const res = await fetch(`${API_BASE}/autodidacta?accion=perfil&id=${id}`);
        return res.json();
    },

    async actualizarPerfilAutodidacta(data) {
        const params = new URLSearchParams({ accion: 'actualizarPerfil', ...data });
        const res = await fetch(`${API_BASE}/autodidacta`, { method: 'POST', body: params });
        return res.json();
    },

    // ---- ESTUDIANTE ----
    async obtenerPerfilEstudiante(id) {
        const res = await fetch(`${API_BASE}/estudiante?accion=perfil&id=${id}`);
        return res.json();
    },

    async actualizarPerfilEstudiante(data) {
        const params = new URLSearchParams({ accion: 'actualizarPerfil', ...data });
        const res = await fetch(`${API_BASE}/estudiante`, { method: 'POST', body: params });
        return res.json();
    },

    async generarRetroalimentacion(inscripcionId) {
        const params = new URLSearchParams({ accion: 'generarRetroalimentacion', inscripcionId });
        const res = await fetch(`${API_BASE}/estudiante`, { method: 'POST', body: params });
        return res.json();
    },

    async obtenerRetroalimentacion(inscripcionId) {
        const res = await fetch(`${API_BASE}/estudiante?accion=retroalimentacion&inscripcionId=${inscripcionId}`);
        return res.json();
    },

    // ---- SESION EVALUACION ORAL ----
    async iniciarSesionOral(evaluacionOralId, inscripcionId) {
        const params = new URLSearchParams({ accion: 'iniciar', evaluacionOralId, inscripcionId });
        const res = await fetch(`${API_BASE}/sesion-oral`, { method: 'POST', body: params });
        return res.json();
    },

    async responderOral(sesionId, texto) {
        const params = new URLSearchParams({ accion: 'responder', sesionId, texto });
        const res = await fetch(`${API_BASE}/sesion-oral`, { method: 'POST', body: params });
        return res.json();
    },

    async finalizarOral(sesionId) {
        const params = new URLSearchParams({ accion: 'finalizar', sesionId });
        const res = await fetch(`${API_BASE}/sesion-oral`, { method: 'POST', body: params });
        return res.json();
    },

    async marcarErrorOral(sesionId, motivo) {
        const params = new URLSearchParams({ accion: 'marcarError', sesionId, motivo });
        const res = await fetch(`${API_BASE}/sesion-oral`, { method: 'POST', body: params });
        return res.json();
    },

    async obtenerSesionOral(id) {
        const res = await fetch(`${API_BASE}/sesion-oral?accion=sesion&id=${id}`);
        return res.json();
    },

    async sesionOralPorInscripcion(evaluacionOralId, inscripcionId) {
        const res = await fetch(`${API_BASE}/sesion-oral?accion=porInscripcion&evaluacionOralId=${evaluacionOralId}&inscripcionId=${inscripcionId}`);
        return res.json();
    },

    async registrarResultado(data) {
        const params = new URLSearchParams({ accion: 'registrarResultado', ...data });
        const res = await fetch(`${API_BASE}/evaluaciones`, { method: 'POST', body: params });
        return res.json();
    },

    async listarResultadosPorEstudiante(estudianteId) {
        const res = await fetch(`${API_BASE}/evaluaciones?accion=resultadosPorEstudiante&estudianteId=${estudianteId}`);
        return res.json();
    },

    async evaluacionesPorDocente(docenteId) {
        const res = await fetch(`${API_BASE}/evaluaciones?accion=porDocente&docenteId=${docenteId}`);
        return res.json();
    },

    async resultadoDetalle(idResultado) {
        const res = await fetch(`${API_BASE}/evaluaciones?accion=resultado&id=${idResultado}`);
        return res.json();
    },

    async actualizarEvaluacion(data) {
        const params = new URLSearchParams({ accion: 'actualizarEvaluacion', ...data });
        const res = await fetch(`${API_BASE}/evaluaciones`, { method: 'POST', body: params });
        return res.json();
    },

    async eliminarEvaluacion(id) {
        const params = new URLSearchParams({ accion: 'eliminarEvaluacion', id });
        const res = await fetch(`${API_BASE}/evaluaciones`, { method: 'POST', body: params });
        return res.json();
    },

    async actualizarPregunta(data) {
        const params = new URLSearchParams({ accion: 'actualizarPregunta', ...data });
        const res = await fetch(`${API_BASE}/evaluaciones`, { method: 'POST', body: params });
        return res.json();
    },

    async eliminarPregunta(id) {
        const params = new URLSearchParams({ accion: 'eliminarPregunta', id });
        const res = await fetch(`${API_BASE}/evaluaciones`, { method: 'POST', body: params });
        return res.json();
    },

    // ---- ADMIN ----
    async listarReportes() {
        const res = await fetch(`${API_BASE}/admin?accion=reportes`);
        return res.json();
    },

    async generarReporte(adminId, cursoVersionId, periodo) {
        const params = new URLSearchParams({ accion: 'generarReporte', adminId, cursoVersionId, periodo });
        const res = await fetch(`${API_BASE}/reportes`, { method: 'POST', body: params });
        return res.json();
    },

    async listarSuscripciones() {
        const res = await fetch(`${API_BASE}/admin?accion=suscripciones`);
        return res.json();
    },

    async misSuscripciones(usuarioId) {
        const res = await fetch(`${API_BASE}/suscripciones?usuarioId=${usuarioId}`);
        return res.json();
    },

    async listarPlanes() {
        const res = await fetch(`${API_BASE}/admin?accion=planes`);
        return res.json();
    },

    async planesPorRol(rol) {
        const res = await fetch(`${API_BASE}/admin?accion=planesPorRol&rol=${encodeURIComponent(rol)}`);
        return res.json();
    },

    async eliminarReporte(id) {
        const params = new URLSearchParams({ accion: 'eliminarReporte', id });
        const res = await fetch(`${API_BASE}/admin`, { method: 'POST', body: params });
        return res.json();
    },

    async obtenerResumenReporte(id) {
        const res = await fetch(`${API_BASE}/admin?accion=resumenReporte&id=${id}`);
        return res.json();
    },

    async crearPlan(data) {
        const params = new URLSearchParams({ accion: 'crearPlan', ...data });
        const res = await fetch(`${API_BASE}/admin`, { method: 'POST', body: params });
        return res.json();
    },

    async actualizarPlan(data) {
        const params = new URLSearchParams({ accion: 'actualizarPlan', ...data });
        const res = await fetch(`${API_BASE}/admin`, { method: 'POST', body: params });
        return res.json();
    },

    async activarPlan(id) {
        const params = new URLSearchParams({ accion: 'activarPlan', id });
        const res = await fetch(`${API_BASE}/admin`, { method: 'POST', body: params });
        return res.json();
    },

    async desactivarPlan(id) {
        const params = new URLSearchParams({ accion: 'desactivarPlan', id });
        const res = await fetch(`${API_BASE}/admin`, { method: 'POST', body: params });
        return res.json();
    },

    async eliminarPlan(id) {
        const params = new URLSearchParams({ accion: 'eliminarPlan', id });
        const res = await fetch(`${API_BASE}/admin`, { method: 'POST', body: params });
        return res.json();
    },

    async obtenerConfiguracionSistema() {
        const res = await fetch(`${API_BASE}/admin?accion=configuracionSistema`);
        return res.json();
    },

    async actualizarConfiguracionSistema(data) {
        const params = new URLSearchParams({ accion: 'actualizarConfiguracionSistema', ...data });
        const res = await fetch(`${API_BASE}/admin`, { method: 'POST', body: params });
        return res.json();
    },

    async obtenerConfiguracionPagos() {
        const res = await fetch(`${API_BASE}/admin?accion=configuracionPagos`);
        return res.json();
    },

    async actualizarConfiguracionPagos(data) {
        const params = new URLSearchParams({ accion: 'actualizarConfiguracionPagos', ...data });
        const res = await fetch(`${API_BASE}/admin`, { method: 'POST', body: params });
        return res.json();
    },

    async obtenerPerfilAdministrador(id) {
        const res = await fetch(`${API_BASE}/admin?accion=perfilAdministrador&id=${id}`);
        return res.json();
    },

    async actualizarPerfilAdministrador(data) {
        const params = new URLSearchParams({ accion: 'actualizarPerfilAdministrador', ...data });
        const res = await fetch(`${API_BASE}/admin`, { method: 'POST', body: params });
        return res.json();
    },

    async activarUsuario(id) {
        const params = new URLSearchParams({ accion: 'activarUsuario', id });
        const res = await fetch(`${API_BASE}/usuarios`, { method: 'POST', body: params });
        return res.json();
    },

    async desactivarUsuario(id) {
        const params = new URLSearchParams({ accion: 'desactivarUsuario', id });
        const res = await fetch(`${API_BASE}/usuarios`, { method: 'POST', body: params });
        return res.json();
    },

    async aprobarDocente(id) {
        const params = new URLSearchParams({ accion: 'aprobarDocente', id });
        const res = await fetch(`${API_BASE}/usuarios`, { method: 'POST', body: params });
        return res.json();
    },

    async docentesPendientes() {
        const params = new URLSearchParams({ accion: 'docentesPendientes' });
        const res = await fetch(`${API_BASE}/admin`, { method: 'POST', body: params });
        return res.json();
    },

    async usoAlmacenamiento(docenteId) {
        const res = await fetch(`${API_BASE}/cursos?accion=usoAlmacenamiento&docenteId=${docenteId}`);
        return res.json();
    },

    async actualizarCuota(docenteId, cuotaMB) {
        const params = new URLSearchParams({ accion: 'actualizarCuota', docenteId, cuotaMB });
        const res = await fetch(`${API_BASE}/admin`, { method: 'POST', body: params });
        return res.json();
    },

    async migrarSecretos() {
        const params = new URLSearchParams({ accion: 'migrarSecretos' });
        const res = await fetch(`${API_BASE}/admin`, { method: 'POST', body: params });
        return res.json();
    },

    async secretosPendientes() {
        const res = await fetch(`${API_BASE}/admin?accion=secretosPendientes`);
        return res.json();
    },

    // ---- CERTIFICADOS ----
    async verificarCertificado(codigo) {
        const res = await fetch(`${API_BASE}/certificados?accion=verificar&codigo=${codigo}`);
        return res.json();
    },

    async generarCertificado(estudianteId, idCursoVersion) {
        const params = new URLSearchParams({ accion: 'generar', estudianteId, idCursoVersion });
        const res = await fetch(`${API_BASE}/certificados`, { method: 'POST', body: params });
        return res.json();
    },

    async misCertificados(estudianteId) {
        const res = await fetch(`${API_BASE}/certificados?accion=misCertificados&estudianteId=${estudianteId}`);
        return res.json();
    },

    descargarCertificadoPdf(idCursoVersion, estudianteId) {
        window.open(`${API_BASE}/certificados?idCursoVersion=${idCursoVersion}&estudianteId=${estudianteId}`, '_blank');
    },

    // ---- PAGOS WOMPI ----
    async obtenerFirmaPago(referencia, amountInCents) {
        const res = await fetch(`${API_BASE}/pagos?accion=firma&ref=${encodeURIComponent(referencia)}&amount=${amountInCents}`);
        return res.json();
    },

    async registrarPagoWompi(usuarioId, planId, monto, transaccionId, metodo) {
        const params = new URLSearchParams({ accion: 'registrarPago', usuarioId, planId, monto, transaccionId, metodo });
        const res = await fetch(`${API_BASE}/pagos`, { method: 'POST', body: params });
        return res.json();
    },

    // ---- ORDENES DE CURSOS PAGOS ----
    async crearOrden(cursoId, idCursoVersion, ref) {
        const params = new URLSearchParams({ accion: 'crear', cursoId });
        if (idCursoVersion) params.set('idCursoVersion', idCursoVersion);
        if (ref) params.set('ref', ref);
        const res = await fetch(`${API_BASE}/ordenes`, { method: 'POST', body: params });
        return res.json();
    },

    async confirmarPagoOrden(referencia, transaccionId) {
        const params = new URLSearchParams({ accion: 'confirmar', referencia, transaccionId });
        const res = await fetch(`${API_BASE}/ordenes`, { method: 'POST', body: params });
        return res.json();
    },

    async misOrdenes() {
        const res = await fetch(`${API_BASE}/ordenes?accion=misOrdenes`);
        return res.json();
    },

    async detalleOrden(id) {
        const res = await fetch(`${API_BASE}/ordenes?accion=detalle&id=${id}`);
        return res.json();
    },

    // ---- FINANZAS DE CREADORES ----
    async panelDocente() {
        const res = await fetch(`${API_BASE}/finanzas?accion=panelDocente`);
        return res.json();
    },

    async iniciarSuscripcion(codigoPlan, periodo) {
        const params = new URLSearchParams({ accion: 'iniciarSuscripcion', codigoPlan, periodo });
        const res = await fetch(`${API_BASE}/finanzas`, { method: 'POST', body: params });
        return res.json();
    },

    async confirmarSuscripcion(referencia, transaccionId) {
        const params = new URLSearchParams({ accion: 'confirmarSuscripcion', referencia, transaccionId });
        const res = await fetch(`${API_BASE}/finanzas`, { method: 'POST', body: params });
        return res.json();
    },

    async cancelarSuscripcion(id) {
        const params = new URLSearchParams({ accion: 'cancelarSuscripcion', id });
        const res = await fetch(`${API_BASE}/finanzas`, { method: 'POST', body: params });
        return res.json();
    },

    async crearMetodoCobro(data) {
        const params = new URLSearchParams({ accion: 'crearMetodo', ...data });
        const res = await fetch(`${API_BASE}/finanzas`, { method: 'POST', body: params });
        return res.json();
    },

    async actualizarMetodoCobro(data) {
        const params = new URLSearchParams({ accion: 'actualizarMetodo', ...data });
        const res = await fetch(`${API_BASE}/finanzas`, { method: 'POST', body: params });
        return res.json();
    },

    async eliminarMetodoCobro(id) {
        const params = new URLSearchParams({ accion: 'eliminarMetodo', id });
        const res = await fetch(`${API_BASE}/finanzas`, { method: 'POST', body: params });
        return res.json();
    },

    async predeterminarMetodoCobro(id) {
        const params = new URLSearchParams({ accion: 'predeterminarMetodo', id });
        const res = await fetch(`${API_BASE}/finanzas`, { method: 'POST', body: params });
        return res.json();
    },

    async panelFinanzas() {
        const res = await fetch(`${API_BASE}/finanzas?accion=panelFinanzas`);
        return res.json();
    },

    async prepararLiquidacion(idUsuario) {
        const params = new URLSearchParams({ accion: 'prepararLiquidacion', idUsuario });
        const res = await fetch(`${API_BASE}/finanzas`, { method: 'POST', body: params });
        return res.json();
    },

    async aprobarLiquidacion(id) {
        const params = new URLSearchParams({ accion: 'aprobarLiquidacion', idLiquidacion: id });
        const res = await fetch(`${API_BASE}/finanzas`, { method: 'POST', body: params });
        return res.json();
    },

    async rechazarLiquidacion(id, motivo) {
        const params = new URLSearchParams({ accion: 'rechazarLiquidacion', idLiquidacion: id, motivo });
        const res = await fetch(`${API_BASE}/finanzas`, { method: 'POST', body: params });
        return res.json();
    },

    async registrarPagoLiquidacion(data) {
        const params = new URLSearchParams({ accion: 'registrarPagoLiquidacion', ...data });
        const res = await fetch(`${API_BASE}/finanzas`, { method: 'POST', body: params });
        return res.json();
    },

    async verificarMetodoCobro(id, verificado, motivo) {
        const params = new URLSearchParams({ accion: 'verificarMetodo', id, verificado: verificado ? '1' : '0', motivo: motivo || '' });
        const res = await fetch(`${API_BASE}/finanzas`, { method: 'POST', body: params });
        return res.json();
    },

    async actualizarPlanCreador(data) {
        const params = new URLSearchParams({ accion: 'actualizarPlan', ...data });
        const res = await fetch(`${API_BASE}/finanzas`, { method: 'POST', body: params });
        return res.json();
    },

    async actualizarReglaComision(data) {
        const params = new URLSearchParams({ accion: 'actualizarReglaComision', ...data });
        const res = await fetch(`${API_BASE}/finanzas`, { method: 'POST', body: params });
        return res.json();
    },

    async guardarConfigPagosTerceros(data) {
        const params = new URLSearchParams({ accion: 'guardarConfigPagosTerceros', ...data });
        const res = await fetch(`${API_BASE}/finanzas`, { method: 'POST', body: params });
        return res.json();
    },

    async ejecutarMantenimientoFinanciero() {
        const params = new URLSearchParams({ accion: 'ejecutarMantenimiento' });
        const res = await fetch(`${API_BASE}/finanzas`, { method: 'POST', body: params });
        return res.json();
    },

    // ---- RBAC ----
    async listarRoles() {
        const res = await fetch(`${API_BASE}/roles?accion=roles`);
        return res.json();
    },

    async listarRolesUsuarios() {
        const res = await fetch(`${API_BASE}/roles?accion=usuarios`);
        return res.json();
    },

    async listarCursosRoles() {
        const res = await fetch(`${API_BASE}/roles?accion=cursos`);
        return res.json();
    },

    async asignarRol(data) {
        const params = new URLSearchParams({ accion: 'asignar', ...data });
        const res = await fetch(`${API_BASE}/roles`, { method: 'POST', body: params });
        return res.json();
    },

    async revocarRol(idUsuarioRol) {
        const params = new URLSearchParams({ accion: 'revocar', idUsuarioRol });
        const res = await fetch(`${API_BASE}/roles`, { method: 'POST', body: params });
        return res.json();
    },

    async crearUsuarioInterno(data) {
        const params = new URLSearchParams({ accion: 'crearUsuario', ...data });
        const res = await fetch(`${API_BASE}/roles`, { method: 'POST', body: params });
        return res.json();
    }
};

// ---- UTILIDADES ----
function getUsuario() {
    const data = localStorage.getItem('usuario');
    if (!data) return null;
    try {
        const u = JSON.parse(data);
        // Limpia tokens guardados por versiones anteriores.
        if (u && u.token) {
            delete u.token;
            localStorage.setItem('usuario', JSON.stringify(u));
        }
        return u;
    } catch (e) {
        localStorage.removeItem('usuario');
        return null;
    }
}

function setUsuario(usuario) {
    if (!usuario) {
        localStorage.removeItem('usuario');
        return;
    }
    const datos = {
        id: usuario.id,
        rol: usuario.rol,
        email: usuario.email,
        nombre: usuario.nombre
    };
    if (Array.isArray(usuario.roles) && usuario.roles.length > 0) {
        datos.roles = usuario.roles;
    } else if (usuario.rol) {
        datos.roles = [usuario.rol];
    }
    // El token vive en una cookie HttpOnly; aqui solo se guardan datos
    // no sensibles para la interfaz.
    localStorage.setItem('usuario', JSON.stringify(datos));
}

function logout() {
    // CU-003 Cerrar sesion: la cookie HttpOnly viaja sola; el servidor revoca
    // la sesion y borra la cookie. JAVA-002: se usa fetch con keepalive (no
    // sendBeacon) porque un fetch al mismo origen envia el Origin real; con
    // Referrer-Policy no-referrer, sendBeacon envia "Origin: null" y el
    // servidor rechazaba el cierre.
    try {
        const params = new URLSearchParams({ accion: 'logout' });
        fetch(API_BASE + '/usuarios?accion=logout', {
            method: 'POST', body: params, keepalive: true, credentials: 'same-origin'
        }).catch(() => { });
    } catch (e) { }
    localStorage.removeItem('usuario');
    window.location.href = '/MiCurosSof/login.html';
}

function requireAuth(rolesRequeridos) {
    const u = getUsuario();
    if (!u) {
        window.location.href = '/MiCurosSof/login.html';
        return null;
    }
    if (rolesRequeridos) {
        const permitidos = Array.isArray(rolesRequeridos)
            ? rolesRequeridos
            : Array.prototype.slice.call(arguments);
        const propios = (Array.isArray(u.roles) && u.roles.length) ? u.roles : (u.rol ? [u.rol] : []);
        const autorizado = permitidos.some(function (r) { return propios.indexOf(r) !== -1; });
        if (!autorizado) {
            window.location.href = '/MiCurosSof/dashboard.html';
            return null;
        }
    }
    return u;
}

// Descarga un archivo protegido del API enviando el token de sesion (los
// enlaces directos no pueden llevar cabeceras).
async function descargarPdf(url, nombreArchivo) {
    try {
        const res = await fetch(url, { credentials: 'same-origin' });
        if (!res.ok) {
            let msg = 'No se pudo descargar el archivo.';
            try { const j = await res.json(); if (j && j.error) msg = j.error; } catch (e) { }
            window.avisar(msg, 'error');
            return;
        }
        const blob = await res.blob();
        const a = document.createElement('a');
        a.href = URL.createObjectURL(blob);
        a.download = nombreArchivo || 'documento.pdf';
        document.body.appendChild(a);
        a.click();
        a.remove();
        setTimeout(function () { URL.revokeObjectURL(a.href); }, 4000);
    } catch (e) {
        window.avisar('Error de conexion al descargar el archivo.', 'error');
    }
}

// Escapa texto para insertarlo con innerHTML (evita XSS).
function escapeHtml(valor) {
    if (valor == null) return '';
    return String(valor)
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;')
        .replace(/'/g, '&#39;');
}

// Sanea HTML permitiendo solo etiquetas y atributos seguros. Se usa para el
// contenido administrable (ayuda, contacto, terminos) que incluye enlaces,
// negritas y parrafos legitimos, sin abrir la puerta a XSS.
function sanitizarHtml(valor) {
    if (valor == null) return '';
    const texto = String(valor);
    if (typeof DOMParser === 'undefined') return escapeHtml(texto);

    const permitidas = new Set(['A', 'B', 'BR', 'EM', 'I', 'LI', 'OL', 'P', 'SMALL', 'SPAN', 'STRONG', 'U', 'UL', 'H1', 'H2', 'H3', 'H4', 'DIV']);
    const peligrosas = new Set(['SCRIPT', 'STYLE', 'IFRAME', 'OBJECT', 'EMBED', 'FORM', 'INPUT', 'BUTTON', 'LINK', 'META', 'BASE', 'SVG', 'MATH', 'TEMPLATE', 'NOSCRIPT']);

    try {
        const doc = new DOMParser().parseFromString(texto, 'text/html');
        const limpiar = (nodo) => {
            const hijos = Array.from(nodo.childNodes);
            for (const hijo of hijos) {
                if (hijo.nodeType === 8) { hijo.remove(); continue; } // comentarios
                if (hijo.nodeType !== 1) continue; // nodos de texto: se conservan
                const tag = hijo.tagName;
                if (peligrosas.has(tag)) { hijo.remove(); continue; }
                if (!permitidas.has(tag)) {
                    // Etiqueta desconocida: se desenvuelve conservando su texto.
                    hijo.replaceWith(doc.createTextNode(hijo.textContent || ''));
                    continue;
                }
                for (const attr of Array.from(hijo.attributes)) {
                    const nombre = attr.name.toLowerCase();
                    const val = String(attr.value || '').trim().toLowerCase();
                    if (nombre.startsWith('on')) { hijo.removeAttribute(attr.name); continue; }
                    if (nombre === 'href') {
                        const seguro = val.startsWith('http://') || val.startsWith('https://')
                            || val.startsWith('mailto:') || val.startsWith('#')
                            || val.startsWith('/') || /^[a-z0-9_\-./]+\.html/.test(val);
                        if (!seguro) hijo.removeAttribute(attr.name);
                        continue;
                    }
                    if (nombre !== 'title') hijo.removeAttribute(attr.name);
                }
                limpiar(hijo);
            }
        };
        limpiar(doc.body);
        return doc.body.innerHTML;
    } catch (e) {
        return escapeHtml(texto);
    }
}

// ============================================
// Modal de avisos (pequeno) y confirmacion estilizada
// ============================================
let _avisoTimer = null;

function _crearModalAviso() {
    let overlay = document.getElementById('avisoModal');
    if (overlay) return overlay;
    overlay = document.createElement('div');
    overlay.className = 'modal-overlay';
    overlay.id = 'avisoModal';
    overlay.innerHTML = `
        <div class="aviso-modal" role="status" aria-live="polite">
            <div class="aviso-icono" id="avisoIcono"><i data-lucide="info"></i></div>
            <h3 class="aviso-titulo" id="avisoTitulo">Aviso</h3>
            <p class="aviso-texto" id="avisoTexto"></p>
            <div class="aviso-acciones">
                <button type="button" class="btn btn-primary btn-sm" onclick="cerrarAviso()">Aceptar</button>
            </div>
        </div>`;
    document.body.appendChild(overlay);
    return overlay;
}

function _tipoDesdeMensaje(msg) {
    const m = String(msg || '').toLowerCase();
    if (/exitos|correctamente|guardad|cread|actualizad|eliminad|activad|desactivad|inscrit|generad|enviad|completad|aprob|listo|suscrit/.test(m)) return 'success';
    if (/error|no se pudo|no tiene|falta|requerid|incorrect|inv[aá]lid|debe|selecciona|no existe|no encontrad|no hay/.test(m)) return 'danger';
    return 'info';
}

window.cerrarAviso = function () {
    const overlay = document.getElementById('avisoModal');
    if (overlay) overlay.classList.remove('active');
    if (_avisoTimer) { clearTimeout(_avisoTimer); _avisoTimer = null; }
};

window.avisar = function (mensaje, tipo) {
    try {
        tipo = tipo || 'info';
        const overlay = _crearModalAviso();
        const cfg = {
            success: { icono: 'circle-check', titulo: 'Listo' },
            danger: { icono: 'x-circle', titulo: 'Error' },
            warning: { icono: 'triangle-alert', titulo: 'Atencion' },
            info: { icono: 'info', titulo: 'Aviso' }
        }[tipo] || { icono: 'info', titulo: 'Aviso' };
        const iconoEl = document.getElementById('avisoIcono');
        iconoEl.innerHTML = '<i data-lucide="' + cfg.icono + '"></i>';
        iconoEl.className = 'aviso-icono aviso-' + tipo;
        if (typeof window.refrescarIconos === 'function') window.refrescarIconos();
        document.getElementById('avisoTitulo').textContent = cfg.titulo;
        document.getElementById('avisoTexto').textContent = mensaje == null ? '' : String(mensaje);
        overlay.classList.add('active');
        if (_avisoTimer) clearTimeout(_avisoTimer);
        if (tipo === 'success' || tipo === 'info') {
            _avisoTimer = setTimeout(window.cerrarAviso, 2500);
        }
    } catch (e) {}
};

// Los alert() existentes pasan a usar el modal (segun el texto: exito o error).
window.alert = function (msg) { window.avisar(msg, _tipoDesdeMensaje(msg)); };

// Modal de carga no descartable (para procesos largos, ej. calificacion con IA).
function _crearModalCargando() {
    let overlay = document.getElementById('cargandoModal');
    if (overlay) return overlay;
    overlay = document.createElement('div');
    overlay.className = 'modal-overlay';
    overlay.id = 'cargandoModal';
    overlay.innerHTML = `
        <div class="aviso-modal" style="text-align:center;">
            <div class="cargando-spinner"></div>
            <h3 class="aviso-titulo">Procesando...</h3>
            <p class="aviso-texto" id="cargandoTexto"></p>
        </div>`;
    document.body.appendChild(overlay);
    return overlay;
}

window.mostrarCargando = function (mensaje) {
    try {
        const overlay = _crearModalCargando();
        document.getElementById('cargandoTexto').textContent = mensaje == null ? '' : String(mensaje);
        overlay.classList.add('active');
    } catch (e) {}
};

window.cerrarCargando = function () {
    const overlay = document.getElementById('cargandoModal');
    if (overlay) overlay.classList.remove('active');
};

function _crearModalPregunta() {
    let overlay = document.getElementById('preguntaModal');
    if (overlay) return overlay;
    overlay = document.createElement('div');
    overlay.className = 'modal-overlay';
    overlay.id = 'preguntaModal';
    overlay.innerHTML = `
        <div class="aviso-modal">
            <div class="aviso-icono aviso-warning">&#63;</div>
            <h3 class="aviso-titulo">Confirmacion</h3>
            <p class="aviso-texto" id="preguntaTexto"></p>
            <div class="aviso-acciones">
                <button type="button" class="btn btn-outline btn-sm" id="preguntaCancel">Cancelar</button>
                <button type="button" class="btn btn-primary btn-sm" id="preguntaOk">Aceptar</button>
            </div>
        </div>`;
    document.body.appendChild(overlay);
    return overlay;
}

window.preguntar = function (mensaje) {
    return new Promise(function (resolve) {
        try {
            const overlay = _crearModalPregunta();
            document.getElementById('preguntaTexto').textContent = mensaje == null ? '' : String(mensaje);
            const btnOk = document.getElementById('preguntaOk');
            const btnCancel = document.getElementById('preguntaCancel');
            const cerrar = function (valor) {
                overlay.classList.remove('active');
                btnOk.onclick = null;
                btnCancel.onclick = null;
                resolve(valor);
            };
            btnOk.onclick = function () { cerrar(true); };
            btnCancel.onclick = function () { cerrar(false); };
            overlay.classList.add('active');
        } catch (e) {
            resolve(window.confirm(mensaje));
        }
    });
};

// Validacion de formularios: borde rojo + scroll y foco al campo.
window.marcarInvalido = function (input) {
    if (!input) return;
    input.classList.add('is-invalid');
    try {
        input.scrollIntoView({ behavior: 'smooth', block: 'center' });
    } catch (e) {}
    setTimeout(function () { try { input.focus({ preventScroll: true }); } catch (e) { input.focus(); } }, 150);
};
window.limpiarInvalidos = function (form) {
    (form || document).querySelectorAll('.is-invalid').forEach(function (el) { el.classList.remove('is-invalid'); });
};
document.addEventListener('input', function (e) {
    if (e.target && e.target.classList) e.target.classList.remove('is-invalid');
});
document.addEventListener('change', function (e) {
    if (e.target && e.target.classList) e.target.classList.remove('is-invalid');
});

function showToast(mensaje, tipo) { window.avisar(mensaje, tipo); }

// Precio de curso: 0 se muestra como Gratis; el resto en pesos colombianos.
function formatearPrecioCurso(valor) {
    const n = Number(valor || 0);
    if (!isFinite(n) || n <= 0) return 'Gratis';
    return '$' + n.toLocaleString('es-CO', { maximumFractionDigits: 0 }) + ' COP';
}

function formatDate(dateStr) {
    if (!dateStr) return '-';
    const d = new Date(String(dateStr).replace(' ', 'T'));
    if (isNaN(d.getTime())) return '-';
    return d.toLocaleDateString('es-ES', { year: 'numeric', month: 'short', day: 'numeric' });
}

function formatMesAnio(dateStr) {
    if (!dateStr) return '';
    const d = new Date(String(dateStr).replace(' ', 'T'));
    if (isNaN(d.getTime())) return '';
    const meses = ['enero', 'febrero', 'marzo', 'abril', 'mayo', 'junio',
                   'julio', 'agosto', 'septiembre', 'octubre', 'noviembre', 'diciembre'];
    return meses[d.getMonth()] + ' ' + d.getFullYear();
}

function redirectIfLoggedIn() {
    const u = getUsuario();
    if (u) {
        window.location.replace('/MiCurosSof/dashboard.html');
        return true;
    }
    return false;
}

// Regresa a la pagina anterior; si no hay historial usable, usa el referrer
// (util cuando la pagina se abrio en una pestana nueva con target="_blank")
// y, como ultimo recurso, el fallback indicado.
function volverAtras(fallback) {
    if (window.history.length > 1) {
        window.history.back();
        return;
    }
    var ref = document.referrer;
    if (ref && ref.indexOf(window.location.origin) === 0 && ref !== window.location.href) {
        window.location.href = ref;
        return;
    }
    if (fallback) {
        window.location.href = fallback;
    }
}

// Abre la evaluacion oral con IA en la misma pestana (pagina completa).
function abrirEvaluacionOral(url) {
    window.location.href = url;
    return false;
}

// Ajusta el enlace "Mis Cursos" del navbar segun el rol:
// DOCENTE -> sus cursos creados; ESTUDIANTE/AUTODIDACTA/ADMIN -> sus inscripciones.
function ajustarNavbarPorRol() {
    const u = getUsuario();
    if (!u) return;
    const esDocente = u.rol === 'DOCENTE';
    document.querySelectorAll('.navbar-nav a').forEach(a => {
        if ((a.textContent || '').trim().toLowerCase() !== 'mis cursos') return;
        const href = a.getAttribute('href') || '';
        if (esDocente && href.indexOf('inscripciones.html') !== -1) {
            a.setAttribute('href', href.replace('inscripciones.html', 'mis-cursos.html'));
        } else if (!esDocente && href.indexOf('mis-cursos.html') !== -1) {
            a.setAttribute('href', href.replace('mis-cursos.html', 'inscripciones.html'));
        }
    });
}

if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', ajustarNavbarPorRol);
} else {
    ajustarNavbarPorRol();
}

// Oculta las pestanas de secciones privadas de la app (dashboard, evaluaciones,
// planes, mis cursos, etc.) cuando el visitante no ha iniciado sesion.
// El catalogo (cursos/lista.html) y el detalle de curso son publicos: se mantienen.
function ajustarNavbarVisitante() {
    if (getUsuario()) return;
    const APP_HREF = /(dashboard\.html|evaluaciones\/|suscripciones\.html|mis-cursos\.html|inscripciones\.html|certificados\.html|rutas\.html|perfil\.html|cursos\/(contenido|gestionar|crear|estudiantes)\.html)/i;
    document.querySelectorAll('.navbar-nav a').forEach(a => {
        const href = a.getAttribute('href') || '';
        if (APP_HREF.test(href)) a.style.display = 'none';
    });
}

// Inyecta el footer global (mismo del inicio) en las paginas de la app.
// Aplica a paginas con .navbar que no tengan ya un .footer.
function inyectarFooterGlobal() {
    try {
        const body = document.body;
        if (!body) return;
        if (!document.querySelector('.navbar')) return;
        if (document.querySelector('.footer')) return;

        const u = getUsuario();
        let cuentaLinks;
        if (u && u.rol) {
            let perfilHref = '/MiCurosSof/perfil.html';
            if (u.rol === 'ESTUDIANTE') perfilHref = '/MiCurosSof/estudiante/perfil.html';
            else if (u.rol === 'AUTODIDACTA') perfilHref = '/MiCurosSof/autodidacta/perfil.html';
            else if (u.rol === 'DOCENTE') perfilHref = '/MiCurosSof/docente/perfil.html';
            else if (u.rol === 'ADMINISTRADOR') perfilHref = '/MiCurosSof/admin/perfil.html';
            cuentaLinks = '<a href="' + perfilHref + '">Mi Perfil</a>'
                + '<a href="javascript:void(0)" onclick="logout()">Cerrar Sesion</a>';
        } else {
            cuentaLinks = '<a href="/MiCurosSof/login.html">Iniciar Sesion</a>'
                + '<a href="/MiCurosSof/registro.html">Registrarse</a>';
        }

        const footer = document.createElement('footer');
        footer.className = 'footer';
        footer.innerHTML = `
            <div class="footer-grid">
                <div>
                    <h4>ProyectaSaber</h4>
                    <p style="font-size:0.9rem;">Plataforma integral para la creacion y gestion de cursos online con inteligencia artificial.</p>
                </div>
                <div>
                    <h4>Plataforma</h4>
                    <a href="/MiCurosSof/cursos/lista.html">Cursos</a>
                    <a href="/MiCurosSof/evaluaciones/lista.html">Evaluaciones</a>
                    <a href="/MiCurosSof/suscripciones.html">Planes</a>
                </div>
                <div>
                    <h4>Cuenta</h4>
                    ${cuentaLinks}
                </div>
                <div>
                    <h4>Soporte</h4>
                    <a href="/MiCurosSof/centro-ayuda.html">Centro de Ayuda</a>
                    <a href="/MiCurosSof/contacto.html">Contacto</a>
                    <a href="/MiCurosSof/terminos.html">Terminos</a>
                </div>
            </div>
            <div class="footer-bottom">
                <p>2026 ProyectaSaber. Todos los derechos reservados.</p>
                <p class="footer-endoso">Una marca de Proyectando Líderes</p>
            </div>
        `;
        body.appendChild(footer);
        body.classList.add('app-with-footer');
    } catch (e) {}
}

// Inyecta el boton hamburguesa para el menu de navegacion en movil.
function inyectarMenuMovil() {
    try {
        const navbar = document.querySelector('.navbar');
        if (!navbar) return;
        const nav = navbar.querySelector('.navbar-nav');
        if (!nav) return;
        if (navbar.querySelector('.navbar-toggle')) return;

        const toggle = document.createElement('button');
        toggle.type = 'button';
        toggle.className = 'navbar-toggle';
        toggle.setAttribute('aria-label', 'Abrir menu de navegacion');
        toggle.innerHTML = '<svg xmlns="http://www.w3.org/2000/svg" width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><line x1="3" y1="6" x2="21" y2="6"/><line x1="3" y1="12" x2="21" y2="12"/><line x1="3" y1="18" x2="21" y2="18"/></svg>';
        toggle.addEventListener('click', function (e) {
            e.stopPropagation();
            navbar.classList.toggle('menu-open');
        });

        nav.querySelectorAll('a').forEach(a => {
            a.addEventListener('click', () => navbar.classList.remove('menu-open'));
        });

        document.addEventListener('click', function (e) {
            if (navbar.classList.contains('menu-open') && !navbar.contains(e.target)) {
                navbar.classList.remove('menu-open');
            }
        });

        navbar.appendChild(toggle);
    } catch (e) {}
}

// Muestra el plan activo del usuario junto al badge de rol (el admin no usa planes).
function inyectarBadgePlan() {
    try {
        const u = getUsuario();
        if (!u) return;
        const internos = ['ADMINISTRADOR', 'EDITOR', 'OPERADOR_FINANCIERO', 'APROBADOR_FINANCIERO', 'SOPORTE', 'COLABORADOR_ACADEMICO'];
        if (internos.indexOf(u.rol) !== -1) return;
        const roleBadge = document.getElementById('userBadge');
        if (!roleBadge || !roleBadge.parentElement) return;
        if (roleBadge.parentElement.querySelector('.plan-badge')) return;

        function pintarBadge(plan, href) {
            if (!plan || !roleBadge.parentElement) return;
            if (roleBadge.parentElement.querySelector('.plan-badge')) return;
            const badge = document.createElement('a');
            badge.className = 'plan-badge';
            badge.href = href;
            badge.title = 'Ver mi plan (' + plan + ')';
            badge.innerHTML = '<span class="plan-badge-txt">' + escapeHtml(plan) + '</span>';
            roleBadge.insertAdjacentElement('afterend', badge);
        }

        if (u.rol === 'DOCENTE') {
            fetch(`${API_BASE}/finanzas?accion=panelDocente`)
                .then(r => r.json())
                .then(data => {
                    const plan = (data && data.planActual && data.planActual.nombre) ? data.planActual.nombre : 'Free';
                    pintarBadge(plan, '/MiCurosSof/docente/finanzas.html');
                })
                .catch(() => {});
            return;
        }

        fetch(`${API_BASE}/suscripciones?usuarioId=${u.id}`)
            .then(r => r.json())
            .then(data => {
                let plan = 'Free';
                if (Array.isArray(data) && data.length > 0) {
                    const hoy = new Date();
                    const activas = data.filter(s => s.estado === 'ACTIVA'
                        && (!s.fechaFin || new Date(String(s.fechaFin).replace(' ', 'T')) >= hoy));
                    if (activas.length > 0) {
                        activas.sort((a, b) => (b.id || 0) - (a.id || 0));
                        plan = activas[0].planNombre || 'Free';
                    }
                }
                pintarBadge(plan || 'Free', '/MiCurosSof/suscripciones.html');
            })
            .catch(() => {});
    } catch (e) {}
}

function iniciarExtrasUI() {
    ajustarNavbarVisitante();
    inyectarMenuMovil();
    inyectarFooterGlobal();
    inyectarBadgePlan();
}

if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', iniciarExtrasUI);
} else {
    iniciarExtrasUI();
}

// ============================================
// Token de sesion en todas las llamadas al API
// ============================================
(function () {
    if (window.__miCursosFetchToken) return;
    window.__miCursosFetchToken = true;

    const fetchOriginal = window.fetch;
    if (typeof fetchOriginal !== 'function') return;

    window.fetch = function (entrada, opciones) {
        const url = (typeof entrada === 'string') ? entrada : (entrada && entrada.url) || '';
        if (url.indexOf('/api/') === -1) {
            return fetchOriginal.apply(window, arguments);
        }

        const opc = Object.assign({}, opciones || {});
        // La cookie HttpOnly se envia automaticamente en peticiones del mismo
        // origen. No se inyecta ningun token desde JavaScript.
        opc.credentials = opc.credentials || 'same-origin';

        return fetchOriginal.call(window, entrada, opc).then(function (respuesta) {
            if (respuesta.status === 401) manejarNoAutenticado();
            return respuesta;
        });
    };

    function manejarNoAutenticado() {
        try {
            const usuario = (typeof getUsuario === 'function') ? getUsuario() : null;
            if (!usuario) return;
            localStorage.removeItem('usuario');
            const ruta = (window.location && window.location.pathname) ? window.location.pathname : '';
            if (!/login\.html|registro\.html/i.test(ruta)) {
                window.location.href = '/MiCurosSof/login.html';
            }
        } catch (e) { }
    }
})();

