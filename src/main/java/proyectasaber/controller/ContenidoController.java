package proyectasaber.controller;

import proyectasaber.domain.ContenidoAyuda;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import proyectasaber.repository.jdbc.ContenidoAyudaDAO;
import proyectasaber.service.ContenidoService;
import proyectasaber.util.ErrorUtil;

import java.util.List;

/**
 * Contenido de las paginas informativas (tabla centro_ayuda).
 * Equivalente REST de ContenidoServlet.
 *
 * - GET ?accion=ayuda     : preguntas frecuentes del centro de ayuda.
 * - GET ?accion=contacto  : datos de contacto.
 * - GET ?accion=terminos  : clausulas de terminos y condiciones.
 */
@RestController
@RequestMapping(value = "/api/contenido", produces = "application/json;charset=UTF-8")
public class ContenidoController {

    private final ContenidoService contenidoService;

    public ContenidoController(ContenidoService contenidoService) {
        this.contenidoService = contenidoService;
    }

    @GetMapping
    public ResponseEntity<String> listar(@RequestParam(required = false) String accion) {
        String seccion;
        if ("ayuda".equals(accion)) seccion = ContenidoAyudaDAO.SECCION_AYUDA;
        else if ("contacto".equals(accion)) seccion = ContenidoAyudaDAO.SECCION_CONTACTO;
        else if ("terminos".equals(accion)) seccion = ContenidoAyudaDAO.SECCION_TERMINOS;
        else {
            return ResponseEntity.ok("{\"error\":\"Accion no valida\"}");
        }
        try {
            return ResponseEntity.ok(listaJson(contenidoService.listarPorSeccion(seccion)));
        } catch (Exception e) {
            ErrorUtil.registrar(e, "No se pudo procesar la solicitud");
            return ResponseEntity.status(ErrorUtil.estadoPara(e))
                    .body("{\"error\":\"" + ErrorUtil.escapar("No se pudo procesar la solicitud") + "\"}");
        }
    }

    private String listaJson(List<ContenidoAyuda> lista) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < lista.size(); i++) {
            ContenidoAyuda c = lista.get(i);
            if (i > 0) sb.append(",");
            sb.append("{\"id\":").append(c.getIdContenido())
              .append(",\"titulo\":\"").append(escapeJson(c.titulo)).append("\"")
              .append(",\"contenido\":\"").append(escapeJson(c.contenido)).append("\"")
              .append(",\"orden\":").append(c.orden)
              .append("}");
        }
        return sb.append("]").toString();
    }

    private String escapeJson(String s) {
        return proyectasaber.domain.JsonUtil.escape(s);
    }
}
