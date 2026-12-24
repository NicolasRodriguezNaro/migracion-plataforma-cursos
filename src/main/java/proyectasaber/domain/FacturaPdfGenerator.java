package proyectasaber.domain;

import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.logging.Logger;
import proyectasaber.util.LogUtil;

public class FacturaPdfGenerator {

    private static final Logger LOG = Logger.getLogger(FacturaPdfGenerator.class.getName());

    private static final Color AZUL = new Color(0, 59, 102);
    private static final Color AZUL_CORPORATIVO = new Color(0, 118, 180);
    private static final Color AZUL_CLARO = new Color(230, 244, 251);
    private static final Color GRIS = new Color(83, 104, 121);
    private static final Color TEXTO = new Color(23, 43, 61);
    private static final Color BORDE = new Color(217, 228, 233);

    public static byte[] generarFactura(String numeroFactura, Date fechaEmision,
                                         String clienteNombre, String clienteEmail, String planNombre,
                                         BigDecimal montoTotal, String metodoPago, String transaccionWompi,
                                         String estado) {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try {
            Document doc = new Document(PageSize.A4, 50, 50, 50, 50);
            PdfWriter.getInstance(doc, baos);
            doc.open();

            String fechaStr = fechaEmision != null
                    ? new SimpleDateFormat("dd 'de' MMMM 'de' yyyy, HH:mm", new java.util.Locale("es", "ES")).format(fechaEmision)
                    : "N/A";

            // Encabezado
            Paragraph marca = new Paragraph("ProyectaSaber",
                    FontFactory.getFont(FontFactory.HELVETICA_BOLD, 22, AZUL));
            doc.add(marca);
            Paragraph sub = new Paragraph("Una marca de Proyectando L\u00edderes",
                    FontFactory.getFont(FontFactory.HELVETICA, 10, GRIS));
            doc.add(sub);
            doc.add(new Paragraph(" "));

            Paragraph titulo = new Paragraph("FACTURA DE VENTA",
                    FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, TEXTO));
            titulo.setAlignment(Element.ALIGN_RIGHT);
            doc.add(titulo);

            Paragraph datosFactura = new Paragraph(
                    "No. " + numeroFactura + "\nFecha de emision: " + fechaStr + "\nEstado: " + (estado != null ? estado : "EMITIDA"),
                    FontFactory.getFont(FontFactory.HELVETICA, 10, GRIS));
            datosFactura.setAlignment(Element.ALIGN_RIGHT);
            doc.add(datosFactura);
            doc.add(new Paragraph(" "));

            // Linea
            PdfPTable linea = new PdfPTable(1);
            linea.setWidthPercentage(100);
            PdfPCell celdaLinea = new PdfPCell(new Phrase(" "));
            celdaLinea.setBorder(Rectangle.BOTTOM);
            celdaLinea.setBorderColor(AZUL_CORPORATIVO);
            celdaLinea.setBorderWidth(2f);
            linea.addCell(celdaLinea);
            doc.add(linea);
            doc.add(new Paragraph(" "));

            // Datos del cliente
            Paragraph clienteTitulo = new Paragraph("Datos del cliente",
                    FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, TEXTO));
            doc.add(clienteTitulo);
            doc.add(new Paragraph(
                    (clienteNombre != null ? clienteNombre : "-") + "\n" + (clienteEmail != null ? clienteEmail : "-"),
                    FontFactory.getFont(FontFactory.HELVETICA, 10, GRIS)));
            doc.add(new Paragraph(" "));

            // Detalle
            PdfPTable tabla = new PdfPTable(new float[]{3, 1, 1});
            tabla.setWidthPercentage(100);

            tabla.addCell(encabezado("Descripcion"));
            tabla.addCell(encabezado("Cantidad"));
            tabla.addCell(encabezado("Valor"));

            tabla.addCell(celda("Suscripcion " + (planNombre != null ? planNombre : "") + " - ProyectaSaber"));
            tabla.addCell(celda("1"));
            tabla.addCell(celda(formatearCOP(montoTotal)));

            doc.add(tabla);
            doc.add(new Paragraph(" "));

            // Totales
            PdfPTable totales = new PdfPTable(new float[]{3, 1});
            totales.setWidthPercentage(60);
            totales.setHorizontalAlignment(Element.ALIGN_RIGHT);
            totales.addCell(celdaSinBorde("Total", true));
            totales.addCell(celdaSinBorde(formatearCOP(montoTotal), true));
            doc.add(totales);
            doc.add(new Paragraph(" "));

            // Pago
            Paragraph pagoTitulo = new Paragraph("Informacion del pago",
                    FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, TEXTO));
            doc.add(pagoTitulo);
            doc.add(new Paragraph(
                    "Metodo de pago: " + (metodoPago != null && !metodoPago.isEmpty() ? metodoPago : "WOMPI")
                    + "\nReferencia Wompi: " + (transaccionWompi != null && !transaccionWompi.isEmpty() ? transaccionWompi : "-")
                    + "\nEstado del pago: APROBADO",
                    FontFactory.getFont(FontFactory.HELVETICA, 10, GRIS)));
            doc.add(new Paragraph(" "));

            Paragraph pie = new Paragraph(
                    "Gracias por tu compra. Esta factura fue emitida electronicamente por ProyectaSaber,\n"
                    + "una marca de Proyectando L\u00edderes. Para soporte escribenos a soporte@micursossof.com",
                    FontFactory.getFont(FontFactory.HELVETICA, 9, GRIS));
            pie.setAlignment(Element.ALIGN_CENTER);
            doc.add(pie);

            doc.close();
        } catch (Exception e) {
            LogUtil.error(LOG, "FacturaPdfGenerator.generarFactura", e);
            throw new RuntimeException("Error generando factura PDF: " + e.getMessage(), e);
        }
        return baos.toByteArray();
    }

    private static PdfPCell encabezado(String texto) {
        PdfPCell c = new PdfPCell(new Phrase(texto, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, TEXTO)));
        c.setBackgroundColor(AZUL_CLARO);
        c.setBorderColor(BORDE);
        c.setPadding(8);
        return c;
    }

    private static PdfPCell celda(String texto) {
        PdfPCell c = new PdfPCell(new Phrase(texto, FontFactory.getFont(FontFactory.HELVETICA, 10, TEXTO)));
        c.setBorderColor(BORDE);
        c.setPadding(8);
        return c;
    }

    private static PdfPCell celdaSinBorde(String texto, boolean negrita) {
        PdfPCell c = new PdfPCell(new Phrase(texto,
                FontFactory.getFont(negrita ? FontFactory.HELVETICA_BOLD : FontFactory.HELVETICA, 11, TEXTO)));
        c.setBorder(Rectangle.NO_BORDER);
        c.setPadding(6);
        c.setHorizontalAlignment(Element.ALIGN_RIGHT);
        return c;
    }

    private static String formatearCOP(BigDecimal valor) {
        if (valor == null) valor = BigDecimal.ZERO;
        return "$" + String.format(new java.util.Locale("es", "CO"), "%,.0f", valor);
    }
}
