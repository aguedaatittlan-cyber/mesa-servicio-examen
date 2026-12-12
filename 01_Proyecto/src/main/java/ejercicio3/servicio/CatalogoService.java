package ejercicio3.servicio;

import ejercicio3.entidad.*;
import ejercicio3.repo.*;
import ejercicio3.servicio.Formularios.*;
import java.util.List;
import java.util.Locale;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

@Service
@Validated
@Transactional(readOnly=true)
public class CatalogoService {
    private final ClienteRepo clientes;
    private final TecnicoRepo tecnicos;
    private final SolicitudRepo solicitudes;

    public CatalogoService(ClienteRepo clientes, TecnicoRepo tecnicos, SolicitudRepo solicitudes) {
        this.clientes = clientes;
        this.tecnicos = tecnicos;
        this.solicitudes = solicitudes;
    }

    public List<Cliente> clientes() { return clientes.findAllByOrderByNombreAscIdAsc(); }
    public List<Tecnico> tecnicos() { return tecnicos.findAllByOrderByNombreAscIdAsc(); }
    public List<Tecnico> tecnicosActivos() { return tecnicos.findByActivoTrueOrderByNombreAscIdAsc(); }
    public Cliente cliente(long id) {
        return clientes.findById(id).orElseThrow(() -> FalloNegocio.ausente("Cliente inexistente"));
    }
    public Tecnico tecnico(long id) {
        return tecnicos.findById(id).orElseThrow(() -> FalloNegocio.ausente("Técnico inexistente"));
    }

    @Transactional
    public Cliente guardarCliente(Long id, @NotNull @Valid DatosCliente datos) {
        String documento = datos.documento().toUpperCase(Locale.ROOT);
        var fila = id == null ? new Cliente() : cliente(id);
        if (id == null ? clientes.existsByDocumento(documento) : clientes.existsByDocumentoAndIdNot(documento, id)) {
            throw FalloNegocio.conflicto("El documento ya está registrado");
        }
        fila.documento = documento;
        fila.nombre = datos.nombre().trim();
        fila.correo = datos.correo().trim();
        fila.tipo = datos.tipo();
        try {
            return clientes.saveAndFlush(fila);
        } catch (DataIntegrityViolationException e) {
            throw FalloNegocio.conflicto("El documento ya está registrado");
        }
    }

    @Transactional
    public Tecnico guardarTecnico(Long id, @NotNull @Valid DatosTecnico datos) {
        var fila = id == null ? new Tecnico() : tecnico(id);
        fila.nombre = datos.nombre().trim();
        fila.especialidad = datos.especialidad();
        fila.activo = datos.activo();
        return tecnicos.saveAndFlush(fila);
    }

    @Transactional
    public void eliminarCliente(long id) {
        var fila = cliente(id);
        if (solicitudes.existsByClienteId(id)) throw FalloNegocio.conflicto("Cliente con solicitudes vinculadas");
        clientes.delete(fila);
        clientes.flush();
    }

    @Transactional
    public void eliminarTecnico(long id) {
        var fila = tecnico(id);
        if (solicitudes.existsByTecnicoId(id)) throw FalloNegocio.conflicto("Técnico con solicitudes vinculadas");
        tecnicos.delete(fila);
        tecnicos.flush();
    }
}