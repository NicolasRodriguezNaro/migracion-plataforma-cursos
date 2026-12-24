package proyectasaber.domain;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.util.logging.Logger;
import proyectasaber.util.LogUtil;

public class CertificadoPdfGenerator {

    private static final Logger LOG = Logger.getLogger(CertificadoPdfGenerator.class.getName());

    private static final Color FONDO = new Color(244, 248, 250);
    private static final Color AZUL_PROFUNDO = new Color(0, 59, 102);
    private static final Color AZUL_CORPORATIVO = new Color(0, 118, 180);
    private static final Color AZUL_CIELO = new Color(99, 206, 245);
    private static final Color AZUL_VINCULO = new Color(0, 90, 144);
    private static final Color GRIS_SECUNDARIO = new Color(83, 104, 121);
    private static final Color GRAFITO = new Color(23, 43, 61);

    public static byte[] generarCertificado(String nombreEstudiante, String nombreCurso,
                                             Date fechaEmision, String codigoVerificacion,
                                             String firmaDigital, String baseUrl) {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try {
            // El certificado se genera en A4 vertical con tipografia ajustada
            // para que todo el contenido quepa en una sola pagina.
            Rectangle pageSize = PageSize.A4;
            Document doc = new Document(pageSize, 45, 45, 60, 40);
            PdfWriter writer = PdfWriter.getInstance(doc, baos);
            doc.open();

            float W = pageSize.getWidth();
            float H = pageSize.getHeight();

            PdfContentByte cbUnder = writer.getDirectContentUnder();
            drawBackground(cbUnder, W, H);
            drawBorder(cbUnder, W, H);

            String fechaStr = (fechaEmision != null)
                    ? new SimpleDateFormat("dd 'de' MMMM 'de' yyyy", new java.util.Locale("es", "ES")).format(fechaEmision)
                    : "N/A";

            doc.add(createHeader());
            doc.add(createDecorativeLine());
            doc.add(createTitle());
            doc.add(createLabel("Se certifica que el/la estudiante:"));
            doc.add(createStudentName(nombreEstudiante));
            doc.add(createDecorativeLine());
            doc.add(createLabel("ha completado satisfactoriamente el curso:"));
            doc.add(createCourseName(nombreCurso));
            doc.add(createSpacing(8));
            doc.add(createInfoLabel("Fecha de emision:", fechaStr));
            doc.add(createInfoLabel("Codigo de verificacion:", codigoVerificacion));
            doc.add(createSpacing(5));
            doc.add(createBottomTable(baseUrl + "/api/certificados?verificar=" + codigoVerificacion));
            doc.add(createSpacing(8));
            doc.add(createDecorativeLine());
            doc.add(createFooter());

            doc.close();
        } catch (Exception e) {
            LogUtil.error(LOG, "CertificadoPdfGenerator.generarCertificado", e);
            throw new RuntimeException("Error generando PDF: " + e.getMessage(), e);
        }
        return baos.toByteArray();
    }

    private static void drawBackground(PdfContentByte cb, float W, float H) {
        cb.saveState();
        cb.setColorFill(FONDO);
        cb.rectangle(0, 0, W, H);
        cb.fill();
        cb.restoreState();
    }

    private static void drawBorder(PdfContentByte cb, float W, float H) {
        cb.saveState();
        cb.setColorStroke(AZUL_PROFUNDO);
        cb.setLineWidth(3f);
        cb.roundRectangle(25, 25, W - 50, H - 50, 10);
        cb.stroke();
        cb.setColorStroke(AZUL_CIELO);
        cb.setLineWidth(1f);
        cb.roundRectangle(35, 35, W - 70, H - 70, 8);
        cb.stroke();
        cb.restoreState();
    }

    private static Paragraph createHeader() {
        Paragraph p = new Paragraph();
        p.setAlignment(Element.ALIGN_CENTER);
        p.setSpacingAfter(6);

        Font starFont = FontFactory.getFont(FontFactory.SYMBOL, 14, AZUL_CORPORATIVO);
        Chunk star1 = new Chunk("\u2605 ", starFont);
        Chunk brand = new Chunk("ProyectaSaber", FontFactory.getFont(FontFactory.TIMES_BOLD, 32, AZUL_PROFUNDO));
        Chunk star2 = new Chunk(" \u2605", starFont);
        p.add(star1);
        p.add(brand);
        p.add(star2);

        Paragraph sub = new Paragraph("Una marca de Proyectando L\u00edderes",
                FontFactory.getFont(FontFactory.TIMES_ROMAN, 9, GRIS_SECUNDARIO));
        sub.setAlignment(Element.ALIGN_CENTER);
        sub.setSpacingAfter(4);
        p.add(Chunk.NEWLINE);
        p.add(sub.getChunks().get(0));
        return p;
    }

    private static Paragraph createTitle() {
        Paragraph p = new Paragraph();
        p.setAlignment(Element.ALIGN_CENTER);
        p.setSpacingAfter(14);

        Chunk title = new Chunk("CERTIFICADO DE COMPLETACION",
                FontFactory.getFont(FontFactory.TIMES_BOLD, 24, AZUL_PROFUNDO));
        p.add(title);
        return p;
    }

    private static Paragraph createLabel(String text) {
        Paragraph p = new Paragraph();
        p.setAlignment(Element.ALIGN_CENTER);
        p.setSpacingBefore(6);
        p.setSpacingAfter(6);
        Chunk c = new Chunk(text, FontFactory.getFont(FontFactory.TIMES_ROMAN, 10, GRIS_SECUNDARIO));
        p.add(c);
        return p;
    }

    private static Paragraph createStudentName(String name) {
        Paragraph p = new Paragraph();
        p.setAlignment(Element.ALIGN_CENTER);
        p.setSpacingBefore(4);
        p.setSpacingAfter(6);
        Chunk c = new Chunk(name.toUpperCase(),
                FontFactory.getFont(FontFactory.TIMES_BOLD, 24, GRAFITO));
        p.add(c);
        return p;
    }

    private static Paragraph createCourseName(String course) {
        Paragraph p = new Paragraph();
        p.setAlignment(Element.ALIGN_CENTER);
        p.setSpacingBefore(4);
        p.setSpacingAfter(8);
        Chunk c = new Chunk(course,
                FontFactory.getFont(FontFactory.TIMES_BOLD, 18, AZUL_CORPORATIVO));
        p.add(c);
        return p;
    }

    private static Paragraph createInfoLabel(String label, String value) {
        Paragraph p = new Paragraph();
        p.setAlignment(Element.ALIGN_CENTER);
        p.setSpacingBefore(3);
        p.setSpacingAfter(3);
        Chunk labelChunk = new Chunk(label + " ",
                FontFactory.getFont(FontFactory.TIMES_ROMAN, 9, GRIS_SECUNDARIO));
        Chunk valueChunk = new Chunk(value,
                FontFactory.getFont(FontFactory.TIMES_BOLD, 9, GRAFITO));
        p.add(labelChunk);
        p.add(valueChunk);
        return p;
    }

    private static Paragraph createDecorativeLine() {
        Paragraph p = new Paragraph();
        p.setAlignment(Element.ALIGN_CENTER);
        p.setSpacingBefore(2);
        p.setSpacingAfter(4);

        Font lineFont = FontFactory.getFont(FontFactory.TIMES_ROMAN, 9, AZUL_CIELO);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 8; i++) sb.append("\u2500");
        Chunk line1 = new Chunk("\u2666 ", lineFont);
        Chunk line2 = new Chunk(sb.toString() + " ", lineFont);
        Chunk line3 = new Chunk("\u25C6 ", lineFont);
        Chunk line4 = new Chunk(sb.toString() + " ", lineFont);
        Chunk line5 = new Chunk("\u2666", lineFont);
        p.add(line1);
        p.add(line2);
        p.add(line3);
        p.add(line4);
        p.add(line5);
        return p;
    }

    private static Paragraph createSpacing(int points) {
        Paragraph p = new Paragraph();
        p.setSpacingBefore(points);
        p.setSpacingAfter(0);
        Chunk c = new Chunk(" ", FontFactory.getFont(FontFactory.TIMES_ROMAN, 1));
        p.add(c);
        return p;
    }

    private static PdfPTable createBottomTable(String qrUrl) throws Exception {
        PdfPTable table = new PdfPTable(2);
        table.setWidths(new float[]{1, 1});
        table.setWidthPercentage(100);
        table.setSpacingBefore(10);
        table.setSpacingAfter(10);

        PdfPCell leftCell = new PdfPCell();
        leftCell.setBorder(Rectangle.NO_BORDER);
        leftCell.setHorizontalAlignment(Element.ALIGN_CENTER);
        leftCell.setVerticalAlignment(Element.ALIGN_MIDDLE);

        Image qrImg = generateQrImage(qrUrl);
        if (qrImg != null) {
            qrImg.scaleAbsolute(80, 80);
            leftCell.addElement(qrImg);
            Paragraph qrLabel = new Paragraph("Escanee para verificar",
                    FontFactory.getFont(FontFactory.TIMES_ROMAN, 8, GRIS_SECUNDARIO));
            qrLabel.setAlignment(Element.ALIGN_CENTER);
            qrLabel.setSpacingBefore(5);
            leftCell.addElement(qrLabel);
        }

        PdfPCell rightCell = new PdfPCell();
        rightCell.setBorder(Rectangle.NO_BORDER);
        rightCell.setHorizontalAlignment(Element.ALIGN_CENTER);
        rightCell.setVerticalAlignment(Element.ALIGN_MIDDLE);

        Paragraph sigLine = new Paragraph("\n\n_________________________",
                FontFactory.getFont(FontFactory.TIMES_ROMAN, 9, GRAFITO));
        sigLine.setAlignment(Element.ALIGN_CENTER);
        rightCell.addElement(sigLine);

        Paragraph sigTitle = new Paragraph("Director Academico",
                FontFactory.getFont(FontFactory.TIMES_ROMAN, 9, GRIS_SECUNDARIO));
        sigTitle.setAlignment(Element.ALIGN_CENTER);
        rightCell.addElement(sigTitle);

        Paragraph sigName = new Paragraph("ProyectaSaber",
                FontFactory.getFont(FontFactory.TIMES_BOLD, 9, GRAFITO));
        sigName.setAlignment(Element.ALIGN_CENTER);
        rightCell.addElement(sigName);

        table.addCell(leftCell);
        table.addCell(rightCell);
        return table;
    }

    private static Image generateQrImage(String url) {
        try {
            QRCodeWriter qrWriter = new QRCodeWriter();
            Map<EncodeHintType, Object> hints = new HashMap<>();
            hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M);
            hints.put(EncodeHintType.MARGIN, 1);

            BitMatrix matrix = qrWriter.encode(url, BarcodeFormat.QR_CODE, 150, 150, hints);
            int w = matrix.getWidth();
            int h = matrix.getHeight();
            BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    img.setRGB(x, y, matrix.get(x, y) ? 0x003B66 : 0xFFFFFF);
                }
            }

            Image qrImg = Image.getInstance(img, Color.WHITE, false);
            qrImg.scaleAbsolute(80, 80);
            return qrImg;
        } catch (Exception e) {
            System.err.println("QR no generado: " + e.getMessage());
            return null;
        }
    }

    private static Paragraph createFooter() {
        Paragraph p = new Paragraph();
        p.setAlignment(Element.ALIGN_CENTER);
        p.setSpacingBefore(4);
        Chunk c = new Chunk("ProyectaSaber \u2014 www.micursossof.com",
                FontFactory.getFont(FontFactory.TIMES_ROMAN, 9, GRIS_SECUNDARIO));
        p.add(c);
        return p;
    }
}
