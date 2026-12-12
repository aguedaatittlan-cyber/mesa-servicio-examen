package ejercicio3;

import ejercicio1.Solicitud.Prioridad;
import ejercicio1.Solicitud.Tipo;
import ejercicio2.Estado;
import ejercicio3.entidad.*;
import ejercicio3.repo.SolicitudRepo;
import ejercicio3.servicio.*;
import ejercicio3.servicio.Formularios.*;
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties={"spring.jpa.hibernate.ddl-auto=create-drop", "app.seed=true",
        "spring.jpa.properties.hibernate.session.events.log.LOG_QUERIES_SLOWER_THAN_MS=0"})
@AutoConfigureMockMvc
class MesaServicioTest {
    static EmbeddedPostgres postgres;
    @DynamicPropertySource
    static void configurar(DynamicPropertyRegistry registro) throws IOException {
        String url = System.getenv("TEST_DB_URL");
        if (url == null || url.isBlank()) {
            postgres = EmbeddedPostgres.builder().setLocaleConfig("locale", "C").start();
            url = postgres.getJdbcUrl("postgres", "postgres");
        }
        String jdbc = url;
        registro.add("spring.datasource.url", () -> jdbc);
        registro.add("spring.datasource.username", () -> System.getenv().getOrDefault("TEST_DB_USER", "postgres"));
        registro.add("spring.datasource.password", () -> System.getenv().getOrDefault("TEST_DB_PASSWORD", ""));
    }

    @Autowired CatalogoService catalogo;
    @Autowired SolicitudService solicitudes;
    @Autowired SolicitudRepo repo;
    @Autowired JdbcTemplate jdbc;
    @Autowired MockMvc mvc;
    @Autowired PlatformTransactionManager transacciones;

    @Test void semillaTieneDoceClientesSeisTecnicosSesentaSolicitudesYEstadosCoherentes() {
        var sembrados = jdbc.queryForList("""
                select distinct s.estado, count(*) as cantidad
                from solicitudes s join clientes c on s.cliente_id = c.id
                where c.documento like 'DEMO-%' group by s.estado
                """);
        assertThat(sembrados).hasSize(6).allSatisfy(f -> assertThat(f.get("cantidad")).isEqualTo(10L));
        assertThat(jdbc.queryForObject("select count(*) from clientes where documento like 'DEMO-%'", Long.class))
                .isEqualTo(12L);
        assertThat(jdbc.queryForObject("select count(*) from clientes where documento like 'DEMO-%' and tipo='CORPORATIVO'", Long.class))
                .isEqualTo(4L);
        assertThat(jdbc.queryForObject("select count(*) from tecnicos where nombre like 'Técnico de muestra %'", Long.class))
                .isEqualTo(6L);
        assertThat(jdbc.queryForObject("select count(*) from tecnicos where nombre like 'Técnico de muestra %' and not activo", Long.class))
                .isEqualTo(1L);
        var ids = jdbc.queryForList("select s.id from solicitudes s join clientes c on c.id=s.cliente_id where c.documento like 'DEMO-%'", Long.class);
        for (long id : ids) {
            var detalle = solicitudes.detalle(id);
            Estado ultimo = Estado.REGISTRADA;
            for (var cambio : detalle.historial()) {
                assertThat(cambio.anterior()).isEqualTo(ultimo);
                assertThat(cambio.fecha()).isAfterOrEqualTo(detalle.solicitud().fecha());
                ultimo = cambio.nuevo();
            }
            assertThat(ultimo).isEqualTo(detalle.solicitud().estado());
        }
    }

    @Test void filtrosCombinanCamposYFechasInclusivasYPaginanPorFecha() {
        var cliente = cliente();
        var tecnico = tecnico(Tecnico.Especialidad.SOFTWARE, true);
        LocalDate dia = LocalDate.now(SolicitudService.ZONA).minusDays(4);
        var alta = new Alta(cliente.id, Tipo.SOFTWARE, 3, Prioridad.URGENTE);
        for (int i = 0; i < 12; i++) {
            var fila = solicitudes.registrarConFecha(alta, dia.atStartOfDay(SolicitudService.ZONA).toInstant().plusSeconds(i));
            cambiar(fila, Accion.ASIGNAR, tecnico.id, null);
        }
        var otroDia = solicitudes.registrarConFecha(alta, dia.plusDays(1).atStartOfDay(SolicitudService.ZONA).toInstant());
        cambiar(otroDia, Accion.ASIGNAR, tecnico.id, null);
        solicitudes.registrarConFecha(alta, dia.atStartOfDay(SolicitudService.ZONA).toInstant());
        var filtro = new Filtro(Estado.ASIGNADA, Prioridad.URGENTE, tecnico.id, cliente.id, dia, dia);
        var primera = solicitudes.buscar(filtro, 0);
        var segunda = solicitudes.buscar(filtro, 1);
        assertThat(primera.getTotalElements()).isEqualTo(12);
        assertThat(primera.getContent()).hasSize(10).isSortedAccordingTo(
                Comparator.comparing(SolicitudService.Resumen::fecha).reversed());
        assertThat(segunda.getContent()).hasSize(2);
        assertThat(primera.getContent().get(9).fecha()).isAfter(segunda.getContent().get(0).fecha());
    }

    @Test void rechazaTecnicoIncompatibleEInactivoSinHistorial() {
        var fila = alta();
        var incompatible = tecnico(Tecnico.Especialidad.HARDWARE, true);
        var inactivo = tecnico(Tecnico.Especialidad.SOFTWARE, false);
        for (var tecnico : List.of(incompatible, inactivo)) {
            assertThatThrownBy(() -> cambiar(fila, Accion.ASIGNAR, tecnico.id, null))
                    .isInstanceOf(FalloNegocio.class).hasMessageContaining("compatible");
        }
        assertThat(solicitudes.detalle(fila.id()).historial()).isEmpty();
        assertThat(solicitudes.detalle(fila.id()).solicitud().estado()).isEqualTo(Estado.REGISTRADA);
    }

    @Test void rechazaDocumentoDuplicadoYEliminacionVinculada() {
        var cliente = cliente();
        var tecnico = tecnico(Tecnico.Especialidad.AMBAS, true);
        assertThatThrownBy(() -> catalogo.guardarCliente(null,
                new DatosCliente("Otro nombre", cliente.documento.toLowerCase(Locale.ROOT), "otro@ejemplo.test", Cliente.Tipo.REGULAR)))
                .isInstanceOf(FalloNegocio.class).hasMessageContaining("documento");
        var fila = solicitudes.registrar(new Alta(cliente.id, Tipo.SOFTWARE, 6, Prioridad.CRITICA));
        cambiar(fila, Accion.ASIGNAR, tecnico.id, null);
        assertThatThrownBy(() -> catalogo.eliminarCliente(cliente.id)).isInstanceOf(FalloNegocio.class);
        assertThatThrownBy(() -> catalogo.eliminarTecnico(tecnico.id)).isInstanceOf(FalloNegocio.class);
    }

    @Test void errorRealDePostgresRevierteEstadoVersionYHistorial() {
        var fila = alta();
        var compatible = tecnico(Tecnico.Especialidad.AMBAS, true);
        jdbc.execute("alter table historial_estado add constraint ck_prueba_rollback check (detalle <> '" + compatible.id + "') not valid");
        try {
            assertThatThrownBy(() -> cambiar(fila, Accion.ASIGNAR, compatible.id, null))
                    .isInstanceOf(DataIntegrityViolationException.class);
        } finally {
            jdbc.execute("alter table historial_estado drop constraint ck_prueba_rollback");
        }
        var detalle = solicitudes.detalle(fila.id());
        assertThat(detalle.solicitud().estado()).isEqualTo(Estado.REGISTRADA);
        assertThat(detalle.solicitud().version()).isEqualTo(fila.version());
        assertThat(detalle.solicitud().tecnico()).isNull();
        assertThat(detalle.historial()).isEmpty();
    }

    @Test void versionObsoletaDa409EnMvc() throws Exception {
        var fila = alta();
        var tecnico = tecnico(Tecnico.Especialidad.AMBAS, true);
        cambiar(fila, Accion.ASIGNAR, tecnico.id, null);
        mvc.perform(post("/solicitudes/{id}/estado", fila.id())
                .param("version", fila.version().toString()).param("accion", "CANCELAR").param("detalle", "Prueba"))
                .andExpect(status().isConflict());
        assertThat(solicitudes.detalle(fila.id()).historial()).hasSize(1);
    }

    @Test void dosTransaccionesConLaMismaVersionSoloConfirmanUnCambio() throws Exception {
        var fila = alta();
        var tecnico = tecnico(Tecnico.Especialidad.AMBAS, true);
        var barrera = new CyclicBarrier(2);
        var ejecutor = Executors.newFixedThreadPool(2);
        try {
            Callable<Boolean> intento = () -> {
                try {
                    return new TransactionTemplate(transacciones).execute(tx -> {
                        assertThat(repo.findById(fila.id()).orElseThrow().version).isEqualTo(fila.version());
                        try { barrera.await(10, TimeUnit.SECONDS); }
                        catch (Exception e) { throw new AssertionError(e); }
                        cambiar(fila, Accion.ASIGNAR, tecnico.id, null);
                        return true;
                    });
                } catch (OptimisticLockingFailureException e) {
                    return false;
                }
            };
            var primero = ejecutor.submit(intento);
            var segundo = ejecutor.submit(intento);
            assertThat(List.of(primero.get(20, TimeUnit.SECONDS), segundo.get(20, TimeUnit.SECONDS)))
                    .containsExactlyInAnyOrder(true, false);
        } finally {
            ejecutor.shutdownNow();
        }
        assertThat(solicitudes.detalle(fila.id()).historial()).hasSize(1);
    }

    @Test void esperaConservaTecnicoYTerminalNoSeEditaNiElimina() {
        var tecnico = tecnico(Tecnico.Especialidad.AMBAS, true);
        var fila = cambiar(alta(), Accion.ASIGNAR, tecnico.id, null);
        fila = cambiar(fila, Accion.INICIAR, null, null);
        fila = cambiar(fila, Accion.ESPERAR, null, "Falta repuesto");
        assertThat(fila.tecnico()).isEqualTo(tecnico.nombre);
        fila = cambiar(fila, Accion.REANUDAR, null, "Repuesto recibido");
        var resuelta = cambiar(fila, Accion.RESOLVER, null, "Equipo reparado");
        assertThatThrownBy(() -> solicitudes.editar(resuelta.id(),
                new Edicion(resuelta.version(), Tipo.SOFTWARE, 4, Prioridad.NORMAL))).isInstanceOf(FalloNegocio.class);
        assertThatThrownBy(() -> solicitudes.eliminar(resuelta.id(), resuelta.version())).isInstanceOf(FalloNegocio.class);
    }

    @Test void mvcRenderizaVistasYRechazaManipulacionDeCampos() throws Exception {
        for (String ruta : List.of("/", "/dashboard", "/clientes", "/tecnicos", "/solicitudes", "/solicitudes/nueva"))
            mvc.perform(get(ruta)).andExpect(status().isOk());
        var cliente = cliente();
        var creado = mvc.perform(post("/solicitudes")
                .param("clienteId", cliente.id.toString()).param("tipo", "SOFTWARE")
                .param("equipos", "6").param("prioridad", "CRITICA")
                .param("estado", "RESUELTA").param("version", "900").param("costoTotal", "1.00"))
                .andExpect(status().is3xxRedirection()).andReturn().getResponse().getRedirectedUrl();
        var fila = solicitudes.detalle(Long.parseLong(creado.substring(creado.lastIndexOf('/') + 1))).solicitud();
        assertThat(fila.estado()).isEqualTo(Estado.REGISTRADA);
        assertThat(fila.version()).isZero();
        assertThat(fila.total()).isEqualByComparingTo("360.70");
        mvc.perform(get(creado)).andExpect(status().isOk());
        mvc.perform(post("/solicitudes").param("clienteId", cliente.id.toString())
                .param("tipo", "SOFTWARE").param("equipos", "11").param("prioridad", "NORMAL"))
                .andExpect(status().isBadRequest());
    }

    @Test void dashboardConsultaLosCambiosEnVivo() {
        var antes = solicitudes.indicadores();
        var fila = alta();
        var tecnico = tecnico(Tecnico.Especialidad.AMBAS, true);
        fila = cambiar(fila, Accion.ASIGNAR, tecnico.id, null);
        var enCurso = solicitudes.indicadores();
        assertThat(enCurso.total()).isEqualTo(antes.total() + 1);
        assertThat(enCurso.urgentesAbiertas()).isEqualTo(antes.urgentesAbiertas() + 1);
        assertThat(enCurso.carga()).anySatisfy(c -> {
            assertThat(c.getId()).isEqualTo(tecnico.id);
            assertThat(c.getCantidad()).isEqualTo(1);
        });
        fila = cambiar(fila, Accion.INICIAR, null, null);
        cambiar(fila, Accion.RESOLVER, null, "Prueba completada");
        assertThat(solicitudes.indicadores().ingresos()).isEqualByComparingTo(antes.ingresos().add(new BigDecimal("360.70")));
        assertThat(solicitudes.indicadores().urgentesAbiertas()).isEqualTo(antes.urgentesAbiertas());
    }

    private Cliente cliente() {
        return catalogo.guardarCliente(null, new DatosCliente("Cliente de prueba", UUID.randomUUID().toString().substring(0, 18),
                "prueba@ejemplo.test", Cliente.Tipo.CORPORATIVO));
    }

    private Tecnico tecnico(Tecnico.Especialidad especialidad, boolean activo) {
        return catalogo.guardarTecnico(null, new DatosTecnico("Especialista de prueba", especialidad, activo));
    }

    private SolicitudService.Resumen alta() {
        return solicitudes.registrar(new Alta(cliente().id, Tipo.SOFTWARE, 6, Prioridad.CRITICA));
    }

    private SolicitudService.Resumen cambiar(SolicitudService.Resumen fila, Accion accion, Long tecnico, String detalle) {
        return solicitudes.cambiar(fila.id(), new Cambio(fila.version(), accion, tecnico, detalle));
    }

    @Test void apiClientesYErroresEnJson() throws Exception {
        String documento = UUID.randomUUID().toString().substring(0, 18);
        String alta = """
                {"nombre":"Cliente API","documento":"%s","correo":"cliente@ejemplo.test","tipo":"REGULAR"}
                """.formatted(documento);
        mvc.perform(post("/api/clientes").contentType("application/json").content(alta))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.documento").value(documento.toUpperCase(Locale.ROOT)));
        mvc.perform(post("/api/clientes").contentType("application/json").content(alta))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.codigo").value("CONFLICTO"))
                .andExpect(jsonPath("$.mensaje").isString()).andExpect(jsonPath("$.fecha").isString());
        mvc.perform(get("/api/clientes")).andExpect(status().isOk()).andExpect(jsonPath("$").isArray());
    }

    @Test void apiIdempotenciaRepiteMismoIdYRechazaContenidoDistinto() throws Exception {
        long cliente = cliente().id;
        String clave = UUID.randomUUID().toString();
        var creada = crearApi(clave, altaJson(cliente, 6));
        assertThat(creada.getStatus()).isEqualTo(201);
        var fila = json.readTree(creada.getContentAsString());
        long id = fila.get("id").asLong();
        assertThat(fila.get("total").decimalValue()).isEqualByComparingTo("360.70");
        assertThat(creada.getHeader("Location")).isEqualTo("/api/solicitudes/" + id);
        String reordenado = "{ \"prioridad\":\"CRITICA\",\"equipos\":6,\"tipo\":\"SOFTWARE\",\"clienteId\":" + cliente + "}";
        var repetida = crearApi(clave, reordenado);
        assertThat(repetida.getStatus()).isEqualTo(200);
        assertThat(json.readTree(repetida.getContentAsString()).get("id").asLong()).isEqualTo(id);
        assertThat(crearApi(clave, altaJson(cliente, 5)).getStatus()).isEqualTo(409);
        mvc.perform(get("/solicitudes/{id}", id)).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString(fila.get("codigo").asText())));
        assertThat(jdbc.queryForObject("select count(*) from solicitudes where cliente_id=?", Long.class, cliente))
                .isEqualTo(1L);
    }

    @Test void apiValidaClaveDatosYReutilizaClaveTrasAltaFallida() throws Exception {
        long cliente = cliente().id;
        String clave = UUID.randomUUID().toString();
        mvc.perform(post("/api/solicitudes").contentType("application/json").content(altaJson(cliente, 6)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.codigo").value("ENTRADA_INVALIDA"));
        assertThat(crearApi(clave, altaJson(cliente, 11)).getStatus()).isEqualTo(400);
        assertThat(crearApi(clave, altaJson(Long.MAX_VALUE, 6)).getStatus()).isEqualTo(404);
        assertThat(crearApi(clave, altaJson(cliente, 6)).getStatus()).isEqualTo(201);
        mvc.perform(get("/api/solicitudes/{id}", Long.MAX_VALUE)).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("RECURSO_INEXISTENTE"));
    }

    @Test void apiIdempotenciaConcurrenteCreaUnaSolaSolicitud() throws Exception {
        long cliente = cliente().id;
        String clave = UUID.randomUUID().toString();
        var sincronizar = new CyclicBarrier(2);
        Callable<org.springframework.mock.web.MockHttpServletResponse> crear = () -> {
            sincronizar.await(5, TimeUnit.SECONDS);
            return crearApi(clave, altaJson(cliente, 6));
        };
        var pool = Executors.newFixedThreadPool(2);
        try {
            var a = pool.submit(crear);
            var b = pool.submit(crear);
            var primero = a.get(15, TimeUnit.SECONDS);
            var segundo = b.get(15, TimeUnit.SECONDS);
            assertThat(List.of(primero.getStatus(), segundo.getStatus())).containsExactlyInAnyOrder(200, 201);
            assertThat(json.readTree(primero.getContentAsString()).get("id"))
                    .isEqualTo(json.readTree(segundo.getContentAsString()).get("id"));
            assertThat(jdbc.queryForObject("select count(*) from solicitudes where cliente_id=?", Long.class, cliente))
                    .isEqualTo(1L);
        } finally {
            pool.shutdownNow();
        }
    }

    @Test void apiTransicionesVersionEHistorialCompartenMvc() throws Exception {
        var fila = alta();
        var tecnico = tecnico(Tecnico.Especialidad.AMBAS, true);
        long id = fila.id();
        String asignar = """
                {"version":%d,"estadoDestino":"ASIGNADA","tecnicoId":%d}
                """.formatted(fila.version(), tecnico.id);
        mvc.perform(patch("/api/solicitudes/{id}/estado", id).contentType("application/json").content(asignar))
                .andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("ASIGNADA"))
                .andExpect(jsonPath("$.version").value(fila.version() + 1));
        String obsoleta = "{\"version\":" + fila.version() + ",\"estadoDestino\":\"EN_ATENCION\"}";
        mvc.perform(patch("/api/solicitudes/{id}/estado", id).contentType("application/json").content(obsoleta))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.mensaje").exists());
        String salto = "{\"version\":" + (fila.version() + 1) + ",\"estadoDestino\":\"RESUELTA\",\"detalle\":\"Prueba\"}";
        mvc.perform(patch("/api/solicitudes/{id}/estado", id).contentType("application/json").content(salto))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.fecha").exists());
        cambiar(solicitudes.detalle(id).solicitud(), Accion.INICIAR, null, null);
        mvc.perform(get("/api/solicitudes/{id}", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("EN_ATENCION")).andExpect(jsonPath("$.version").value(2));
        mvc.perform(get("/api/solicitudes/{id}/historial", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2)).andExpect(jsonPath("$[0].anterior").value("REGISTRADA"))
                .andExpect(jsonPath("$[0].nuevo").value("ASIGNADA")).andExpect(jsonPath("$[1].nuevo").value("EN_ATENCION"));
    }

    @Test void apiFiltrosPaginaYDashboardReutilizanConsultas() throws Exception {
        var fila = alta();
        mvc.perform(get("/api/solicitudes").param("clienteId", fila.clienteId().toString())
                .param("prioridad","CRITICA").param("estado","REGISTRADA").param("page","0").param("size","1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.total").value(1)).andExpect(jsonPath("$.registros[0].id").value(fila.id()));
        mvc.perform(get("/api/solicitudes").param("page","-1")).andExpect(status().isBadRequest());
        var indicadores = solicitudes.indicadores();
        mvc.perform(get("/api/dashboard")).andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(indicadores.total()))
                .andExpect(jsonPath("$.estados.REGISTRADA").value(indicadores.estados().get(Estado.REGISTRADA)))
                .andExpect(jsonPath("$.carga").isArray());
    }

    @Autowired com.fasterxml.jackson.databind.ObjectMapper json;

    private org.springframework.mock.web.MockHttpServletResponse crearApi(String clave, String alta) throws Exception {
        return mvc.perform(post("/api/solicitudes").header("Idempotency-Key", clave)
                .contentType("application/json").content(alta)).andReturn().getResponse();
    }

    private String altaJson(long cliente, int equipos) {
        return """
                {"clienteId":%d,"tipo":"SOFTWARE","equipos":%d,"prioridad":"CRITICA"}
                """.formatted(cliente, equipos);
    }

}
