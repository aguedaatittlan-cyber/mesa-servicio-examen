package ejercicio3.servicio;

import ejercicio1.Calculadora;
import ejercicio1.Solicitud;
import ejercicio1.Solicitud.Prioridad;
import ejercicio1.Solicitud.Tipo;
import ejercicio2.*;
import ejercicio3.entidad.*;
import ejercicio3.repo.*;
import ejercicio3.servicio.Formularios.*;
import jakarta.persistence.criteria.Predicate;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

@Service
@Validated
@Transactional(readOnly=true)
public class SolicitudService {
    public static final ZoneId ZONA = ZoneId.of("America/Lima");
    private static final List<Estado> TERMINALES = List.of(Estado.RESUELTA, Estado.CANCELADA);

    public record Resumen(Long id, String codigo, Long clienteId, String cliente, String tecnico, Tipo tipo,
            int equipos, Prioridad prioridad, BigDecimal total, Estado estado, Instant fecha, Long version) {}
    public record Detalle(Resumen solicitud, List<EventoTransicion> historial) {}
    public record Aviso(String correo, EventoTransicion evento) {}
    public record Indicadores(long total, Map<Estado,Long> estados, long urgentesAbiertas,
                             BigDecimal ingresos, List<SolicitudRepo.Carga> carga) {}

    private final SolicitudRepo solicitudes;
    private final HistorialRepo historial;
    private final CatalogoService catalogo;
    private final Clock reloj;
    private final ApplicationEventPublisher avisos;
    private final Calculadora calculadora = new Calculadora();
    private final ServicioAtencion flujo;

    public SolicitudService(SolicitudRepo solicitudes, HistorialRepo historial, CatalogoService catalogo,
                            Clock reloj, ApplicationEventPublisher avisos) {
        this.solicitudes = solicitudes;
        this.historial = historial;
        this.catalogo = catalogo;
        this.reloj = reloj;
        this.avisos = avisos;
        this.flujo = new ServicioAtencion(calculadora, reloj);
    }

    @Transactional
    public Resumen registrar(@NotNull @Valid Alta alta) {
        return registrar(alta, reloj.instant());
    }

    // El generador de datos usa fechas pasadas sin modificar el contrato de alta web.
    @Transactional
    public Resumen registrarConFecha(@NotNull @Valid Alta alta, @NotNull Instant fecha) {
        if (fecha.isAfter(reloj.instant())) throw FalloNegocio.entrada("Fecha de registro futura");
        return registrar(alta, fecha);
    }

    private Resumen registrar(Alta alta, Instant fecha) {
        var fila = new SolicitudRegistro();
        fila.cliente = catalogo.cliente(alta.clienteId());
        fila.corporativo = fila.cliente.getTipo() == Cliente.Tipo.CORPORATIVO;
        fila.codigo = "SOL-" + UUID.randomUUID();
        fila.fechaRegistro = fecha;
        fila.estado = Estado.REGISTRADA;
        aplicarCalculo(fila, alta.tipo(), alta.equipos(), alta.prioridad());
        return resumen(solicitudes.saveAndFlush(fila));
    }

    @Transactional
    public Resumen editar(long id, @NotNull @Valid Edicion edicion) {
        var fila = fila(id);
        comprobarVersion(fila, edicion.version());
        comprobarEditable(fila);
        if (fila.tecnico != null && !fila.tecnico.getEspecialidad().admite(edicion.tipo()))
            throw FalloNegocio.conflicto("La especialidad del técnico asignado no admite ese servicio");
        aplicarCalculo(fila, edicion.tipo(), edicion.equipos(), edicion.prioridad());
        return resumen(solicitudes.saveAndFlush(fila));
    }

    @Transactional
    public void eliminar(long id, long version) {
        var fila = fila(id);
        comprobarVersion(fila, version);
        comprobarEditable(fila);
        for (var cambio : historial.findBySolicitudIdOrderByFechaCambioAscIdAsc(id)) historial.delete(cambio);
        historial.flush();
        solicitudes.delete(fila);
        solicitudes.flush();
    }

    @Transactional
    public Resumen cambiar(long id, @NotNull @Valid Cambio cambio) {
        var fila = fila(id);
        comprobarVersion(fila, cambio.version());
        var contexto = flujo.restaurar(fila.codigo, datos(fila), fila.estado,
                fila.tecnico == null ? null : fila.tecnico.getId().toString(), List.of());
        Tecnico tecnico = fila.tecnico;
        SolicitudAtencion.Resultado resultado;
        try {
            resultado = switch (cambio.accion()) {
                case ASIGNAR -> {
                    if (cambio.tecnicoId() == null) throw FalloNegocio.entrada("El técnico es obligatorio");
                    tecnico = catalogo.tecnico(cambio.tecnicoId());
                    if (!tecnico.activo || !tecnico.especialidad.admite(fila.tipo))
                        throw FalloNegocio.conflicto("El técnico debe estar activo y ser compatible con el servicio");
                    yield contexto.asignar(tecnico.id.toString());
                }
                case INICIAR -> contexto.iniciar();
                case ESPERAR -> contexto.esperar(cambio.detalle());
                case REANUDAR -> contexto.reanudar(cambio.detalle());
                case RESOLVER -> contexto.resolver(cambio.detalle());
                case CANCELAR -> contexto.cancelar(cambio.detalle());
            };
        } catch (IllegalArgumentException e) {
            throw FalloNegocio.entrada(e.getMessage());
        } catch (IllegalStateException e) {
            throw FalloNegocio.conflicto(e.getMessage());
        }
        var evento = resultado.evento();
        fila.estado = evento.nuevo();
        fila.tecnico = tecnico;
        solicitudes.flush();
        var auditoria = new HistorialEstado();
        auditoria.solicitud = fila;
        auditoria.anterior = evento.anterior();
        auditoria.nuevo = evento.nuevo();
        auditoria.fechaCambio = evento.fecha();
        auditoria.detalle = evento.detalle();
        historial.saveAndFlush(auditoria);
        avisos.publishEvent(new Aviso(fila.cliente.getCorreo(), evento));
        return resumen(fila);
    }

    public Detalle detalle(long id) {
        var fila = fila(id);
        var cambios = historial.findBySolicitudIdOrderByFechaCambioAscIdAsc(id).stream()
                .map(h -> new EventoTransicion(fila.codigo, h.anterior, h.nuevo, h.fechaCambio, h.detalle)).toList();
        return new Detalle(resumen(fila), cambios);
    }

    public Page<Resumen> buscar(@NotNull @Valid Filtro f, int pagina) {
        return buscar(f, pagina, 10);
    }

    public Page<Resumen> buscar(@NotNull @Valid Filtro f, int pagina, int tamano) {
        if (pagina < 0 || tamano < 1 || tamano > 100 || (long) pagina * tamano > Integer.MAX_VALUE)
            throw FalloNegocio.entrada("Paginación inválida. Use page >= 0 y size entre 1 y 100");
        if (f.desde() != null && f.hasta() != null && f.desde().isAfter(f.hasta()))
            throw FalloNegocio.entrada("La fecha inicial debe ser anterior o igual a la final");
        if (LocalDate.MAX.equals(f.hasta())) throw FalloNegocio.entrada("Fecha final fuera de rango");
        var orden = Sort.by(Sort.Direction.DESC, "fechaRegistro", "id");
        return solicitudes.findAll((raiz, consulta, cb) -> {
            var filtros = new ArrayList<Predicate>();
            if (f.estado() != null) filtros.add(cb.equal(raiz.get("estado"), f.estado()));
            if (f.prioridad() != null) filtros.add(cb.equal(raiz.get("prioridad"), f.prioridad()));
            if (f.tecnicoId() != null) filtros.add(cb.equal(raiz.get("tecnico").get("id"), f.tecnicoId()));
            if (f.clienteId() != null) filtros.add(cb.equal(raiz.get("cliente").get("id"), f.clienteId()));
            if (f.desde() != null)
                filtros.add(cb.greaterThanOrEqualTo(raiz.get("fechaRegistro"), f.desde().atStartOfDay(ZONA).toInstant()));
            if (f.hasta() != null)
                filtros.add(cb.lessThan(raiz.get("fechaRegistro"), f.hasta().plusDays(1).atStartOfDay(ZONA).toInstant()));
            return cb.and(filtros.toArray(Predicate[]::new));
        }, PageRequest.of(pagina, tamano, orden)).map(SolicitudService::resumen);
    }

    public Indicadores indicadores() {
        var estados = new EnumMap<Estado,Long>(Estado.class);
        for (var estado : Estado.values()) estados.put(estado, 0L);
        solicitudes.distribuir().forEach(f -> estados.put(f.getEstado(), f.getCantidad()));
        return new Indicadores(solicitudes.count(), Collections.unmodifiableMap(estados),
                solicitudes.countByPrioridadInAndEstadoNotIn(List.of(Prioridad.URGENTE, Prioridad.CRITICA), TERMINALES),
                Objects.requireNonNullElse(solicitudes.ingresos(Estado.RESUELTA), new BigDecimal("0.00")),
                solicitudes.carga(List.of(Estado.ASIGNADA, Estado.EN_ATENCION, Estado.EN_ESPERA)));
    }

    private SolicitudRegistro fila(long id) {
        return solicitudes.findById(id).orElseThrow(() -> FalloNegocio.ausente("Solicitud inexistente"));
    }
    private void comprobarVersion(SolicitudRegistro fila, Long version) {
        if (!Objects.equals(fila.version, version)) throw FalloNegocio.conflicto("Versión obsoleta. Recargue la solicitud");
    }
    private void comprobarEditable(SolicitudRegistro fila) {
        if (TERMINALES.contains(fila.estado)) throw FalloNegocio.conflicto("La solicitud está en estado terminal");
    }
    private void aplicarCalculo(SolicitudRegistro fila, Tipo tipo, int equipos, Prioridad prioridad) {
        fila.tipo = tipo;
        fila.equipos = equipos;
        fila.prioridad = prioridad;
        fila.costoTotal = calculadora.calcular(datos(fila)).total();
    }
    private static Solicitud datos(SolicitudRegistro fila) {
        return new Solicitud(fila.tipo, fila.equipos, fila.prioridad, fila.corporativo);
    }
    private static Resumen resumen(SolicitudRegistro fila) {
        return new Resumen(fila.id, fila.codigo, fila.cliente.getId(), fila.cliente.getNombre(),
                fila.tecnico == null ? null : fila.tecnico.getNombre(), fila.tipo, fila.equipos,
                fila.prioridad, fila.costoTotal, fila.estado, fila.fechaRegistro, fila.version);
    }
}