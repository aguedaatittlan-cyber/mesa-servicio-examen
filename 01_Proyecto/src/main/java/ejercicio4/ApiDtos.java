package ejercicio4;

import ejercicio1.Solicitud.Prioridad;
import ejercicio1.Solicitud.Tipo;
import ejercicio2.Estado;
import ejercicio2.EventoTransicion;
import ejercicio3.entidad.Cliente;
import ejercicio3.servicio.SolicitudService.Resumen;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Page;

public final class ApiDtos {
    private ApiDtos() {}

    public record ClienteDto(Long id, String nombre, String documento, String correo, Cliente.Tipo tipo) {
        static ClienteDto desde(Cliente cliente) {
            return new ClienteDto(cliente.id, cliente.nombre, cliente.documento, cliente.correo, cliente.tipo);
        }
    }
    public record SolicitudDto(Long id, String codigo, Long clienteId, String cliente, String tecnico,
            Tipo tipo, int equipos, Prioridad prioridad, BigDecimal total, Estado estado,
            Instant fecha, Long version) {
        static SolicitudDto desde(Resumen r) {
            return new SolicitudDto(r.id(), r.codigo(), r.clienteId(), r.cliente(), r.tecnico(), r.tipo(),
                    r.equipos(), r.prioridad(), r.total(), r.estado(), r.fecha(), r.version());
        }
    }
    public record CambioEstado(@NotNull @Min(0) Long version, @NotNull Estado estadoDestino,
            @Positive Long tecnicoId, @Size(max=300) String detalle) {}
    public record EventoDto(String codigo, Estado anterior, Estado nuevo, Instant fecha, String detalle) {
        static EventoDto desde(EventoTransicion e) {
            return new EventoDto(e.idSolicitud(), e.anterior(), e.nuevo(), e.fecha(), e.detalle());
        }
    }
    public record Pagina<T>(List<T> registros, int page, int size, long total, int paginas) {
        static <T> Pagina<T> desde(Page<T> p) {
            return new Pagina<>(p.getContent(), p.getNumber(), p.getSize(), p.getTotalElements(), p.getTotalPages());
        }
    }
    public record Carga(Long tecnicoId, String nombre, long solicitudes) {}
    public record Dashboard(long total, Map<Estado,Long> estados, long urgentesAbiertas,
                            BigDecimal ingresos, List<Carga> carga) {}
    public record ErrorDto(String codigo, String mensaje, Instant fecha) {}
}