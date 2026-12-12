package ejercicio3.entidad;

import jakarta.persistence.*;
import java.time.Instant;
import java.math.BigDecimal;
import ejercicio1.Solicitud.Tipo;
import ejercicio1.Solicitud.Prioridad;
import ejercicio2.Estado;
import org.hibernate.annotations.Check;

@Entity
@Table(name="solicitudes", uniqueConstraints=@UniqueConstraint(name="uq_solicitud_codigo", columnNames="codigo"),
        indexes=@Index(name="ix_solicitud_fecha", columnList="fecha_registro,id"))
@Check(constraints="equipos between 1 and 10")
public class SolicitudRegistro {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
    @Column(nullable=false, length=40, updatable=false) public String codigo;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="cliente_id", nullable=false) public Cliente cliente;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="tecnico_id") public Tecnico tecnico;
    @Enumerated(EnumType.STRING) @Column(nullable=false, length=10) public Tipo tipo;
    @Column(nullable=false) public int equipos;
    @Enumerated(EnumType.STRING) @Column(nullable=false, length=10) public Prioridad prioridad;
    @Column(nullable=false) public boolean corporativo;
    @Column(nullable=false, precision=12, scale=2) public BigDecimal costoTotal;
    @Enumerated(EnumType.STRING) @Column(nullable=false, length=15) public Estado estado;
    @Column(name="fecha_registro", nullable=false, updatable=false) public Instant fechaRegistro;
    @Version @Column(nullable=false) public Long version;
}