package ejercicio4;

import jakarta.persistence.*;

@Entity
@Table(name="api_idempotencia")
public class IdempotenciaRegistro {
    @Id @Column(length=128) String clave;
    @Column(nullable=false, length=64) String huella;
    @Column(name="solicitud_id") Long solicitudId;
    @Column(columnDefinition="text") String respuesta;
}