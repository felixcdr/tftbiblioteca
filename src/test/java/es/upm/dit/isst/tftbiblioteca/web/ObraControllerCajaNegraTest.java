package es.upm.dit.isst.tftbiblioteca.web;

import es.upm.dit.isst.tftbiblioteca.domain.Obra;
import es.upm.dit.isst.tftbiblioteca.domain.ObraRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * NIVEL 2 — INTEGRACIÓN · @WebMvcTest · CAJA NEGRA
 *
 * El controlador es una caja opaca. Solo conocemos el contrato HTTP:
 * rutas, métodos, cuerpos y códigos de respuesta.
 *
 * {@link ObraRepository} se mockea para aislar la capa web; no tocamos
 * la base de datos real. Spring Boot 3.4+ → usamos {@code @MockitoBean}.
 *
 * Todos los códigos HTTP producidos por el controlador tienen al menos un test:
 * 200, 201, 400, 404, 415.
 */
@WebMvcTest(ObraController.class)
@DisplayName("ObraController — Caja Negra: contrato HTTP observable")
class ObraControllerCajaNegraTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ObraRepository obraRepository;

    // ──────────────────────────────────────────────────────────────────────────
    // GET /biblioteca/obras
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("GET /biblioteca/obras sin parámetros → 200 + array JSON")
    void listar_devuelve200() throws Exception {
        when(obraRepository.findAll()).thenReturn(List.of());
        mvc.perform(get("/biblioteca/obras"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));
    }

    @Test
    @DisplayName("GET /biblioteca/obras?autor=Borges → 200 + 1 obra")
    void listar_conAutor_devuelveObras() throws Exception {
        Obra obra = crearObraMock(1L, "Jorge Luis Borges", "Ficciones");
        when(obraRepository.findByAutorContainingIgnoreCase("Borges")).thenReturn(List.of(obra));

        mvc.perform(get("/biblioteca/obras").param("autor", "Borges"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].autor").value("Jorge Luis Borges"));
    }

    @Test
    @DisplayName("GET /biblioteca/obras?autor=Desconocido → 200 + array vacío []")
    void listar_sinCoincidencias_devuelveArrayVacio() throws Exception {
        when(obraRepository.findByAutorContainingIgnoreCase("Desconocido")).thenReturn(List.of());

        mvc.perform(get("/biblioteca/obras").param("autor", "Desconocido"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(0));
    }

    // ──────────────────────────────────────────────────────────────────────────
    // GET /biblioteca/obras/{id}
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("GET /biblioteca/obras/1 obra existente → 200 + cuerpo")
    void consultar_obraExistente_devuelve200() throws Exception {
        Obra obra = crearObraMock(1L, "Autor", "Titulo");
        when(obraRepository.findById(1L)).thenReturn(Optional.of(obra));

        mvc.perform(get("/biblioteca/obras/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    @DisplayName("GET /biblioteca/obras/999 obra inexistente → 404")
    void consultar_obraInexistente_devuelve404() throws Exception {
        when(obraRepository.findById(999L)).thenReturn(Optional.empty());

        mvc.perform(get("/biblioteca/obras/999"))
                .andExpect(status().isNotFound());
    }

    // ──────────────────────────────────────────────────────────────────────────
    // POST /biblioteca/obras
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("POST /biblioteca/obras JSON válido → 201 + header Location")
    void crear_jsonValido_devuelve201() throws Exception {
        Obra guardada = crearObraMock(1L, "Autor", "Titulo");
        when(obraRepository.save(any(Obra.class))).thenReturn(guardada);

        MvcResult result = mvc.perform(post("/biblioteca/obras")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"autor":"Autor","titulo":"Titulo","resumen":"Resumen de prueba.","palabrasClave":["test"]}
                                """))
                .andExpect(status().isCreated())
                .andReturn();

        assertThat(result.getResponse().getHeader("Location"))
                .endsWith("/biblioteca/obras/1");
    }

    @Test
    @DisplayName("POST con autor vacío '' → 400 [partición inválida @NotBlank]")
    void crear_autorVacio_devuelve400() throws Exception {
        mvc.perform(post("/biblioteca/obras")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"autor":"","titulo":"Titulo","resumen":"Resumen.","palabrasClave":["test"]}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("POST sin campo titulo → 400 [campo obligatorio ausente]")
    void crear_sinTitulo_devuelve400() throws Exception {
        mvc.perform(post("/biblioteca/obras")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"autor":"Autor","resumen":"Resumen.","palabrasClave":["test"]}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("POST con palabrasClave vacía [] → 400 [partición inválida @NotEmpty]")
    void crear_palabrasClaveVacia_devuelve400() throws Exception {
        mvc.perform(post("/biblioteca/obras")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"autor":"Autor","titulo":"Titulo","resumen":"Resumen.","palabrasClave":[]}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("POST con JSON malformado → 400")
    void crear_jsonMalformado_devuelve400() throws Exception {
        mvc.perform(post("/biblioteca/obras")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{esto no es json"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("POST sin Content-Type → 415 Unsupported Media Type")
    void crear_sinContentType_devuelve415() throws Exception {
        mvc.perform(post("/biblioteca/obras")
                        .content("""
                                {"autor":"Autor","titulo":"Titulo","resumen":"Resumen.","palabrasClave":["test"]}
                                """))
                .andExpect(status().isUnsupportedMediaType());
    }

    // ──────────────────────────────────────────────────────────────────────────
    // PUT /biblioteca/obras/{id}/digital
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("PUT /{id}/digital con PDF válido → 200")
    void subirDigital_pdfValido_devuelve200() throws Exception {
        Obra obra = crearObraMock(1L, "Autor", "Titulo");
        when(obraRepository.findById(1L)).thenReturn(Optional.of(obra));
        when(obraRepository.save(any(Obra.class))).thenReturn(obra);

        mvc.perform(put("/biblioteca/obras/1/digital")
                        .contentType(MediaType.APPLICATION_PDF)
                        .content(new byte[]{1, 2, 3}))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("PUT /{id}/digital con cuerpo vacío → 400")
    void subirDigital_pdfVacio_devuelve400() throws Exception {
        mvc.perform(put("/biblioteca/obras/1/digital")
                        .contentType(MediaType.APPLICATION_PDF)
                        .content(new byte[0]))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("PUT /{id}/digital obra inexistente → 404")
    void subirDigital_obraInexistente_devuelve404() throws Exception {
        when(obraRepository.findById(999L)).thenReturn(Optional.empty());

        mvc.perform(put("/biblioteca/obras/999/digital")
                        .contentType(MediaType.APPLICATION_PDF)
                        .content(new byte[]{1, 2, 3}))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("PUT /{id}/digital con Content-Type incorrecto → 415")
    void subirDigital_contentTypeIncorrecto_devuelve415() throws Exception {
        mvc.perform(put("/biblioteca/obras/1/digital")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"dummy\":true}"))
                .andExpect(status().isUnsupportedMediaType());
    }

    // ──────────────────────────────────────────────────────────────────────────
    // GET /biblioteca/obras/{id}/digital
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("GET /{id}/digital obra con PDF → 200 + Content-Type: application/pdf")
    void descargarDigital_devuelve200_cuandoObraTienePdf() throws Exception {
        Obra obra = crearObraMock(1L, "Autor", "Titulo");
        obra.reemplazarCopiaDigital(new byte[]{1, 2, 3}, LocalDate.now());
        when(obraRepository.findById(1L)).thenReturn(Optional.of(obra));

        mvc.perform(get("/biblioteca/obras/1/digital"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PDF))
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("obra-1.pdf")));
    }

    @Test
    @DisplayName("GET /{id}/digital obra sin PDF → 404")
    void descargarDigital_devuelve404_cuandoObraSinPdf() throws Exception {
        Obra obra = crearObraMock(1L, "Autor", "Titulo");
        // sin llamar a reemplazarCopiaDigital → tieneCopiaDigital() = false
        when(obraRepository.findById(1L)).thenReturn(Optional.of(obra));

        mvc.perform(get("/biblioteca/obras/1/digital"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("GET /{id}/digital obra inexistente → 404")
    void descargarDigital_devuelve404_cuandoObraNoExiste() throws Exception {
        when(obraRepository.findById(999L)).thenReturn(Optional.empty());

        mvc.perform(get("/biblioteca/obras/999/digital"))
                .andExpect(status().isNotFound());
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Helper
    // ──────────────────────────────────────────────────────────────────────────

    /**
     * Crea una obra con id asignado usando el AllArgsConstructor de Lombok.
     * Orden de campos: (id, autor, titulo, resumen, palabrasClave, copiaDigitalPdf, fechaDeposito)
     */
    private Obra crearObraMock(Long id, String autor, String titulo) {
        return new Obra(id, autor, titulo, "Resumen de prueba para tests.", List.of("test"), null, null);
    }
}
