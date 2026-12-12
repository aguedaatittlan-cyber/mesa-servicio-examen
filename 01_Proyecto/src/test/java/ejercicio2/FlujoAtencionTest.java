package ejercicio2;

import ejercicio1.Calculadora;
import ejercicio1.Solicitud;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

import static ejercicio2.Estado.*;
import static org.junit.Assert.*;

public class FlujoAtencionTest {
    private static final Instant FECHA = Instant.parse("2026-06-10T16:00:00Z");
    private final ServicioAtencion servicio =
            new ServicioAtencion(new Calculadora(), Clock.fixed(FECHA, ZoneOffset.UTC));
    private final Auditoria auditoria = new Auditoria();
    private final List<String> mensajes = new ArrayList<>();
    private final NotificacionCliente avisos =
            new NotificacionCliente("cliente@test", (destino, texto) -> mensajes.add(destino + " " + texto));
    private final Solicitud datos = Solicitud.desde("SOFTWARE", 6, "CRITICA", true);
    private final SolicitudAtencion solicitud = servicio.registrar("SOL-1", datos, List.of(auditoria, avisos));

    @Test public void flujoCompletoIntegraElCalculoYNotifica() {
        assertEquals(REGISTRADA, solicitud.estado());
        conteos(0);
        assertEquals(new BigDecimal("360.70"), solicitud.costo().total());
        var resultado = solicitud.asignar("TEC-1");
        assertEquals(new EventoTransicion("SOL-1", REGISTRADA, ASIGNADA, FECHA, "TEC-1"),
                     resultado.evento());
        assertSame(resultado.evento(), auditoria.eventos().get(0));
        assertTrue(resultado.fallosDeEntrega().isEmpty());
        solicitud.iniciar();
        solicitud.resolver("Diagnóstico confirmado");
        estados(ASIGNADA, EN_ATENCION, RESUELTA);
        assertTrue(mensajes.get(0).contains("cliente@test Solicitud SOL-1"));
    }

    @Test public void esperaYReanudacionConservanTecnicoYObservacion() {
        iniciar();
        solicitud.esperar("Falta pieza");
        solicitud.reanudar("Pieza instalada");
        assertEquals("TEC-1", solicitud.tecnico());
        assertEquals("Pieza instalada", auditoria.eventos().get(3).detalle());
        estados(ASIGNADA, EN_ATENCION, EN_ESPERA, EN_ATENCION);
    }

    @Test public void cancelaDesdeRegistrada() {
        solicitud.cancelar("Duplicada");
        estados(CANCELADA);
        assertEquals(CANCELADA, solicitud.estado());
    }

    @Test public void cancelaDesdeAsignada() {
        solicitud.asignar("TEC-1");
        solicitud.cancelar("Desistimiento");
        estados(ASIGNADA, CANCELADA);
        assertEquals(CANCELADA, solicitud.estado());
    }

    @Test public void rechazaResolucionSinDiagnostico() {
        iniciar();
        assertThrows(IllegalArgumentException.class, () -> solicitud.resolver(" "));
        assertEquals(EN_ATENCION, solicitud.estado());
        conteos(2);
    }

    @Test public void rechazaAsignacionSinTecnico() {
        assertThrows(IllegalArgumentException.class, () -> solicitud.asignar(null));
        assertEquals(REGISTRADA, solicitud.estado());
        assertNull(solicitud.tecnico());
        conteos(0);
    }

    @Test public void rechazaSaltoDeEstado() {
        assertThrows(IllegalStateException.class, solicitud::iniciar);
        assertEquals(REGISTRADA, solicitud.estado());
        conteos(0);
    }

    @Test public void rechazaRepeticionDeEstado() {
        solicitud.asignar("TEC-1");
        assertThrows(IllegalStateException.class, () -> solicitud.asignar("TEC-2"));
        assertEquals(ASIGNADA, solicitud.estado());
        assertEquals("TEC-1", solicitud.tecnico());
        conteos(1);
    }

    @Test public void resueltaEsTerminal() {
        iniciar();
        solicitud.resolver("Resuelto");
        assertThrows(IllegalStateException.class, () -> solicitud.cancelar("Tarde"));
        assertEquals(RESUELTA, solicitud.estado());
        conteos(3);
    }

    @Test public void canceladaEsTerminal() {
        solicitud.cancelar("Desistimiento");
        assertThrows(IllegalStateException.class, () -> solicitud.asignar("TEC-2"));
        assertEquals(CANCELADA, solicitud.estado());
        conteos(1);
    }

    @Test public void rechazaEsperaSinMotivoYReanudacionSinObservacion() {
        iniciar();
        assertThrows(IllegalArgumentException.class, () -> solicitud.esperar(""));
        assertEquals(EN_ATENCION, solicitud.estado());
        conteos(2);
        solicitud.esperar("Falta pieza");
        assertThrows(IllegalArgumentException.class, () -> solicitud.reanudar(null));
        assertEquals(EN_ESPERA, solicitud.estado());
        conteos(3);
    }

    @Test public void rechazaCancelacionSinMotivo() {
        assertThrows(IllegalArgumentException.class, () -> solicitud.cancelar(null));
        assertEquals(REGISTRADA, solicitud.estado());
        conteos(0);
        solicitud.asignar("TEC-1");
        assertThrows(IllegalArgumentException.class, () -> solicitud.cancelar(" "));
        assertEquals(ASIGNADA, solicitud.estado());
        conteos(1);
    }

    @Test public void adaptadorDelegaDestinoYTextoAlLegado() {
        List<String> llamadas = new ArrayList<>();
        var legado = new NotificadorLegacy() {
            @Override public void enviar(String destino, String texto) {
                llamadas.add(destino + " " + texto);
            }
        };
        var adaptador = new AdaptadorNotificador(legado);
        adaptador.notificar("destino@test", "Cambio registrado");
        assertEquals(List.of("destino@test Cambio registrado"), llamadas);
    }

    @Test public void suscriptorDuplicadoRecibeUnaSolaEntrega() {
        var otra = servicio.registrar("SOL-2", datos, List.of(avisos, auditoria, auditoria));
        otra.asignar("TEC-1");
        conteos(1);
    }

    @Test public void falloDeNotificacionNoImpideAuditoriaNiRepiteTransicion() {
        ObservadorTransicion falla = evento -> { throw new IllegalStateException("Sin conexión"); };
        var otra = servicio.registrar("SOL-3", datos, List.of(falla, auditoria));
        var resultado = otra.asignar("TEC-1");
        assertEquals(ASIGNADA, otra.estado());
        assertEquals(1, resultado.fallosDeEntrega().size());
        assertEquals(List.of(resultado.evento()), auditoria.eventos());
        assertThrows(IllegalStateException.class, () -> otra.asignar("TEC-1"));
        assertEquals(1, auditoria.eventos().size());
    }

    private void iniciar() {
        solicitud.asignar("TEC-1");
        solicitud.iniciar();
    }

    private void conteos(int total) {
        assertEquals(total, auditoria.eventos().size());
        assertEquals(total, mensajes.size());
    }

    private void estados(Estado... esperados) {
        assertEquals(List.of(esperados), auditoria.eventos().stream().map(EventoTransicion::nuevo).toList());
        conteos(esperados.length);
    }
}