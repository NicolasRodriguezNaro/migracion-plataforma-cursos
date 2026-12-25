package proyectasaber.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "pregunta")
public class Pregunta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_pregunta")
    private int idPregunta;

    @Column(name = "enunciado_pregunta", nullable = false, columnDefinition = "TEXT")
    public String enunciadoPregunta;

    /** Opciones tal como se guardan en la base: arreglo JSON de strings. */
    @Column(name = "opciones_pregunta", columnDefinition = "TEXT")
    private String opcionesPreguntaDb;

    @Transient
    public List<String> opcionesPregunta = new ArrayList<>();

    @Column(name = "respuesta_correcta_pregunta", columnDefinition = "TEXT")
    public String respuestaCorrectaPregunta;

    @Column(name = "id_evaluacion", nullable = false)
    public int idEvaluacion;

    public Pregunta() {}

    @PostLoad
    void cargarOpciones() {
        List<String> lista = new ArrayList<>();
        String opciones = opcionesPreguntaDb;
        if (opciones != null && opciones.trim().startsWith("[")) {
            String limpio = opciones.trim().replaceAll("^\\[|\\]$", "");
            if (!limpio.trim().isEmpty()) {
                for (String o : limpio.split(",")) {
                    lista.add(o.trim().replaceAll("^\"|\"$", ""));
                }
            }
        }
        opcionesPregunta = lista;
    }

    @PrePersist
    @PreUpdate
    void sincronizarOpciones() {
        opcionesPreguntaDb = opcionesAJson(opcionesPregunta);
    }

    /** Mismo formato que PreguntaDAO.opcionesAJson. */
    public static String opcionesAJson(List<String> opciones) {
        if (opciones == null || opciones.isEmpty()) return "[]";
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < opciones.size(); i++) {
            String o = String.valueOf(opciones.get(i)).replace("\\", "\\\\").replace("\"", "\\\"");
            sb.append("\"").append(o).append("\"");
            if (i < opciones.size() - 1) sb.append(",");
        }
        sb.append("]");
        return sb.toString();
    }

    public int getIdPregunta() { return idPregunta; }
    public void setIdPregunta(int idPregunta) { this.idPregunta = idPregunta; }
}
