package ejercicio4;

import ejercicio3.servicio.CatalogoService;
import ejercicio3.servicio.Formularios.*;
import ejercicio3.servicio.SolicitudService;
import ejercicio4.ApiDtos.*;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class ApiController {
    private final CatalogoService catalogo;
    private final SolicitudService solicitudes;
    private final SolicitudesApi altas;

    public ApiController(CatalogoService catalogo, SolicitudService solicitudes, SolicitudesApi altas) {
        this.catalogo = catalogo;
        this.solicitudes = solicitudes;
        this.altas = altas;
    }

    @GetMapping("/clientes")
    public List<ClienteDto> clientes() {
        return catalogo.clientes().stream().map(ClienteDto::desde).toList();
    }

    @PostMapping("/clientes")
    @ResponseStatus(HttpStatus.CREATED)
    public ClienteDto crearCliente(@RequestBody @Valid DatosCliente datos) {
        return ClienteDto.desde(catalogo.guardarCliente(null, datos));
    }

    @GetMapping("/solicitudes")
    public Pagina<SolicitudDto> solicitudes(@Valid @ModelAttribute Filtro filtro,
            @RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="10") int size) {
        return Pagina.desde(solicitudes.buscar(filtro, page, size).map(SolicitudDto::desde));
    }

    @GetMapping("/solicitudes/{id}")
    public SolicitudDto detalle(@PathVariable long id) {
        return SolicitudDto.desde(solicitudes.detalle(id).solicitud());
    }

    @PostMapping("/solicitudes")
    public ResponseEntity<SolicitudDto> crear(@RequestHeader("Idempotency-Key") String clave, @RequestBody @Valid Alta alta) {
        var creacion = altas.crear(clave, alta);
        if (!creacion.primera()) return ResponseEntity.ok(creacion.solicitud());
        return ResponseEntity.created(URI.create("/api/solicitudes/" + creacion.solicitud().id()))
                .body(creacion.solicitud());
    }

    @PatchMapping("/solicitudes/{id}/estado")
    public SolicitudDto cambiar(@PathVariable long id, @RequestBody @Valid CambioEstado cambio) {
        return altas.cambiar(id, cambio);
    }

    @GetMapping("/solicitudes/{id}/historial")
    public List<EventoDto> historial(@PathVariable long id) {
        return solicitudes.detalle(id).historial().stream().map(EventoDto::desde).toList();
    }

    @GetMapping("/dashboard")
    public Dashboard dashboard() {
        var datos = solicitudes.indicadores();
        return new Dashboard(datos.total(), datos.estados(), datos.urgentesAbiertas(), datos.ingresos(),
                datos.carga().stream().map(c -> new Carga(c.getId(), c.getNombre(), c.getCantidad())).toList());
    }
}