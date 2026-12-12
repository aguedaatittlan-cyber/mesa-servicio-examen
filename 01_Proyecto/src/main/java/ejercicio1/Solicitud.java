package ejercicio1;

import java.math.BigDecimal;

public record Solicitud(Tipo tipo, int equipos, Prioridad prioridad, boolean corporativo) {
    public enum Tipo {
        SOFTWARE(60), HARDWARE(100);
        final BigDecimal tarifa;
        Tipo(int soles) { tarifa = BigDecimal.valueOf(soles); }
    }

    public enum Prioridad {
        NORMAL(0), URGENTE(30), CRITICA(70);
        final BigDecimal recargo;
        Prioridad(int soles) { recargo = BigDecimal.valueOf(soles); }
    }

    public Solicitud {
        if (tipo == null || prioridad == null)
            throw new IllegalArgumentException("Tipo y prioridad son obligatorios");
        if (equipos < 1 || equipos > 10)
            throw new IllegalArgumentException("Se requieren de 1 a 10 equipos");
    }

    public static Solicitud desde(String tipo, int equipos, String prioridad, boolean corporativo) {
        if (tipo == null || prioridad == null)
            throw new IllegalArgumentException("Tipo y prioridad son obligatorios");
        String clave = "CR\u00cdTICA".equals(prioridad) ? "CRITICA" : prioridad;
        return new Solicitud(Tipo.valueOf(tipo), equipos, Prioridad.valueOf(clave), corporativo);
    }
}
