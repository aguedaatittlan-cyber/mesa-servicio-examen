package ejercicio2;

import java.util.ArrayList;
import java.util.List;

public final class Auditoria implements ObservadorTransicion {
    private final List<EventoTransicion> eventos = new ArrayList<>();

    @Override
    public synchronized void recibir(EventoTransicion evento) {
        eventos.add(evento);
    }

    public synchronized List<EventoTransicion> eventos() {
        return List.copyOf(eventos);
    }
}