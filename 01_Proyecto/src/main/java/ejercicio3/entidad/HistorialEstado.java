package ejercicio3.entidad;

import jakarta.persistence.*;
import java.time.Instant;
import ejercicio2.Estado;

@Entity
@Table(name="historial_estado", indexes=@Index(name="ix_historial_solicitud_fecha", columnList="solicitud_id,fecha_cambio,id"))
public class HistorialEstado {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="solicitud_id", nullable=false) public SolicitudRegistro solicitud;
    @Enumerated(EnumType.STRING) @Column(nullable=false, length=15) public Estado anterior;
    @Enumerated(EnumType.STRING) @Column(nullable=false, length=15) public Estado nuevo;
    @Column(nullable=false, length=300) public String detalle;
    @Column(name="fecha_cambio", nullable=false) public Instant fechaCambio;
}