package proyectasaber.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Contenido informativo de las paginas de ayuda, contacto y terminos.
 * Mapea la tabla independiente centro_ayuda (sin claves foraneas).
 */
@Entity
@Table(name = "centro_ayuda")
public class ContenidoAyuda {

    public static final String SECCION_AYUDA = "AYUDA";
    public static final String SECCION_CONTACTO = "CONTACTO";
    public static final String SECCION_TERMINOS = "TERMINOS";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_contenido")
    private int idContenido;

    @Column(name = "seccion", nullable = false, length = 20)
    public String seccion;

    @Column(name = "titulo", nullable = false, length = 200)
    public String titulo;

    @Column(name = "contenido", columnDefinition = "TEXT")
    public String contenido;

    @Column(name = "orden")
    public int orden;

    @Column(name = "activo", nullable = false)
    public boolean activo;

    public ContenidoAyuda() {}

    public int getIdContenido() { return idContenido; }
    public void setIdContenido(int idContenido) { this.idContenido = idContenido; }
}
