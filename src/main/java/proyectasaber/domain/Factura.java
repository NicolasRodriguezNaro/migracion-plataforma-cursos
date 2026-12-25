package proyectasaber.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;

import java.math.BigDecimal;
import java.util.Date;

@Entity
@Table(name = "factura")
public class Factura {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_factura")
    private int idFactura;

    @Column(name = "numero_factura", nullable = false, length = 50)
    public String numeroFactura;

    @Column(name = "referencia_wompi_factura", length = 255)
    public String referenciaWompiFactura;

    @Column(name = "url_factura_externa_factura", length = 500)
    public String urlFacturaExternaFactura;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "fecha_emision_factura")
    public Date fechaEmisionFactura;

    @Column(name = "monto_total_factura", nullable = false, precision = 12, scale = 2)
    public BigDecimal montoTotalFactura;

    @Column(name = "estado_factura", nullable = false, length = 50)
    public String estadoFactura;

    @Column(name = "id_pago", nullable = false)
    public int idPago;

    public Factura() {}

    @PrePersist
    void valoresPorDefecto() {
        if (fechaEmisionFactura == null) fechaEmisionFactura = new Date();
        if (estadoFactura == null) estadoFactura = "EMITIDA";
    }

    public int getIdFactura() { return idFactura; }
    public void setIdFactura(int idFactura) { this.idFactura = idFactura; }
}
