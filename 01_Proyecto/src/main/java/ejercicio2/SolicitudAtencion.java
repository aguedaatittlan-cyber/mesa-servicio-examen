package ejercicio2;

import ejercicio1.Calculadora.Desglose;
import java.time.Clock;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

public final class SolicitudAtencion {
    public record Resultado(EventoTransicion evento, List<String> fallosDeEntrega) {}

    private final String id;
    private final Desglose costo;
    private final Clock reloj;
    private final List<ObservadorTransicion> observadores;
    private EstadoSolicitud estado = new EstadoSolicitud.Registrada();
    private String tecnico;

    SolicitudAtencion(String id, Desglose costo, Clock reloj,
                      List<ObservadorTransicion> observadores) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("El ID es obligatorio");
        }
        this.id = id;
        this.costo = costo;
        this.reloj = reloj;
        this.observadores = List.copyOf(new LinkedHashSet<>(observadores));
    }

    void restaurar(Estado estadoPersistido, String tecnicoAsignado) {
        estado = switch (estadoPersistido) {
            case REGISTRADA -> new EstadoSolicitud.Registrada();
            case ASIGNADA -> new EstadoSolicitud.Asignada();
            case EN_ATENCION -> new EstadoSolicitud.EnAtencion();
            case EN_ESPERA -> new EstadoSolicitud.EnEspera();
            case RESUELTA -> new EstadoSolicitud.Resuelta();
            case CANCELADA -> new EstadoSolicitud.Cancelada();
        };
        tecnico = tecnicoAsignado;
    }

    public String id() { return id; }
    public Desglose costo() { return costo; }
    public synchronized Estado estado() { return estado.codigo(); }
    public synchronized String tecnico() { return tecnico; }

    public synchronized Resultado asignar(String tecnico) {
        return cambiar(estado.asignar(tecnico), tecnico, tecnico);
    }

    public synchronized Resultado iniciar() {
        return cambiar(estado.iniciar(tecnico), "Inicio de atención", tecnico);
    }

    public synchronized Resultado esperar(String motivo) {
        return cambiar(estado.esperar(motivo), motivo, tecnico);
    }

    public synchronized Resultado reanudar(String observacion) {
        return cambiar(estado.reanudar(observacion), observacion, tecnico);
    }

    public synchronized Resultado resolver(String diagnostico) {
        return cambiar(estado.resolver(diagnostico), diagnostico, tecnico);
    }

    public synchronized Resultado cancelar(String motivo) {
        return cambiar(estado.cancelar(motivo), motivo, tecnico);
    }

    private Resultado cambiar(EstadoSolicitud siguiente, String detalle, String tecnicoResultante) {
        var evento = new EventoTransicion(id, estado.codigo(), siguiente.codigo(),
                                          reloj.instant(), detalle);
        estado = siguiente;
        tecnico = tecnicoResultante;
        var fallos = new ArrayList<String>();
        for (var observador : observadores) {
            try {
                observador.recibir(evento);
            } catch (RuntimeException fallo) {
                fallos.add(observador.getClass().getSimpleName() + ": " + fallo.getMessage());
            }
        }
        return new Resultado(evento, List.copyOf(fallos));
    }
}