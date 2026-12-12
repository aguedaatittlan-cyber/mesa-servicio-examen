package ejercicio3.web;

import ejercicio1.Solicitud.Prioridad;
import ejercicio1.Solicitud.Tipo;
import ejercicio2.Estado;
import ejercicio3.servicio.CatalogoService;
import ejercicio3.servicio.SolicitudService;
import ejercicio3.servicio.Formularios.*;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
public class SolicitudController {
    private final SolicitudService solicitudes;
    private final CatalogoService catalogo;

    public SolicitudController(SolicitudService solicitudes, CatalogoService catalogo) {
        this.solicitudes = solicitudes;
        this.catalogo = catalogo;
    }

    @GetMapping({"/", "/dashboard"})
    String dashboard(Model m) {
        m.addAttribute("datos", solicitudes.indicadores());
        return "dashboard";
    }

    @GetMapping("/solicitudes")
    String listar(@Valid @ModelAttribute("filtro") Filtro filtro,
                  @RequestParam(defaultValue="0") int page, Model m) {
        m.addAttribute("pagina", solicitudes.buscar(filtro, page));
        m.addAttribute("estados", Estado.values());
        m.addAttribute("clientes", catalogo.clientes());
        m.addAttribute("tecnicos", catalogo.tecnicos());
        return "solicitudes";
    }

    @GetMapping("/solicitudes/nueva")
    String nueva(Model m) {
        m.addAttribute("clientes", catalogo.clientes());
        return "nueva";
    }

    @PostMapping("/solicitudes")
    String registrar(@Valid @ModelAttribute Alta alta) {
        return "redirect:/solicitudes/" + solicitudes.registrar(alta).id();
    }

    @GetMapping("/solicitudes/{id}")
    String detalle(@PathVariable long id, Model m) {
        var datos = solicitudes.detalle(id);
        var fila = datos.solicitud();
        m.addAttribute("fila", fila);
        m.addAttribute("historial", datos.historial());
        m.addAttribute("acciones", accionesVisibles(fila.estado()));
        m.addAttribute("tecnicos", catalogo.tecnicosActivos().stream()
                .filter(t -> t.especialidad.admite(fila.tipo())).toList());
        return "detalle";
    }

    @PostMapping("/solicitudes/{id}/editar")
    String editar(@PathVariable long id, @Valid @ModelAttribute Edicion datos) {
        solicitudes.editar(id, datos);
        return "redirect:/solicitudes/" + id;
    }

    @PostMapping("/solicitudes/{id}/estado")
    String cambiar(@PathVariable long id, @Valid @ModelAttribute Cambio datos) {
        solicitudes.cambiar(id, datos);
        return "redirect:/solicitudes/" + id;
    }

    @PostMapping("/solicitudes/{id}/eliminar")
    String eliminar(@PathVariable long id, @RequestParam long version) {
        solicitudes.eliminar(id, version);
        return "redirect:/solicitudes";
    }

    @ModelAttribute("prioridades") Prioridad[] prioridades() { return Prioridad.values(); }
    @ModelAttribute("tipos") Tipo[] tipos() { return Tipo.values(); }

    // Sugerencias de presentación. La autorización de la transición reside en State.
    private List<Accion> accionesVisibles(Estado estado) {
        return switch (estado) {
            case REGISTRADA -> List.of(Accion.ASIGNAR, Accion.CANCELAR);
            case ASIGNADA -> List.of(Accion.INICIAR, Accion.CANCELAR);
            case EN_ATENCION -> List.of(Accion.ESPERAR, Accion.RESOLVER);
            case EN_ESPERA -> List.of(Accion.REANUDAR);
            case RESUELTA, CANCELADA -> List.of();
        };
    }
}