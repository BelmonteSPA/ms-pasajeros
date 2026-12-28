package com.belmonte.ms_pasajeros;

import com.belmonte.ms_pasajeros.model.Pasajero;
import com.belmonte.ms_pasajeros.repository.PasajeroRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.Optional;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

//Prueba la API completa (controlador, servicio y base de datos) con las cabeceras que pone el gateway
@SpringBootTest
@AutoConfigureMockMvc
class PasajeroApiTest {
    private static final String URL = "/api/v1/pasajeros";

    @Autowired
    private MockMvc mockMvc;

    //la base de datos es real; se espia para simular que otra persona actua en el mismo momento
    @MockitoSpyBean
    private PasajeroRepository repository;

    @Autowired
    private JdbcTemplate jdbc;

    private Long ana;
    private Long luis;

    @BeforeEach
    void cargarDatos() {
        repository.deleteAll();
        ana = guardar("Ana", "ana@ejemplo.test", "Viña Los Aromos");
        luis = guardar("Luis", "luis@ejemplo.test", "Hotel Mirador");
    }

    private Long guardar(String nombre, String email, String empresa) {
        return repository.save(new Pasajero(null, nombre, email, "+56 9 5555 1002", empresa, true, null))
                .getIdPasajero();
    }

    private String columna(String nombre, Long id) {
        return jdbc.queryForObject("SELECT " + nombre + " FROM pasajeros WHERE id_pasajero = ?", String.class, id);
    }

    private boolean estaActivo(Long id) {
        return Boolean.parseBoolean(columna("activo", id));
    }

    private MockHttpServletRequestBuilder como(String rol, Long idReferencia, MockHttpServletRequestBuilder peticion) {
        peticion.header("X-User-Rol", rol);
        if (idReferencia != null) {
            peticion.header("X-User-Ref", idReferencia);
        }
        return peticion;
    }

    private MockHttpServletRequestBuilder admin(MockHttpServletRequestBuilder peticion) {
        return como("ADMIN", null, peticion);
    }

    private MockHttpServletRequestBuilder admin(MockHttpServletRequestBuilder peticion, String json) {
        return admin(peticion.contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private String ficha(String nombre, String email, String telefono) {
        return """
                {"nombre": "%s", "email": "%s", "telefono": "%s", "empresa": "Hotel Mirador"}
                """.formatted(nombre, email, telefono);
    }

    //---------- Quien puede hacer que ----------

    @ParameterizedTest(name = "{0} {1} es solo del administrador")
    @CsvSource({
            "GET, ''", "GET, /activos", "GET, /empresa/hotel", "POST, ''",
            "PUT, /1", "DELETE, /1", "PATCH, /1/estado"
    })
    void soloAdministrador(String metodo, String ruta) throws Exception {
        //el cuerpo sirve para todos los metodos: cada uno lee solo sus campos
        String json = """
                {"nombre": "X", "email": "x@ejemplo.test", "activo": false}
                """;
        for (String rol : new String[]{"PASAJERO", "CONDUCTOR"}) {
            mockMvc.perform(como(rol, 1L, request(HttpMethod.valueOf(metodo), URL + ruta)
                            .contentType(MediaType.APPLICATION_JSON).content(json)))
                    .andExpect(status().isForbidden());
        }
        //sin sesion tampoco, salvo el registro que hace ms-auth
        mockMvc.perform(request(HttpMethod.valueOf(metodo), URL + ruta)
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(metodo.equals("POST") ? status().isCreated() : status().isUnauthorized());
    }

    @Test
    @DisplayName("El pasajero ve su ficha completa, pero no la de otro")
    void fichaPropia() throws Exception {
        String ruta = URL + "/" + ana;
        mockMvc.perform(como("PASAJERO", ana, get(ruta)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("ana@ejemplo.test"));
        mockMvc.perform(admin(get(ruta))).andExpect(status().isOk());
        mockMvc.perform(como("PASAJERO", luis, get(ruta))).andExpect(status().isForbidden());
        //mismo id, distinto rol
        mockMvc.perform(como("CONDUCTOR", ana, get(ruta))).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Los otros microservicios reciben solo el contacto, sin email ni empresa")
    void contactoParaOtrosServicios() throws Exception {
        mockMvc.perform(get(URL + "/" + ana))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(ana))
                .andExpect(jsonPath("$.nombre").value("Ana"))
                .andExpect(jsonPath("$.telefono").value("+56 9 5555 1002"))
                .andExpect(jsonPath("$.length()").value(3));
        mockMvc.perform(get(URL + "/999999")).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Un pasajero suspendido no puede pedir viajes: ms-viajes recibe false")
    void validar() throws Exception {
        mockMvc.perform(get(URL + "/" + ana + "/validar")).andExpect(content().string("true"));
        mockMvc.perform(admin(patch(URL + "/" + ana + "/estado"), "{\"activo\": false}"));
        mockMvc.perform(get(URL + "/" + ana + "/validar")).andExpect(content().string("false"));
        mockMvc.perform(get(URL + "/999999/validar")).andExpect(status().isNotFound());
    }

    //---------- Registrar y editar ----------

    @Test
    @DisplayName("Un pasajero nace activo, con el email en minusculas, y no puede repetirse")
    void registrar() throws Exception {
        mockMvc.perform(admin(post(URL), ficha("Eva", "Eva@Ejemplo.test", "+56955551003")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.email").value("eva@ejemplo.test"))
                .andExpect(jsonPath("$.activo").value(true));
        mockMvc.perform(admin(post(URL), ficha("Otra", "EVA@ejemplo.test", ""))).andExpect(status().isConflict());
        mockMvc.perform(admin(put(URL + "/" + luis), ficha("Luis", "ana@ejemplo.test", "")))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("Dos registros a la vez con el mismo email: el segundo recibe 409 y no un error 500")
    void registroSimultaneo() throws Exception {
        //la otra peticion todavia no se ve al revisar, pero ya esta guardada al insertar
        doReturn(false).when(repository).existsByEmail(any());

        mockMvc.perform(admin(post(URL), ficha("Otra", "ana@ejemplo.test", ""))).andExpect(status().isConflict());
        assertEquals(2, repository.count());
    }

    @Test
    @DisplayName("Una ficha se puede abrir y guardar sin cambiar nada")
    void guardarSinCambios() throws Exception {
        String actual = mockMvc.perform(admin(get(URL + "/" + ana))).andReturn().getResponse().getContentAsString();
        mockMvc.perform(admin(put(URL + "/" + ana), actual))
                .andExpect(status().isOk())
                .andExpect(content().json(actual));
    }

    @ParameterizedTest(name = "Telefono no valido: \"{0}\"")
    @ValueSource(strings = {"1234567", "+56 9 abcd 1002", "+56  9 5555 1002", "+5 6 9 5 5 5 5 1 0 0 2 1"})
    void telefonoInvalido(String telefono) throws Exception {
        mockMvc.perform(admin(post(URL), ficha("Eva", "eva@ejemplo.test", telefono)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.telefono").exists());
    }

    //---------- Suspender y eliminar ----------

    @Test
    @DisplayName("Suspender dos veces lo deja suspendido, no lo vuelve a habilitar")
    void suspenderDosVeces() throws Exception {
        for (int i = 0; i < 2; i++) {
            mockMvc.perform(admin(patch(URL + "/" + ana + "/estado"), "{\"activo\": false}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.activo").value(false));
        }
        mockMvc.perform(admin(get(URL + "/activos"))).andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    @DisplayName("Si lo suspenden mientras otro administrador edita su ficha, sigue suspendido")
    void suspenderMientrasOtroEdita() throws Exception {
        //la edicion ya leyo la ficha (activo) y, antes de que guarde, otro administrador lo suspende
        Pasajero leidoAntes = repository.findById(ana).orElseThrow();
        mockMvc.perform(admin(patch(URL + "/" + ana + "/estado"), "{\"activo\": false}")).andExpect(status().isOk());
        doReturn(Optional.of(leidoAntes)).when(repository).findById(ana);

        mockMvc.perform(admin(put(URL + "/" + ana), ficha("Ana Soto", "ana@ejemplo.test", "")))
                .andExpect(status().isConflict());
        assertFalse(estaActivo(ana));
    }

    @Test
    @DisplayName("DELETE borra los datos personales y conserva el id para el historial")
    void eliminar() throws Exception {
        mockMvc.perform(admin(delete(URL + "/" + ana))).andExpect(status().isNoContent());

        assertEquals("Pasajero eliminado", columna("nombre", ana));
        assertFalse(columna("email", ana).contains("ana@"));
        assertNull(columna("telefono", ana));
        assertNull(columna("empresa", ana));
        assertFalse(estaActivo(ana));

        mockMvc.perform(get(URL + "/" + ana)).andExpect(jsonPath("$.nombre").value("Pasajero eliminado"));
        mockMvc.perform(admin(post(URL), ficha("Ana", "ana@ejemplo.test", ""))).andExpect(status().isCreated());
        mockMvc.perform(admin(delete(URL + "/999999"))).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Los datos eliminados no vuelven si otro administrador estaba editando la ficha")
    void eliminarMientrasOtroEdita() throws Exception {
        Pasajero leidoAntes = repository.findById(ana).orElseThrow();
        mockMvc.perform(admin(delete(URL + "/" + ana))).andExpect(status().isNoContent());
        doReturn(Optional.of(leidoAntes)).when(repository).findById(ana);

        mockMvc.perform(admin(put(URL + "/" + ana), ficha("Ana Soto", "ana@ejemplo.test", "")))
                .andExpect(status().isConflict());
        assertEquals("Pasajero eliminado", columna("nombre", ana));
    }

    @ParameterizedTest(name = "400 si el cuerpo es: {0}")
    @ValueSource(strings = {"", "{}", "{\"activo\": \"quizas\"}"})
    void estadoSinValor(String json) throws Exception {
        mockMvc.perform(admin(patch(URL + "/" + ana + "/estado"), json)).andExpect(status().isBadRequest());
        assertTrue(estaActivo(ana));
    }

    //---------- Listas ----------

    @Test
    @DisplayName("Las listas van por paginas y rechazan valores fuera de rango")
    void paginas() throws Exception {
        for (String ruta : new String[]{"", "/activos", "/empresa/o"}) {
            mockMvc.perform(admin(get(URL + ruta).param("tamano", "1").param("pagina", "1")))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(1)));
            mockMvc.perform(admin(get(URL + ruta).param("tamano", "5000")))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.tamano").exists());
        }
        mockMvc.perform(admin(get(URL + "/hola"))).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("La busqueda por empresa no distingue mayusculas y trata % como un texto cualquiera")
    void buscarPorEmpresa() throws Exception {
        mockMvc.perform(admin(get(URL + "/empresa/{empresa}", "HOTEL")))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].nombre").value("Luis"));
        mockMvc.perform(admin(get(URL + "/empresa/{empresa}", "%"))).andExpect(jsonPath("$", hasSize(0)));
    }
}
