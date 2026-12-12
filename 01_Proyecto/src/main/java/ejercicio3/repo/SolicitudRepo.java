package ejercicio3.repo;

import ejercicio3.entidad.SolicitudRegistro;
import ejercicio2.Estado;
import ejercicio1.Solicitud.Prioridad;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.*;

public interface SolicitudRepo extends JpaRepository<SolicitudRegistro, Long>, JpaSpecificationExecutor<SolicitudRegistro> {
    boolean existsByClienteId(Long id);
    boolean existsByTecnicoId(Long id);
    long countByPrioridadInAndEstadoNotIn(Collection<Prioridad> prioridades, Collection<Estado> terminales);

    interface ConteoEstado { Estado getEstado(); long getCantidad(); }
    interface Carga { Long getId(); String getNombre(); long getCantidad(); }

    @Query("select s.estado as estado, count(s) as cantidad from SolicitudRegistro s group by s.estado")
    List<ConteoEstado> distribuir();

    @Query("select sum(s.costoTotal) from SolicitudRegistro s where s.estado = :estado")
    BigDecimal ingresos(Estado estado);

    @Query("""
        select t.id as id, t.nombre as nombre, count(s) as cantidad
        from Tecnico t left join SolicitudRegistro s on s.tecnico = t and s.estado in :estados
        group by t.id, t.nombre order by count(s) desc, t.nombre, t.id
        """)
    List<Carga> carga(Collection<Estado> estados);
}