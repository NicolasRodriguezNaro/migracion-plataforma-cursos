package proyectasaber.repository.jdbc;

import proyectasaber.config.Conexion;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import proyectasaber.domain.ContenidoAyuda;

/**
 * DAO de la tabla independiente centro_ayuda (contenido de las paginas
 * informativas: ayuda, contacto y terminos).
 *
 * - Crea la tabla sola si no existe.
 * - Siembra el contenido inicial cuando la tabla esta vacia.
 * - Nunca lanza errores hacia la aplicacion: si algo falla devuelve lista vacia.
 */
public class ContenidoAyudaDAO {

    private static volatile boolean verificado = false;
    private static volatile long ultimoIntento = 0L;
    private static final long REINTENTO_MS = 30000L;

    public static final String SECCION_AYUDA = "AYUDA";
    public static final String SECCION_CONTACTO = "CONTACTO";
    public static final String SECCION_TERMINOS = "TERMINOS";

    // Contenido inicial: {seccion, titulo, contenido HTML}
    private static final String[][] SEED = {
        // ---------- AYUDA (preguntas frecuentes) ----------
        { "AYUDA", "&iquest;Como me registro en ProyectaSaber?",
          "Entra a <a href='registro.html'>Registrarse</a>, completa tu nombre, correo y contrasena y elige tu rol (Estudiante o Autodidacta). Luego podras iniciar sesion con esas credenciales." },
        { "AYUDA", "&iquest;Como me inscribo a un curso?",
          "Ve a <a href='cursos/lista.html'>Cursos</a>, abre el curso de tu interes y pulsa <strong>Inscribirse en este Curso</strong>. Al inscribirte desbloqueas el contenido, las evaluaciones y el certificado del curso." },
        { "AYUDA", "&iquest;Como funcionan las evaluaciones escritas?",
          "Cada tema puede tener una evaluacion escrita de seleccion multiple. La calificacion se realiza en el servidor: se cuentan las respuestas correctas y obtienes una nota sobre 100. Puedes ver como respondiste en <em>Ver mi evaluacion</em>." },
        { "AYUDA", "&iquest;Como funcionan las evaluaciones orales con IA?",
          "El docente puede configurar evaluaciones orales donde una IA te hace preguntas de seguimiento por chat. Al finalizar, la IA califica tus respuestas segun el criterio y el porcentaje minimo definidos por el docente." },
        { "AYUDA", "&iquest;Como obtengo mi certificado?",
          "Al completar el 100% de un curso, ve a <a href='certificados.html'>Certificados</a> y genera tu certificado. Se emite un PDF con tu nombre, un codigo de verificacion y un codigo QR para validar su autenticidad." },
        { "AYUDA", "&iquest;Que planes de suscripcion existen?",
          "ProyectaSaber ofrece planes Free, Go y Premium. Puedes consultarlos y suscribirte desde <a href='suscripciones.html'>Planes</a>. Los administradores administran los planes y su disponibilidad." },
        { "AYUDA", "&iquest;Que es una ruta de aprendizaje?",
          "Es una secuencia ordenada de cursos que armas como Autodidacta para seguir tu propio plan de estudio. Puedes organizar el orden, ver tu avance y acceder a cada curso desde <em>Mis Rutas</em>." },
        { "AYUDA", "&iquest;Por que un curso aparece en borrador o no disponible?",
          "Los cursos se publican cuando un administrador los aprueba. Un curso en <em>borrador</em> o <em>en revision</em> aun no es publico. Si un curso fue retirado o desactivado, aparecera en gris en tus rutas sin acceso." },
        { "AYUDA", "&iquest;Como reporto un problema tecnico?",
          "Usa el formulario de esta pagina indicando el tipo <strong>Queja</strong> y describe el inconveniente. Tambien puedes escribir a <a href='mailto:soporte@micursossof.com'>soporte@micursossof.com</a>." },

        // ---------- CONTACTO ----------
        { "CONTACTO", "Correo de soporte",
          "Para dudas, quejas y reclamos.<br><a href='mailto:soporte@micursossof.com'>soporte@micursossof.com</a>" },
        { "CONTACTO", "Telefono",
          "Atencion telefonica.<br><strong>+57 310 771 6212</strong>" },
        { "CONTACTO", "Horario de atencion",
          "Lunes a viernes: 8:00 a.m. - 6:00 p.m.<br>Sabados: 9:00 a.m. - 1:00 p.m." },
        { "CONTACTO", "Ubicacion",
          "Oficina de soporte ProyectaSaber<br>Una marca de Proyectando L&iacute;deres<br>Bogota, Colombia" },

        // ---------- TERMINOS ----------
        { "TERMINOS", "Ultima actualizacion", "21 de diciembre de 2026." },
        { "TERMINOS", "1. Aceptacion de los terminos",
          "<p>El acceso y uso de ProyectaSaber implican la aceptacion plena de estos terminos y condiciones. Si no estas de acuerdo con alguna parte, te pedimos no utilizar la plataforma.</p>" },
        { "TERMINOS", "2. Descripcion del servicio",
          "<p>ProyectaSaber es una plataforma para la creacion, publicacion, gestion y consumo de cursos en linea. Permite a los docentes crear cursos y evaluaciones (escritas y orales asistidas por inteligencia artificial), a los estudiantes inscribirse y certificarse, y a los autodidactas organizar rutas de aprendizaje. Los administradores supervisan usuarios, cursos, planes y reportes.</p><p>ProyectaSaber es una marca de Proyectando L&iacute;deres.</p>" },
        { "TERMINOS", "3. Cuentas y roles",
          "<ul><li><strong>Administrador:</strong> gestiona usuarios, aprueba cursos y administra planes, reportes y configuracion.</li><li><strong>Docente:</strong> crea y administra cursos, contenido y evaluaciones. Los cursos deben ser aprobados por un administrador antes de publicarse.</li><li><strong>Estudiante:</strong> se inscribe en cursos aprobados, realiza evaluaciones y obtiene certificados.</li><li><strong>Autodidacta:</strong> organiza rutas de aprendizaje con cursos de la plataforma.</li></ul><p>Eres responsable de la veracidad de tus datos y de la confidencialidad de tu contrasena. Notifica cualquier uso no autorizado de tu cuenta.</p>" },
        { "TERMINOS", "4. Planes y suscripciones",
          "<p>La plataforma ofrece planes (Free, Go y Premium). Los precios, beneficios y disponibilidad pueden cambiar. Las suscripciones se gestionan a traves de la plataforma y pueden ser canceladas conforme a las condiciones vigentes al momento de la contratacion.</p>" },
        { "TERMINOS", "5. Contenido y propiedad intelectual",
          "<p>Los cursos, textos, recursos y materiales son propiedad de sus respectivos autores o de ProyectaSaber. No se permite reproducir, distribuir o comercializar el contenido sin autorizacion. Al publicar contenido, garantizas que cuentas con los derechos necesarios sobre el mismo.</p>" },
        { "TERMINOS", "6. Evaluaciones y uso de inteligencia artificial",
          "<p>Algunas evaluaciones orales son conducidas y calificadas por un servicio de inteligencia artificial configurado por el docente. Las notas y retroalimentaciones son de caracter academico y pueden ser revisadas. El uso indebido de la IA para obtener respuestas de forma fraudulenta puede acarrear sanciones.</p>" },
        { "TERMINOS", "7. Certificados",
          "<p>Al completar un curso se puede emitir un certificado con un codigo de verificacion y un codigo QR. La autenticidad puede comprobarse en cualquier momento. ProyectaSaber no se responsabiliza por certificados alterados o falsificados.</p>" },
        { "TERMINOS", "8. Uso aceptable",
          "<ul><li>No suplantar la identidad de otras personas ni compartir credenciales.</li><li>No publicar contenido ilicito, ofensivo o que vulnere derechos de terceros.</li><li>No intentar vulnerar la seguridad de la plataforma ni extraer datos de forma masiva.</li></ul>" },
        { "TERMINOS", "9. Privacidad y tratamiento de datos",
          "<p>Los datos personales suministrados se utilizan para la operacion del servicio (autenticacion, inscripciones, evaluaciones y certificados). Se conservan de forma razonable y no se comparten con terceros ajenos a la prestacion del servicio, salvo obligacion legal.</p>" },
        { "TERMINOS", "10. Limitacion de responsabilidad",
          "<p>ProyectaSaber se ofrece 'tal cual'. No garantizamos disponibilidad ininterrumpida ni la ausencia de errores. No somos responsables por perjuicios derivados del uso o de la imposibilidad de uso de la plataforma, en la medida permitida por la ley.</p>" },
        { "TERMINOS", "11. Modificaciones",
          "<p>Podemos actualizar estos terminos en cualquier momento. Las modificaciones entran en vigencia al publicarse en esta pagina. El uso continuado implica su aceptacion.</p>" },
        { "TERMINOS", "12. Ley aplicable y contacto",
          "<p>Estos terminos se rigen por las leyes de la Republica de Colombia. Para cualquier consulta, escribenos a <a href='mailto:soporte@micursossof.com'>soporte@micursossof.com</a> o visita <a href='contacto.html'>Contacto</a>.</p>" }
    };

    // Crea la tabla y siembra el contenido si esta vacia. Se reintenta cada 30s si la BD estaba caida.
    private void asegurar() {
        long ahora = System.currentTimeMillis();
        if (verificado && (ahora - ultimoIntento) < REINTENTO_MS) return;
        synchronized (ContenidoAyudaDAO.class) {
            ahora = System.currentTimeMillis();
            if (verificado && (ahora - ultimoIntento) < REINTENTO_MS) return;
            ultimoIntento = ahora;
            try (Connection conn = Conexion.getConnection()) {
                if (!EsquemaUtil.existeTabla(conn, "centro_ayuda")) {
                    System.err.println("[ContenidoAyuda] Falta la tabla centro_ayuda. "
                            + "Ejecuta bd_curso.sql o bd_curso_migracion.sql.");
                    return;
                }
                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT COUNT(*) FROM centro_ayuda");
                     ResultSet rs = ps.executeQuery()) {
                    if (rs.next() && rs.getInt(1) > 0) return; // ya tiene contenido
                }
                sembrar(conn);
            } catch (Exception e) {
                System.err.println("centro_ayuda no disponible: " + e.getMessage());
            } finally {
                verificado = true;
            }
        }
    }

    private void sembrar(Connection conn) throws SQLException {
        String sql = "INSERT INTO centro_ayuda (seccion, titulo, contenido, orden, activo) VALUES (?, ?, ?, ?, 1)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            int orden = 0;
            String seccionAnterior = "";
            for (String[] fila : SEED) {
                if (!fila[0].equals(seccionAnterior)) { orden = 0; seccionAnterior = fila[0]; }
                orden++;
                ps.setString(1, fila[0]);
                ps.setString(2, fila[1]);
                ps.setString(3, fila[2]);
                ps.setInt(4, orden);
                ps.addBatch();
            }
            ps.executeBatch();
            System.out.println("centro_ayuda: contenido inicial creado (" + SEED.length + " filas)");
        }
    }

    public List<ContenidoAyuda> listarPorSeccion(String seccion) {
        asegurar();
        List<ContenidoAyuda> lista = new ArrayList<>();
        if (seccion == null || seccion.trim().isEmpty()) return lista;
        String sql = "SELECT id_contenido, seccion, titulo, contenido, orden, activo FROM centro_ayuda "
                   + "WHERE seccion = ? AND activo = 1 ORDER BY orden, id_contenido";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, seccion.trim().toUpperCase());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapear(rs));
            }
        } catch (Exception e) {
            System.err.println("Error leyendo centro_ayuda: " + e.getMessage());
        }
        return lista;
    }

    private ContenidoAyuda mapear(ResultSet rs) throws SQLException {
        ContenidoAyuda c = new ContenidoAyuda();
        c.setIdContenido(rs.getInt("id_contenido"));
        c.seccion = rs.getString("seccion");
        c.titulo = rs.getString("titulo");
        c.contenido = rs.getString("contenido");
        c.orden = rs.getInt("orden");
        c.activo = rs.getBoolean("activo");
        return c;
    }
}
