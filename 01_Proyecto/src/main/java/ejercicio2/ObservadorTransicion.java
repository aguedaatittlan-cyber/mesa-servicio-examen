package ejercicio2;

@FunctionalInterface
public interface ObservadorTransicion {
    void recibir(EventoTransicion evento);
}