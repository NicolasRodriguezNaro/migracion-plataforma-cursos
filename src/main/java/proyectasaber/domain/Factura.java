package proyectasaber.domain;

import java.math.BigDecimal;
import java.util.Date;

public class Factura {

    private int idFactura;
    public String numeroFactura;
    public String referenciaWompiFactura;
    public String urlFacturaExternaFactura;
    public Date fechaEmisionFactura;
    public BigDecimal montoTotalFactura;
    public String estadoFactura;
    public int idPago;

    public Factura() {}

    public int getIdFactura() { return idFactura; }
    public void setIdFactura(int idFactura) { this.idFactura = idFactura; }
}
