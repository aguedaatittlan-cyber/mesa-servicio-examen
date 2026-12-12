package ejercicio3.web;

import ejercicio3.entidad.Cliente;
import ejercicio3.entidad.Tecnico;
import ejercicio3.servicio.CatalogoService;
import ejercicio3.servicio.Formularios.*;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
public class CatalogoController {
    private final CatalogoService servicio;
    public CatalogoController(CatalogoService servicio) { this.servicio = servicio; }

    @GetMapping("/clientes")
    String clientes(@RequestParam(required=false) Long editar, Model modelo) {
        modelo.addAttribute("clientes", servicio.clientes());
        modelo.addAttribute("cliente", editar == null ? new Cliente() : servicio.cliente(editar));
        modelo.addAttribute("tipos", Cliente.Tipo.values());
        return "clientes";
    }

    @PostMapping("/clientes/guardar")
    String cliente(@RequestParam(required=false) Long id, @Valid @ModelAttribute DatosCliente datos) {
        servicio.guardarCliente(id, datos);
        return "redirect:/clientes";
    }

    @PostMapping("/clientes/{id}/eliminar")
    String eliminarCliente(@PathVariable long id) {
        servicio.eliminarCliente(id);
        return "redirect:/clientes";
    }

    @GetMapping("/tecnicos")
    String tecnicos(@RequestParam(required=false) Long editar, Model modelo) {
        modelo.addAttribute("tecnicos", servicio.tecnicos());
        modelo.addAttribute("tecnico", editar == null ? new Tecnico() : servicio.tecnico(editar));
        modelo.addAttribute("especialidades", Tecnico.Especialidad.values());
        return "tecnicos";
    }

    @PostMapping("/tecnicos/guardar")
    String tecnico(@RequestParam(required=false) Long id, @Valid @ModelAttribute DatosTecnico datos) {
        servicio.guardarTecnico(id, datos);
        return "redirect:/tecnicos";
    }

    @PostMapping("/tecnicos/{id}/eliminar")
    String eliminarTecnico(@PathVariable long id) {
        servicio.eliminarTecnico(id);
        return "redirect:/tecnicos";
    }
}