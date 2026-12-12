package ejercicio3.servicio;

import ejercicio1.Solicitud.Prioridad;
import ejercicio1.Solicitud.Tipo;
import ejercicio3.entidad.Cliente;
import ejercicio3.entidad.Tecnico;
import ejercicio3.repo.ClienteRepo;
import ejercicio3.repo.SolicitudRepo;
import ejercicio3.repo.TecnicoRepo;
import ejercicio3.servicio.Formularios.*;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(name="app.seed", havingValue="true")
public class DatosDemostracion implements ApplicationRunner {
    private final CatalogoService catalogo;
    private final SolicitudService solicitudes;
    private final ClienteRepo clientes;
    private final TecnicoRepo tecnicos;
    private final SolicitudRepo registros;
    private final Clock reloj;

    public DatosDemostracion(CatalogoService catalogo, SolicitudService solicitudes, ClienteRepo clientes,
                             TecnicoRepo tecnicos, SolicitudRepo registros, Clock reloj) {
        this.catalogo = catalogo;
        this.solicitudes = solicitudes;
        this.clientes = clientes;
        this.tecnicos = tecnicos;
        this.registros = registros;
        this.reloj = reloj;
    }

    @Override @Transactional
    public void run(ApplicationArguments args) {
        if (clientes.count() > 0 || tecnicos.count() > 0 || registros.count() > 0) return;
        var cartera = new ArrayList<Cliente>();
        for (int i = 1; i <= 12; i++)
            cartera.add(catalogo.guardarCliente(null, new DatosCliente("Cliente de muestra " + i,
                    "DEMO-" + i, "cliente" + i + "@ejemplo.test",
                    i <= 4 ? Cliente.Tipo.CORPORATIVO : Cliente.Tipo.REGULAR)));
        var equipo = new ArrayList<Tecnico>();
        var especialidades = Tecnico.Especialidad.values();
        for (int i = 0; i < 6; i++)
            equipo.add(catalogo.guardarTecnico(null, new DatosTecnico("Técnico de muestra " + (i + 1),
                    especialidades[i % 3], i < 5)));
        var ahora = reloj.instant();
        for (int i = 0; i < 60; i++) {
            var tipo = i % 2 == 0 ? Tipo.SOFTWARE : Tipo.HARDWARE;
            var fila = solicitudes.registrarConFecha(new Alta(cartera.get(i % 12).id, tipo,
                    1 + i % 10, Prioridad.values()[(i / 2) % 3]), ahora.minus(Duration.ofDays(i % 15 + 1)));
            switch (i % 6) {
                case 0 -> { }
                case 5 -> cambiar(fila, Accion.CANCELAR, null, "Cliente desistió");
                default -> {
                    int candidato = (i / 6) % equipo.size();
                    var tecnico = equipo.stream().skip(candidato)
                            .filter(t -> t.activo && t.especialidad.admite(tipo)).findFirst()
                            .orElseGet(() -> equipo.stream().filter(t -> t.activo && t.especialidad.admite(tipo))
                                    .findFirst().orElseThrow());
                    fila = cambiar(fila, Accion.ASIGNAR, tecnico.id, null);
                    if (i % 6 >= 2) fila = cambiar(fila, Accion.INICIAR, null, null);
                    if (i % 6 == 3) cambiar(fila, Accion.ESPERAR, null, "Pendiente de diagnóstico externo");
                    if (i % 6 == 4) cambiar(fila, Accion.RESOLVER, null, "Intervención validada");
                }
            }
        }
    }

    private SolicitudService.Resumen cambiar(SolicitudService.Resumen fila, Accion accion, Long tecnico, String detalle) {
        return solicitudes.cambiar(fila.id(), new Cambio(fila.version(), accion, tecnico, detalle));
    }
}