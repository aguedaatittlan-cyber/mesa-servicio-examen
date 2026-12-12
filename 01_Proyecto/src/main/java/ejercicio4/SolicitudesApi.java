package ejercicio4;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import ejercicio2.Estado;
import ejercicio3.servicio.FalloNegocio;
import ejercicio3.servicio.Formularios.*;
import ejercicio3.servicio.SolicitudService;
import ejercicio4.ApiDtos.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

@Service
@Validated
public class SolicitudesApi {
    public record Creacion(SolicitudDto solicitud, boolean primera) {}
    private final SolicitudService solicitudes;
    private final IdempotenciaRepo claves;
    private final ObjectMapper json;

    public SolicitudesApi(SolicitudService solicitudes, IdempotenciaRepo claves, ObjectMapper json) {
        this.solicitudes = solicitudes;
        this.claves = claves;
        this.json = json;
    }

    @Transactional(isolation=Isolation.READ_COMMITTED)
    public Creacion crear(String clave, @NotNull @Valid Alta alta) {
        if (clave == null || !clave.matches("[!-~]{1,128}")) {
            throw FalloNegocio.entrada("Idempotency-Key debe contener de 1 a 128 caracteres ASCII visibles");
        }
        var huella = huella(alta);
        boolean primera = claves.reservar(clave, huella) == 1;
        var registro = claves.findById(clave).orElseThrow();
        if (!registro.huella.equals(huella)) {
            throw FalloNegocio.conflicto("La clave de idempotencia ya se usó con otro contenido");
        }
        try {
            if (primera) {
                var dto = SolicitudDto.desde(solicitudes.registrar(alta));
                registro.solicitudId = dto.id();
                registro.respuesta = json.writeValueAsString(dto);
                return new Creacion(dto, true);
            }
            return new Creacion(json.readValue(registro.respuesta, SolicitudDto.class), false);
        } catch (JsonProcessingException fallo) {
            throw new IllegalStateException("No se pudo procesar la respuesta de idempotencia", fallo);
        }
    }

    @Transactional
    public SolicitudDto cambiar(long id, @NotNull @Valid CambioEstado cambio) {
        var actual = solicitudes.detalle(id).solicitud();
        if (!actual.version().equals(cambio.version())) {
            throw FalloNegocio.conflicto("Versión obsoleta. Recargue la solicitud");
        }
        Accion accion = switch (cambio.estadoDestino()) {
            case ASIGNADA -> Accion.ASIGNAR;
            case EN_ATENCION -> actual.estado() == Estado.EN_ESPERA ? Accion.REANUDAR : Accion.INICIAR;
            case EN_ESPERA -> Accion.ESPERAR;
            case RESUELTA -> Accion.RESOLVER;
            case CANCELADA -> Accion.CANCELAR;
            case REGISTRADA -> throw FalloNegocio.conflicto("No se puede regresar a REGISTRADA");
        };
        return SolicitudDto.desde(solicitudes.cambiar(id,
                new Cambio(cambio.version(), accion, cambio.tecnicoId(), cambio.detalle())));
    }

    private static String huella(Alta alta) {
        String contenido = alta.clienteId() + "|" + alta.tipo().name() + "|"
                + alta.equipos() + "|" + alta.prioridad().name();
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(contenido.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException fallo) {
            throw new IllegalStateException("SHA-256 no está disponible", fallo);
        }
    }
}