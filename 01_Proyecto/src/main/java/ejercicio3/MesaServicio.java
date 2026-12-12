package ejercicio3;

import java.time.Clock;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@org.springframework.boot.autoconfigure.domain.EntityScan({"ejercicio3.entidad", "ejercicio4"})
@org.springframework.data.jpa.repository.config.EnableJpaRepositories({"ejercicio3.repo", "ejercicio4"})
@SpringBootApplication(scanBasePackages={"ejercicio3", "ejercicio4"})
public class MesaServicio {
    public static void main(String[] args) { SpringApplication.run(MesaServicio.class, args); }
    @Bean Clock reloj() { return Clock.systemUTC(); }
}