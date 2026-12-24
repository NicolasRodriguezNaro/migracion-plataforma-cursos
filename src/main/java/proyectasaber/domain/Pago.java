package proyectasaber.domain;

import java.math.BigDecimal;
import java.util.Date;
import proyectasaber.domain.enums.EstadoPago;

public class Pago {

    private int idPago;
    public BigDecimal montoPago;
    public Date fechaPago;
    public String metodoPago;
    public EstadoPago estadoPago;
    public String referenciaWompiPago;
    public int idSuscripcion;
    public Factura facturaPago;

    public Pago() {}

    public int getIdPago() { return idPago; }
    public void setIdPago(int idPago) { this.idPago = idPago; }
}
