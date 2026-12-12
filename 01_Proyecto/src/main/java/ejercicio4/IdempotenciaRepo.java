package ejercicio4;

import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface IdempotenciaRepo extends JpaRepository<IdempotenciaRegistro, String> {
    @Modifying
    @Query(value="""
            insert into api_idempotencia(clave, huella)
            values (:clave, :huella) on conflict (clave) do nothing
            """, nativeQuery=true)
    int reservar(@Param("clave") String clave, @Param("huella") String huella);
}