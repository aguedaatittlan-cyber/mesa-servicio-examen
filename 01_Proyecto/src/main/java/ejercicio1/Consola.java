package ejercicio1;

import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Scanner;

public class Consola {
    public static void main(String[] args) {
        Scanner entrada = new Scanner(System.in);
        try {
            calcularSolicitudes(entrada);
        } catch (NoSuchElementException finDeEntrada) {
            System.out.println();
        }
    }

    private static void calcularSolicitudes(Scanner entrada) {
        do {
            try {
                String tipo = leer(entrada, "Tipo (SOFTWARE/HARDWARE)");
                int equipos = Integer.parseInt(leer(entrada, "Equipos (1-10)"));
                String prioridad = leer(entrada, "Prioridad (NORMAL/URGENTE/CRITICA)");
                String respuesta = leer(entrada, "Cliente corporativo (S/N)");
                if (!respuesta.equals("S") && !respuesta.equals("N"))
                    throw new IllegalArgumentException();
                Demo.mostrar(Solicitud.desde(tipo, equipos, prioridad, respuesta.equals("S")));
            } catch (IllegalArgumentException error) {
                System.out.println("Datos invalidos. Usa las opciones indicadas y de 1 a 10 equipos.");
            }
        } while (leer(entrada, "Otro calculo (S/N)").equals("S"));
    }

    private static String leer(Scanner entrada, String mensaje) {
        System.out.print(mensaje + ": ");
        return entrada.nextLine().trim().toUpperCase(Locale.ROOT);
    }
}

