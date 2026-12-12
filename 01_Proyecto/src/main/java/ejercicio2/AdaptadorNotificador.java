package ejercicio2;

import java.util.Objects;

public final class AdaptadorNotificador implements Notificador {
    private final NotificadorLegacy legado;

    public AdaptadorNotificador(NotificadorLegacy legado) {
        this.legado = Objects.requireNonNull(legado);
    }

    @Override
    public void notificar(String destino, String mensaje) {
        legado.enviar(destino, mensaje);
    }
}