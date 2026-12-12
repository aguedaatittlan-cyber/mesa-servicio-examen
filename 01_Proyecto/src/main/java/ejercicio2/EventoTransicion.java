package ejercicio2;

import java.time.Instant;

public record EventoTransicion(String idSolicitud, Estado anterior, Estado nuevo,
                               Instant fecha, String detalle) {}