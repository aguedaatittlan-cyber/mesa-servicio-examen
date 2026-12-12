package ejercicio3.servicio;

public class FalloNegocio extends RuntimeException {
    public enum Clase { ENTRADA, AUSENTE, CONFLICTO }
    public final Clase clase;
    private FalloNegocio(Clase clase, String mensaje) { super(mensaje); this.clase = clase; }
    public static FalloNegocio entrada(String mensaje) { return new FalloNegocio(Clase.ENTRADA, mensaje); }
    public static FalloNegocio ausente(String mensaje) { return new FalloNegocio(Clase.AUSENTE, mensaje); }
    public static FalloNegocio conflicto(String mensaje) { return new FalloNegocio(Clase.CONFLICTO, mensaje); }
}