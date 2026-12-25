package proyectasaber.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import proyectasaber.repository.jpa.SecretoCifradoConverter;

/**
 * Configuracion de la pasarela Wompi. Los cuatro secretos (incluida la public
 * key, como hacia el DAO original) se cifran en la base de datos.
 */
@Entity
@Table(name = "servicio_pagos_wompi")
public class ConfiguracionPagosWompi {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_servicio_pagos_wompi")
    private int idServicioPagosWompi;

    @Column(name = "proveedor_servicio_pagos_wompi", length = 100)
    public String proveedorServicioPagosWompi;

    @Column(name = "url_base_servicio_pagos_wompi", length = 255)
    public String urlBaseServicioPagosWompi;

    @Convert(converter = SecretoCifradoConverter.class)
    @Column(name = "public_key_servicio_pagos_wompi", length = 512)
    public String publicKey;

    @Convert(converter = SecretoCifradoConverter.class)
    @Column(name = "private_key_cifrada_servicio_pagos_wompi", length = 512)
    public String privateKey;

    @Convert(converter = SecretoCifradoConverter.class)
    @Column(name = "integrity_secret_cifrado_servicio_pagos_wompi", length = 512)
    public String integritySecret;

    @Convert(converter = SecretoCifradoConverter.class)
    @Column(name = "events_secret_cifrado_servicio_pagos_wompi", length = 512)
    public String eventsSecret;

    @Column(name = "activo_servicio_pagos_wompi", nullable = false)
    public boolean activo;

    public ConfiguracionPagosWompi() {}

    public int getIdServicioPagosWompi() { return idServicioPagosWompi; }
    public void setIdServicioPagosWompi(int idServicioPagosWompi) { this.idServicioPagosWompi = idServicioPagosWompi; }
}
