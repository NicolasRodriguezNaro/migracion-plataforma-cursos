package proyectasaber.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Catalogo RBAC de la tabla rol. */
@Entity
@Table(name = "rol")
public class RolSistema {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_rol")
    private int idRol;

    @Column(name = "codigo_rol", nullable = false, length = 50)
    public String codigoRol;

    @Column(name = "nombre_rol", nullable = false, length = 100)
    public String nombreRol;

    @Column(name = "descripcion_rol", length = 255)
    public String descripcionRol;

    @Column(name = "activo_rol", nullable = false)
    public boolean activoRol;

    public RolSistema() {}

    public int getIdRol() { return idRol; }
    public void setIdRol(int idRol) { this.idRol = idRol; }
}
