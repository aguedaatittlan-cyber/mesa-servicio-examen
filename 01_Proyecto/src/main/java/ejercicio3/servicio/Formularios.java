package ejercicio3.servicio;

import ejercicio3.entidad.Cliente;
import ejercicio3.entidad.Tecnico;
import ejercicio1.Solicitud.Tipo;
import ejercicio1.Solicitud.Prioridad;
import ejercicio2.Estado;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;

public final class Formularios {
    private Formularios() {}

    public record DatosCliente(@NotBlank @Size(max=100) String nombre,
            @NotBlank @Pattern(regexp="[A-Za-z0-9-]{3,20}") String documento,
            @NotBlank @Email @Size(max=150) String correo, @NotNull Cliente.Tipo tipo) {}
    public record DatosTecnico(@NotBlank @Size(max=100) String nombre,
            @NotNull Tecnico.Especialidad especialidad, boolean activo) {}

    public record Alta(@NotNull @Positive Long clienteId, @NotNull Tipo tipo,
            @NotNull @Min(1) @Max(10) Integer equipos, @NotNull Prioridad prioridad) {}
    public record Edicion(@NotNull @Min(0) Long version, @NotNull Tipo tipo,
            @NotNull @Min(1) @Max(10) Integer equipos, @NotNull Prioridad prioridad) {}

    public enum Accion { ASIGNAR, INICIAR, ESPERAR, REANUDAR, RESOLVER, CANCELAR }
    public record Cambio(@NotNull @Min(0) Long version, @NotNull Accion accion,
            @Positive Long tecnicoId, @Size(max=300) String detalle) {}

    public record Filtro(Estado estado, Prioridad prioridad, @Positive Long tecnicoId,
            @Positive Long clienteId,
            @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate desde,
            @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate hasta) {}
}