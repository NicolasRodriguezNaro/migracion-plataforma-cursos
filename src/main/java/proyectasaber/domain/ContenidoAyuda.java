package proyectasaber.domain;

/**
 * Contenido informativo de las paginas de ayuda, contacto y terminos.
 * Mapea la tabla independiente centro_ayuda (sin claves foraneas).
 */
public class ContenidoAyuda {

    private int idContenido;
    public String seccion;
    public String titulo;
    public String contenido;
    public int orden;
    public boolean activo;

    public ContenidoAyuda() {}

    public int getIdContenido() { return idContenido; }
    public void setIdContenido(int idContenido) { this.idContenido = idContenido; }
}
