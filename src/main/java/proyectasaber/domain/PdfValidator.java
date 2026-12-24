package proyectasaber.domain;

import com.lowagie.text.pdf.PdfArray;
import com.lowagie.text.pdf.PdfDictionary;
import com.lowagie.text.pdf.PdfName;
import com.lowagie.text.pdf.PdfReader;

/**
 * JAVA-003: validacion estructural de PDF y rechazo de contenido activo.
 * No reemplaza un antivirus, pero evita aceptar archivos que solo tienen la
 * cabecera %PDF- y bloquea JavaScript, acciones de lanzamiento, adjuntos,
 * XFA y acciones automaticas.
 */
public final class PdfValidator {

    private PdfValidator() {
    }

    public static boolean esPdfSeguro(String ruta) {
        if (ruta == null || ruta.trim().isEmpty()) return false;
        try (PdfReader reader = new PdfReader(ruta)) {
            if (reader.isEncrypted() || reader.getNumberOfPages() <= 0) return false;

            PdfDictionary catalog = reader.getCatalog();
            if (catalog == null) return false;
            if (catalog.get(PdfName.OPENACTION) != null) return false;
            if (catalog.get(PdfName.AA) != null) return false;
            if (catalog.get(PdfName.RICHMEDIA) != null) return false;

            PdfDictionary names = catalog.getAsDict(PdfName.NAMES);
            if (names != null) {
                if (names.get(PdfName.JAVASCRIPT) != null) return false;
                if (names.get(PdfName.EMBEDDEDFILES) != null) return false;
                if (names.get(new PdfName("EmbeddedFile")) != null) return false;
            }

            PdfDictionary acroForm = catalog.getAsDict(PdfName.ACROFORM);
            if (acroForm != null && acroForm.get(PdfName.XFA) != null) return false;

            for (int i = 1; i <= reader.getNumberOfPages(); i++) {
                PdfDictionary page = reader.getPageN(i);
                if (page == null) continue;
                if (page.get(PdfName.AA) != null) return false;
                PdfArray annots = page.getAsArray(PdfName.ANNOTS);
                if (annots == null) continue;
                for (int j = 0; j < annots.size(); j++) {
                    PdfDictionary annot = annots.getAsDict(j);
                    if (annot == null) continue;
                    if (annot.get(PdfName.AA) != null) return false;
                    if (annot.get(PdfName.RICHMEDIA) != null) return false;
                    PdfDictionary action = annot.getAsDict(PdfName.A);
                    if (action != null) {
                        PdfName s = action.getAsName(PdfName.S);
                        if (PdfName.JAVASCRIPT.equals(s) || PdfName.LAUNCH.equals(s)) {
                            return false;
                        }
                    }
                }
            }
            return true;
        } catch (Exception | LinkageError e) {
            // Algunos PDFs cifrados requieren BouncyCastle, que la aplicacion
            // no incluye. Si el parser no puede abrirlos, se rechazan.
            return false;
        }
    }
}
