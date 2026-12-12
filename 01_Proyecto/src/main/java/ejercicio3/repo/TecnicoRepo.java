package ejercicio3.repo;

import ejercicio3.entidad.Tecnico;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TecnicoRepo extends JpaRepository<Tecnico, Long> {
    List<Tecnico> findAllByOrderByNombreAscIdAsc();
    List<Tecnico> findByActivoTrueOrderByNombreAscIdAsc();
}