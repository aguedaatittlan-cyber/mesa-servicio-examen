package ejercicio1;

public class Demo {
    public static void main(String[] args) {
        var solicitud = Solicitud.desde("SOFTWARE", 6, "CRITICA", true);
        mostrar(solicitud);
    }

    static void mostrar(Solicitud solicitud) {
        var d = new Calculadora().calcular(solicitud);
        System.out.printf(java.util.Locale.ROOT,
            "Base S/ %.2f%nVolumen -S/ %.2f%nCorporativo -S/ %.2f%nRecargo +S/ %.2f%nTotal S/ %.2f%n",
            d.base(), d.descuentoVolumen(), d.descuentoCorporativo(), d.recargo(), d.total());
    }
}

