package ejercicio2;

import ejercicio1.Calculadora;
import ejercicio1.Solicitud;
import java.time.Clock;
import java.util.List;

public final class DemoAtencion {
    public static void main(String[] args) {
        var auditoria = new Auditoria();
        var adaptador = new AdaptadorNotificador(new NotificadorLegacy());
        var avisos = new NotificacionCliente("cliente@ejemplo.test", adaptador);
        var servicio = new ServicioAtencion(new Calculadora(), Clock.systemUTC());
        var solicitud = servicio.registrar("SOL-001",
                Solicitud.desde("SOFTWARE", 6, "CRITICA", true), List.of(avisos, auditoria));

        System.out.println("Total S/ " + solicitud.costo().total());
        solicitud.asignar("TEC-07");
        solicitud.iniciar();
        solicitud.esperar("Pendiente de respuesta del cliente");
        solicitud.reanudar("Cliente confirmó disponibilidad");
        solicitud.resolver("Configuración corregida y verificada");
        System.out.println("Estado final: " + solicitud.estado());
        System.out.println("Eventos de auditoría: " + auditoria.eventos().size());
        auditoria.eventos().forEach(System.out::println);
    }
}