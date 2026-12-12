package ejercicio3.repo;

import ejercicio3.entidad.HistorialEstado;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface HistorialRepo extends JpaRepository<HistorialEstado, Long> {
    List<HistorialEstado> findBySolicitudIdOrderByFechaCambioAscIdAsc(Long solicitudId);
}