package proyectasaber.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "configuracion_pagos_terceros")
public class ConfiguracionPagosTercerosEntidad {

    @Id
    @Column(name = "id_configuracion_pagos_terceros")
    private int idConfiguracion;

    @Column(name = "activo_pagos_terceros", nullable = false)
    public boolean activo;

    @Column(name = "ambiente_pagos_terceros", nullable = false, length = 20)
    public String ambiente = "sandbox";

    @Column(name = "api_key_cifrada", columnDefinition = "TEXT")
    public String apiKeyCifrada;

    @Column(name = "user_principal_id", length = 100)
    public String userPrincipalId;

    public int getIdConfiguracion() { return idConfiguracion; }
    public void setIdConfiguracion(int idConfiguracion) { this.idConfiguracion = idConfiguracion; }
}
