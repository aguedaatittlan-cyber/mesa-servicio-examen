package ejercicio3;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import java.nio.file.Path;
import java.util.Map;
import org.springframework.boot.SpringApplication;

public final class Ejercicio3Local {
    public static void main(String[] args) throws Exception {
        var datos = Path.of("datos-postgresql").toAbsolutePath();
        try (var postgres = EmbeddedPostgres.builder().setDataDirectory(datos)
                .setCleanDataDirectory(false).setLocaleConfig("locale", "C").start()) {
            var aplicacion = new SpringApplication(MesaServicio.class);
            aplicacion.setDefaultProperties(Map.of("DB_URL", postgres.getJdbcUrl("postgres", "postgres"),
                    "DB_USER", "postgres", "DB_PASSWORD", "", "APP_SEED", "true"));
            try (var contexto = aplicacion.run(args)) {
                System.out.println("Mesa de servicio local: http://127.0.0.1:"
                        + contexto.getEnvironment().getProperty("server.port", "8080"));
                if (Boolean.parseBoolean(System.getenv("APP_LOCAL_STOP_ON_ENTER"))) {
                    System.in.read();
                } else {
                    new java.util.concurrent.CountDownLatch(1).await();
                }
            }
        }
    }
}