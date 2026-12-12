package ejercicio2;

@FunctionalInterface
public interface Notificador {
    void notificar(String destino, String mensaje);
}