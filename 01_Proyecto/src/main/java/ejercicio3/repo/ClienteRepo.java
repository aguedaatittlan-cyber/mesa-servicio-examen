package ejercicio3.repo;

import ejercicio3.entidad.Cliente;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ClienteRepo extends JpaRepository<Cliente, Long> {
    boolean existsByDocumento(String documento);
    boolean existsByDocumentoAndIdNot(String documento, Long id);
    List<Cliente> findAllByOrderByNombreAscIdAsc();
}