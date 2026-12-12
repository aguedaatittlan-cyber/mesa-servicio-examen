package ejercicio1;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class Calculadora {
    private static final BigDecimal CORPORATIVO = new BigDecimal("0.05");

    public record Desglose(BigDecimal base, BigDecimal descuentoVolumen,
                           BigDecimal descuentoCorporativo, BigDecimal recargo,
                           BigDecimal total) {}

    private BigDecimal tasaVolumen(int equipos) {
        if (equipos >= 6) return new BigDecimal("0.15");
        if (equipos >= 3) return new BigDecimal("0.10");
        return BigDecimal.ZERO;
    }

    public Desglose calcular(Solicitud solicitud) {
        if (solicitud == null) throw new IllegalArgumentException("Falta la solicitud");
        int equipos = solicitud.equipos();
        BigDecimal base = solicitud.tipo().tarifa.multiply(BigDecimal.valueOf(equipos));
        BigDecimal volumen = base.multiply(tasaVolumen(equipos));
        BigDecimal subtotal = base.subtract(volumen);
        BigDecimal corporativo = solicitud.corporativo()
                ? subtotal.multiply(CORPORATIVO) : BigDecimal.ZERO;
        BigDecimal recargo = solicitud.prioridad().recargo;
        BigDecimal total = subtotal.subtract(corporativo).add(recargo)
                .setScale(2, RoundingMode.HALF_UP);
        return new Desglose(base, volumen, corporativo, recargo, total);
    }
}
