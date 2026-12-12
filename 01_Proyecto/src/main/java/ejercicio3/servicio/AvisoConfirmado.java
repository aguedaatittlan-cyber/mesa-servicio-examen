package ejercicio3.servicio;

import ejercicio2.AdaptadorNotificador;
import ejercicio2.NotificacionCliente;
import ejercicio2.NotificadorLegacy;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class AvisoConfirmado {
    private final AdaptadorNotificador adaptador = new AdaptadorNotificador(new NotificadorLegacy());

    @TransactionalEventListener
    public void notificar(SolicitudService.Aviso aviso) {
        new NotificacionCliente(aviso.correo(), adaptador).recibir(aviso.evento());
    }
}