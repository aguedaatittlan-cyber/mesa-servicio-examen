package ejercicio2;

import java.util.Objects;

public final class NotificacionCliente implements ObservadorTransicion {
    private final String destino;
    private final Notificador notificador;

    public NotificacionCliente(String destino, Notificador notificador) {
        this.destino = Objects.requireNonNull(destino);
        this.notificador = Objects.requireNonNull(notificador);
    }

    @Override
    public void recibir(EventoTransicion evento) {
        notificador.notificar(destino, "Solicitud " + evento.idSolicitud()
                + " pasó de " + evento.anterior() + " a " + evento.nuevo()
                + " en " + evento.fecha());
    }
}