// Pruebas de humo de ProyectaSaber (solo lectura salvo login/logout).
// Uso: node scripts/smoke-test.mjs   (opcional: BASE_URL=http://localhost:8080/MiCurosSof)
// Requiere Node 18+ (usa fetch). Para la prueba del WebSocket usa el WebSocket global de Node 22+.

const BASE = process.env.BASE_URL || 'http://localhost:8080/MiCurosSof';
const ORIGIN = new URL(BASE).origin;
const WS_BASE = BASE.replace(/^http/, 'ws');

let total = 0;
let fallos = 0;

function check(nombre, cond, detalle = '') {
  total++;
  if (cond) {
    console.log('  OK    ' + nombre);
  } else {
    fallos++;
    console.log('  FALLO ' + nombre + (detalle ? ' -> ' + detalle : ''));
  }
}

async function req(ruta, { method = 'GET', cookie, form, raw, headers = {} } = {}) {
  const h = { ...headers };
  if (cookie) h['Cookie'] = cookie;
  if (method !== 'GET') h['Origin'] = ORIGIN;
  let body;
  if (form) {
    body = new URLSearchParams(form).toString();
    h['Content-Type'] = 'application/x-www-form-urlencoded';
  }
  if (raw !== undefined) body = raw;
  const res = await fetch(BASE + ruta, { method, headers: h, body, redirect: 'manual' });
  const text = await res.text();
  let json = null;
  try { json = JSON.parse(text); } catch (e) { /* no es JSON */ }
  return { status: res.status, headers: res.headers, text, json };
}

async function login(email, contrasena) {
  const res = await fetch(BASE + '/api/usuarios', {
    method: 'POST',
    headers: { 'Origin': ORIGIN, 'Content-Type': 'application/x-www-form-urlencoded' },
    body: new URLSearchParams({ accion: 'login', email, contrasena })
  });
  const setCookies = res.headers.getSetCookie ? res.headers.getSetCookie() : [];
  const sc = setCookies.find(c => c.startsWith('MiCurosSofSession='));
  const token = sc ? sc.split(';')[0].split('=')[1] : '';
  let json = null;
  try { json = JSON.parse(await res.text()); } catch (e) { /* ignore */ }
  return { ok: res.status === 200 && !!token && !!json && !!json.id, cookie: token ? 'MiCurosSofSession=' + token : '', json };
}

async function logout(cookie) {
  return req('/api/usuarios', { method: 'POST', cookie, form: { accion: 'logout' } });
}

function probarWebSocketTicketInvalido() {
  return new Promise((resolve) => {
    if (typeof WebSocket === 'undefined') {
      console.log('  SKIP  WebSocket (Node sin WebSocket global)');
      resolve();
      return;
    }
    let resuelto = false;
    let ws = null; // referencia viva mientras el socket esta abierto
    const terminar = (ok, detalle) => {
      if (resuelto) return;
      resuelto = true;
      check('WebSocket rechaza ticket invalido (cierre 1008)', ok, detalle);
      resolve();
    };
    const timer = setTimeout(() => terminar(false, 'timeout'), 8000);
    try {
      ws = new WebSocket(WS_BASE + '/api/sesion-oral/live?ticket=invalido');
      ws.addEventListener('open', () => { /* handshake aceptado; el servidor cerrara con 1008 */ });
      ws.addEventListener('close', (e) => {
        clearTimeout(timer);
        terminar(e.code === 1008 && /Ticket/i.test(e.reason || ''), 'code=' + e.code + ' reason=' + e.reason);
      });
      ws.addEventListener('error', () => { /* el cierre llega por close */ });
    } catch (e) {
      clearTimeout(timer);
      terminar(false, String(e));
    }
  });
}

async function main() {
  console.log('== ProyectaSaber - pruebas de humo ==');
  console.log('Base: ' + BASE + '\n');

  // 1. Estaticos y paginas
  console.log('[Estaticos y paginas]');
  let r = await req('/login.html');
  check('login.html carga (200)', r.status === 200 && /ProyectaSaber/.test(r.text), 'HTTP ' + r.status);
  r = await req('/');
  check('raiz sirve index.html', r.status === 200 && /<html/i.test(r.text));
  r = await req('/css/styles.css');
  check('css/styles.css accesible', r.status === 200);
  r = await req('/js/api.js');
  check('js/api.js accesible', r.status === 200);
  r = await req('/pagina-inexistente-smoke.html');
  check('pagina inexistente -> 404.html', r.status === 404 && /404/.test(r.text) && /<html/i.test(r.text), 'HTTP ' + r.status);

  // 2. Endpoints publicos
  console.log('\n[Publicos]');
  r = await req('/api/contenido?accion=ayuda');
  check('contenido ayuda publico', r.status === 200 && Array.isArray(r.json) && r.json.length > 0);
  r = await req('/api/certificados?accion=verificar&codigo=CERT-DEMO-2026');
  check('verificar certificado publico', r.status === 200 && r.json && r.json.valido === true && r.json.idEstudiante === 4);
  r = await req('/api/certificados?verificar=CERT-DEMO-2026');
  check('pagina /api/certificados?verificar=CODIGO (HTML)', r.status === 200 && /text\/html/.test(r.headers.get('content-type') || '') && /Verificar Certificado/.test(r.text));

  // 3. Seguridad API
  console.log('\n[Seguridad y sesiones]');
  r = await req('/api/cursos');
  check('API sin sesion -> 401', r.status === 401 && r.json && r.json.error);

  const adm = await login('admin@micursos.com', 'admin123!');
  const doc = await login('docente.demo@ejemplo.com', 'Demo12345!');
  const est = await login('estudiante.demo@ejemplo.com', 'Demo12345!');
  const aut = await login('autodidacta.demo@ejemplo.com', 'Demo12345!');
  check('login admin', adm.ok, JSON.stringify(adm.json));
  check('login docente demo', doc.ok, JSON.stringify(doc.json));
  check('login estudiante demo', est.ok, JSON.stringify(est.json));
  check('login autodidacta demo', aut.ok, JSON.stringify(aut.json));

  r = await req('/api/usuarios?accion=sesionActual', { cookie: adm.cookie });
  check('sesionActual admin', r.status === 200 && r.json && r.json.id === 1 && r.json.rol === 'ADMINISTRADOR');
  r = await req('/api/roles', { cookie: doc.cookie });
  check('docente bloqueado en /api/roles (403)', r.status === 403);
  r = await req('/api/admin?accion=resumenGlobal', { cookie: doc.cookie });
  check('docente bloqueado en /api/admin (403)', r.status === 403);

  // 4. Admin / roles
  console.log('\n[Admin y roles]');
  r = await req('/api/admin?accion=resumenGlobal', { cookie: adm.cookie });
  check('resumenGlobal', r.status === 200 && r.json && typeof r.json.usuarios === 'number');
  r = await req('/api/admin?accion=planes', { cookie: adm.cookie });
  check('planes admin', r.status === 200 && Array.isArray(r.json) && r.json.length >= 6);
  r = await req('/api/roles?accion=roles', { cookie: adm.cookie });
  check('catalogo de roles', r.status === 200 && Array.isArray(r.json) && r.json.length >= 9);
  r = await req('/api/roles?accion=usuarios', { cookie: adm.cookie });
  check('usuarios con roles', r.status === 200 && Array.isArray(r.json) && r.json.length >= 12);
  r = await req('/api/admin?accion=configuracionSistema', { cookie: adm.cookie });
  check('configuracionSistema', r.status === 200 && r.json && typeof r.json.id === 'number');
  r = await req('/api/admin?accion=reportes', { cookie: adm.cookie });
  check('reportes admin', r.status === 200 && Array.isArray(r.json));
  r = await req('/api/admin?accion=suscripciones', { cookie: adm.cookie });
  check('suscripciones admin', r.status === 200 && Array.isArray(r.json) && r.json.length >= 5);
  r = await req('/api/admin', { method: 'POST', cookie: adm.cookie, form: { accion: 'docentesPendientes' } });
  check('docentesPendientes', r.status === 200 && Array.isArray(r.json));
  r = await req('/api/admin?accion=planesPorRol&rol=ESTUDIANTE', { cookie: est.cookie });
  check('planesPorRol accesible para estudiante', r.status === 200 && Array.isArray(r.json) && r.json.length >= 1);

  // 5. Cursos, contenido y archivos
  console.log('\n[Cursos y contenido]');
  r = await req('/api/cursos?docenteId=178', { cookie: doc.cookie });
  check('cursos del docente demo', r.status === 200 && Array.isArray(r.json) && r.json.length >= 3);
  r = await req('/api/cursos?accion=modulos&versionId=55', { cookie: doc.cookie });
  check('modulos version 55', r.status === 200 && Array.isArray(r.json) && r.json.length === 3);
  const modId = Array.isArray(r.json) && r.json.length ? r.json[0].id : 16;
  r = await req('/api/cursos?accion=temas&moduloId=' + modId, { cookie: doc.cookie });
  check('temas del modulo', r.status === 200 && Array.isArray(r.json) && r.json.length >= 1);
  const temaId = Array.isArray(r.json) && r.json.length ? r.json[0].id : 6;
  r = await req('/api/cursos?accion=recursos&temaId=' + temaId, { cookie: doc.cookie });
  check('recursos del tema', r.status === 200 && Array.isArray(r.json));
  r = await req('/api/cursos?accion=versionEditable&cursoId=44', { cookie: doc.cookie });
  check('versionEditable curso 44', r.status === 200 && r.json && r.json.id === 56);
  r = await req('/uploads/inexistente-smoke.pdf', { cookie: doc.cookie });
  check('/uploads sin firma rechazado (403)', r.status === 403);

  // 6. Inscripciones y evaluaciones
  console.log('\n[Inscripciones y evaluaciones]');
  r = await req('/api/inscripciones?estudianteId=179', { cookie: est.cookie });
  check('mis inscripciones (estudiante demo)', r.status === 200 && Array.isArray(r.json) && r.json.length === 1 && r.json[0].id === 43);
  r = await req('/api/inscripciones?accion=stats&estudianteId=179', { cookie: est.cookie });
  check('stats inscripciones', r.status === 200 && r.json && typeof r.json.inscripciones === 'number');
  r = await req('/api/inscripciones?accion=temasCompletados&idInscripcion=43', { cookie: est.cookie });
  check('temas completados inscripcion 43', r.status === 200 && r.json && typeof r.json.progreso === 'number');
  r = await req('/api/evaluaciones?accion=porTema&temaId=1', { cookie: est.cookie });
  check('evaluaciones del tema 1', r.status === 200 && Array.isArray(r.json) && r.json.length >= 1);
  r = await req('/api/evaluaciones?preguntasDe=1', { cookie: est.cookie });
  check('preguntas sin clave de respuestas', r.status === 200 && Array.isArray(r.json) && r.json.length === 2 && !('respuestaCorrecta' in r.json[0]));
  r = await req('/api/evaluaciones?accion=porDocente&docenteId=178', { cookie: doc.cookie });
  check('evaluaciones por docente', r.status === 200 && Array.isArray(r.json));
  r = await req('/api/evaluaciones?preguntasDe=1&incluirRespuesta=true', { cookie: adm.cookie });
  check('preguntas con respuesta (admin)', r.status === 200 && Array.isArray(r.json) && r.json[0].respuestaCorrecta);

  // 7. Certificados y vistas
  console.log('\n[Certificados, docente, estudiante, autodidacta]');
  r = await req('/api/certificados?accion=misCertificados&estudianteId=4', { cookie: adm.cookie });
  check('certificados de Laura (admin)', r.status === 200 && Array.isArray(r.json) && r.json.length === 1 && r.json[0].codigo === 'CERT-DEMO-2026');
  r = await req('/api/docente?accion=perfil&id=178', { cookie: doc.cookie });
  check('perfil docente demo', r.status === 200 && r.json && r.json.id === 178);
  r = await req('/api/docente?accion=estadisticas&docenteId=178', { cookie: doc.cookie });
  check('estadisticas docente', r.status === 200 && r.json && typeof r.json.cursosActivos === 'number');
  r = await req('/api/docente?accion=reportes&docenteId=178', { cookie: doc.cookie });
  check('reportes del docente', r.status === 200 && Array.isArray(r.json));
  r = await req('/api/docente?accion=oralesPendientes', { cookie: doc.cookie });
  check('oralesPendientes docente', r.status === 200 && Array.isArray(r.json));
  r = await req('/api/estudiante?accion=perfil&id=179', { cookie: est.cookie });
  check('perfil estudiante demo', r.status === 200 && r.json && r.json.id === 179);
  r = await req('/api/estudiante?accion=retroalimentacion&inscripcionId=43', { cookie: est.cookie });
  check('retroalimentacion estudiante (vacia)', r.status === 200 && r.json && r.json.vacia === true);
  r = await req('/api/autodidacta?accion=rutas&autodidactaId=180', { cookie: aut.cookie });
  check('rutas autodidacta demo', r.status === 200 && Array.isArray(r.json) && r.json.length >= 1);
  r = await req('/api/autodidacta?accion=ruta&id=3', { cookie: aut.cookie });
  check('detalle ruta 3', r.status === 200 && r.json && r.json.id === 3 && Array.isArray(r.json.cursos));
  r = await req('/api/autodidacta?accion=cursosDisponibles', { cookie: aut.cookie });
  check('cursos disponibles para rutas', r.status === 200 && Array.isArray(r.json));
  r = await req('/api/autodidacta?accion=perfil&id=180', { cookie: aut.cookie });
  check('perfil autodidacta demo', r.status === 200 && r.json && r.json.id === 180);

  // 8. Finanzas, ordenes, suscripciones, pagos y webhook
  console.log('\n[Finanzas, suscripciones y pagos]');
  r = await req('/api/finanzas', { cookie: doc.cookie });
  check('catalogo de planes de creador', r.status === 200 && r.json && Array.isArray(r.json.planes) && r.json.planes.length >= 2);
  r = await req('/api/finanzas?accion=panelDocente', { cookie: doc.cookie });
  check('panel financiero docente', r.status === 200 && r.json && r.json.planActual);
  r = await req('/api/finanzas?accion=panelFinanzas', { cookie: adm.cookie });
  check('panelFinanzas admin', r.status === 200 && r.json && Array.isArray(r.json.creadores));
  r = await req('/api/finanzas?accion=reglasPlanes', { cookie: adm.cookie });
  check('reglas de planes', r.status === 200 && r.json && Array.isArray(r.json.reglas));
  r = await req('/api/finanzas?accion=configPagosTerceros', { cookie: adm.cookie });
  check('configPagosTerceros', r.status === 200 && r.json && typeof r.json.modo === 'string');
  r = await req('/api/finanzas?accion=metodos', { cookie: doc.cookie });
  check('metodos de cobro docente', r.status === 200 && r.json && Array.isArray(r.json.metodos));
  r = await req('/api/finanzas?accion=panelDocente', { cookie: est.cookie });
  check('estudiante bloqueado en finanzas (403)', r.status === 403);
  r = await req('/api/ordenes?accion=misOrdenes', { cookie: est.cookie });
  check('mis ordenes estudiante', r.status === 200 && r.json && Array.isArray(r.json.ordenes));
  r = await req('/api/suscripciones?usuarioId=179', { cookie: est.cookie });
  check('suscripciones estudiante demo', r.status === 200 && Array.isArray(r.json) && r.json.length >= 1 && r.json[0].planTipo === 'FREE');
  r = await req('/api/suscripciones?id=16', { cookie: est.cookie });
  check('detalle suscripcion 16', r.status === 200 && r.json && r.json.id === 16);
  r = await req('/api/pagos?accion=factura&idPago=99999', { cookie: est.cookie });
  check('factura inexistente responde error controlado', r.status === 200 && r.json && r.json.error === 'Factura no encontrada');
  r = await req('/api/pagos?accion=xyz', { cookie: est.cookie });
  check('accion invalida en /api/pagos', r.status === 200 && r.json && r.json.error);
  r = await req('/api/webhooks/wompi', { cookie: adm.cookie });
  check('webhook GET -> 405', r.status === 405);
  r = await req('/api/webhooks/wompi', { method: 'POST', raw: '' });
  check('webhook POST vacio -> 400', r.status === 400 && r.json && r.json.error === 'Cuerpo requerido');

  // 9. Sesion oral (HTTP) y WebSocket
  console.log('\n[Sesion oral]');
  r = await req('/api/sesion-oral?accion=porInscripcion&evaluacionOralId=2&inscripcionId=43', { cookie: est.cookie });
  check('consulta sesion oral por inscripcion', r.status === 200 && r.json && ('vacia' in r.json || 'id' in r.json));
  r = await req('/api/sesion-oral?accion=sesion&id=99999', { cookie: est.cookie });
  check('sesion oral inexistente', r.status === 200 && r.json && r.json.error === 'Sesion no encontrada');
  r = await req('/api/sesion-oral?accion=sesion&id=1', { cookie: doc.cookie });
  check('docente bloqueado en sesion oral (403)', r.status === 403);
  await probarWebSocketTicketInvalido();

  // 10. Recuperacion de contrasena (solo lectura: nada de esto escribe en BD)
  console.log('\n[Recuperacion de contrasena]');
  r = await req('/api/recuperacion', { cookie: adm.cookie });
  check('GET /api/recuperacion -> 405 JSON', r.status === 405 && r.json && r.json.error === 'Metodo no permitido');
  r = await req('/api/recuperacion', { method: 'POST', form: { accion: 'invalida' } });
  check('recuperacion accion invalida -> 400', r.status === 400 && r.json && r.json.error === 'Accion no valida');
  r = await req('/api/recuperacion', { method: 'POST', form: { accion: 'solicitar', email: 'no-es-correo' } });
  check('recuperacion solicitar email invalido -> mensaje generico',
    r.status === 200 && r.json && r.json.mensaje === 'Si el correo esta registrado, recibiras un codigo de verificacion.');
  r = await req('/api/recuperacion', { method: 'POST', form: { accion: 'verificarCodigo', email: 'no-es-correo', codigo: '123456' } });
  check('recuperacion verificarCodigo invalido -> 400',
    r.status === 400 && r.json && r.json.error === 'El codigo es invalido o expiro. Solicita uno nuevo.');
  r = await req('/api/recuperacion', { method: 'POST', form: { accion: 'restablecer', ticket: '' } });
  check('recuperacion restablecer sin ticket -> 400',
    r.status === 400 && r.json && r.json.error === 'La solicitud de recuperacion no es valida');

  // 11. Logout y cierre de sesiones
  console.log('\n[Cierre de sesiones]');
  for (const [nombre, u] of [['admin', adm], ['docente', doc], ['estudiante', est], ['autodidacta', aut]]) {
    const res = await logout(u.cookie);
    check('logout ' + nombre, res.status === 200 && res.json && /cerrada/i.test(res.json.mensaje || ''));
  }
  r = await req('/api/usuarios?accion=sesionActual', { cookie: adm.cookie });
  check('sesion admin revocada tras logout (401)', r.status === 401);

  console.log('\n== Resultado: ' + (total - fallos) + '/' + total + ' OK, ' + fallos + ' fallos ==');
  process.exit(fallos === 0 ? 0 : 1);
}

main().catch((e) => {
  console.error('Error inesperado en las pruebas de humo:', e);
  process.exit(2);
});
