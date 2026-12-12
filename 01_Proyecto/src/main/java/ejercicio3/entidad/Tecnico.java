package ejercicio3.entidad;

import jakarta.persistence.*;
import ejercicio1.Solicitud.Tipo;

@Entity
@Table(name="tecnicos")
public class Tecnico {
    public enum Especialidad {
        SOFTWARE, HARDWARE, AMBAS;
        public boolean admite(Tipo tipo) {
            return this == AMBAS || (this == SOFTWARE && tipo == Tipo.SOFTWARE)
                    || (this == HARDWARE && tipo == Tipo.HARDWARE);
        }
    }
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
    @Column(nullable=false, length=100) public String nombre;
    @Enumerated(EnumType.STRING) @Column(nullable=false, length=12) public Especialidad especialidad;
    @Column(nullable=false) public boolean activo;
    public Long getId() { return id; }
    public String getNombre() { return nombre; }
    public Especialidad getEspecialidad() { return especialidad; }
}