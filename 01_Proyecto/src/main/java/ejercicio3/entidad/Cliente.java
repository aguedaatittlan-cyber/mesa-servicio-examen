package ejercicio3.entidad;

import jakarta.persistence.*;
@Entity
@Table(name="clientes", uniqueConstraints=@UniqueConstraint(name="uq_cliente_documento", columnNames="documento"))
public class Cliente {
    public enum Tipo { REGULAR, CORPORATIVO }
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
    @Column(nullable=false, length=100) public String nombre;
    @Column(nullable=false, length=20) public String documento;
    @Column(nullable=false, length=150) public String correo;
    public Long getId() { return id; }
    public String getNombre() { return nombre; }
    public String getCorreo() { return correo; }
    public Tipo getTipo() { return tipo; }
    @Enumerated(EnumType.STRING) @Column(nullable=false, length=16) public Tipo tipo;
}