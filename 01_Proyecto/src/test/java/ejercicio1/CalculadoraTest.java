package ejercicio1;

import org.junit.Test;
import static org.junit.Assert.*;
import java.math.BigDecimal;

public class CalculadoraTest {
    private void comprobar(Solicitud solicitud, String base, String volumen,
                           String corporativo, String recargo, String total) {
        var d = new Calculadora().calcular(solicitud);
        assertEquals(0, new BigDecimal(base).compareTo(d.base()));
        assertEquals(0, new BigDecimal(volumen).compareTo(d.descuentoVolumen()));
        assertEquals(0, new BigDecimal(corporativo).compareTo(d.descuentoCorporativo()));
        assertEquals(0, new BigDecimal(recargo).compareTo(d.recargo()));
        assertEquals(new BigDecimal(total), d.total());
    }

    @Test public void uno() {
        comprobar(Solicitud.desde("SOFTWARE", 1, "NORMAL", false),
                  "60", "0", "0", "0", "60.00");
    }

    @Test public void dos() {
        comprobar(Solicitud.desde("HARDWARE", 2, "URGENTE", true),
                  "200", "0", "10", "30", "220.00");
    }

    @Test public void tres() {
        comprobar(Solicitud.desde("SOFTWARE", 3, "URGENTE", false),
                  "180", "18", "0", "30", "192.00");
    }

    @Test public void cinco() {
        comprobar(Solicitud.desde("HARDWARE", 5, "NORMAL", true),
                  "500", "50", "22.5", "0", "427.50");
    }

    @Test public void seis() {
        comprobar(Solicitud.desde("SOFTWARE", 6, "CRÍTICA", true),
                  "360", "54", "15.3", "70", "360.70");
    }

    @Test public void diez() {
        comprobar(Solicitud.desde("HARDWARE", 10, "NORMAL", false),
                  "1000", "150", "0", "0", "850.00");
    }

    @Test public void criticaSimple() {
        comprobar(Solicitud.desde("HARDWARE", 1, "CRITICA", false),
                  "100", "0", "0", "70", "170.00");
    }

    @Test public void siete() {
        comprobar(Solicitud.desde("SOFTWARE", 7, "NORMAL", true),
                  "420", "63", "17.85", "0", "339.15");
    }

    @Test public void cero() {
        assertThrows(IllegalArgumentException.class, () ->
                Solicitud.desde("SOFTWARE", 0, "NORMAL", false));
    }

    @Test public void once() {
        assertThrows(IllegalArgumentException.class, () ->
                Solicitud.desde("HARDWARE", 11, "NORMAL", false));
    }

    @Test public void tipoInvalido() {
        assertThrows(IllegalArgumentException.class, () ->
                Solicitud.desde("RED", 1, "NORMAL", false));
    }

    @Test public void prioridadNula() {
        assertThrows(IllegalArgumentException.class, () ->
                Solicitud.desde("SOFTWARE", 1, null, false));
    }

    @Test public void tipoNulo() {
        assertThrows(IllegalArgumentException.class, () ->
                Solicitud.desde(null, 1, "NORMAL", false));
    }

    @Test public void prioridadInvalida() {
        assertThrows(IllegalArgumentException.class, () ->
                Solicitud.desde("HARDWARE", 2, "ALTA", false));
    }
}