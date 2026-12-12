package ejercicio2;

import ejercicio1.Calculadora;
import ejercicio1.Solicitud;
import java.time.Clock;
import java.util.List;
import java.util.Objects;

public final class ServicioAtencion {
    private final Calculadora calculadora;
    private final Clock reloj;

    public ServicioAtencion(Calculadora calculadora, Clock reloj) {
        this.calculadora = Objects.requireNonNull(calculadora);
        this.reloj = Objects.requireNonNull(reloj);
    }

    public SolicitudAtencion restaurar(String id, Solicitud datos, Estado estado, String tecnico,
                                       List<ObservadorTransicion> observadores) {
        var solicitud = registrar(id, datos, observadores);
        solicitud.restaurar(estado, tecnico);
        return solicitud;
    }

    public SolicitudAtencion registrar(String id, Solicitud datos,
                                       List<ObservadorTransicion> observadores) {
        return new SolicitudAtencion(id, calculadora.calcular(datos), reloj, observadores);
    }
}