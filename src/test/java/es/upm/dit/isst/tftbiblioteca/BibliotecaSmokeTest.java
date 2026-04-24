package es.upm.dit.isst.tftbiblioteca;

import es.upm.dit.isst.tftbiblioteca.domain.Obra;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.ApplicationContext;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * NIVEL 3 — E2E · @SpringBootTest · CAJA NEGRA
 *
 * Contexto completo con Tomcat en puerto aleatorio. {@link es.upm.dit.isst.tftbiblioteca.config.BibliotecaDataLoader}
 * ejecuta intencionadamente y precarga 4 obras demo (incluida 1 con PDF).
 *
 * Se usa {@link TestRestTemplate} para HTTP real de extremo a extremo:
 * JPA + H2 + Controlador + Handler de excepciones integrados.
 *
 * Nota: la H2 es compartida entre tests E2E del mismo contexto. Se usa
 * {@code hasSizeGreaterThanOrEqualTo} para tolerar obras añadidas por otros tests.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@DisplayName("BibliotecaSmokeTest — E2E: sistema completo con datos demo")
class BibliotecaSmokeTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @LocalServerPort
    private int port;

    @Autowired
    private ApplicationContext applicationContext;

    private String url(String path) {
        return "http://localhost:" + port + path;
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Contexto y datos demo
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("El contexto de Spring arranca sin errores")
    void contextoArranca() {
        assertThat(applicationContext).isNotNull();
    }

    @Test
    @DisplayName("GET /biblioteca/obras → al menos 4 obras del DataLoader")
    void listar_devuelveObrasDemo() {
        ResponseEntity<Obra[]> response =
                restTemplate.getForEntity(url("/biblioteca/obras"), Obra[].class);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody())
                .isNotNull()
                .hasSizeGreaterThanOrEqualTo(4);
    }

    @Test
    @DisplayName("GET /biblioteca/obras?autor=Borges → 2 obras de Borges")
    void listar_filtroBorges_devuelve2Obras() {
        ResponseEntity<Obra[]> response =
                restTemplate.getForEntity(url("/biblioteca/obras?autor=Borges"), Obra[].class);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody())
                .isNotNull()
                .hasSize(2)
                .extracting(Obra::getAutor)
                .containsOnly("Jorge Luis Borges");
    }

    @Test
    @DisplayName("GET /biblioteca/obras?autor=borges (minúsculas) → 2 obras [case-insensitive]")
    void listar_filtroBorgesMinusculas_devuelveObras() {
        ResponseEntity<Obra[]> response =
                restTemplate.getForEntity(url("/biblioteca/obras?autor=borges"), Obra[].class);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody()).isNotNull().hasSize(2);
    }

    @Test
    @DisplayName("GET /biblioteca/obras/1 obra existente → 200 con id y autor en cuerpo")
    void consultar_obraExistente_devuelve200() {
        // Usamos String para evitar que @JsonProperty(READ_ONLY) en el campo id
        // impida la deserialización de vuelta a Obra
        ResponseEntity<String> response =
                restTemplate.getForEntity(url("/biblioteca/obras/1"), String.class);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody())
                .contains("\"id\":1")
                .contains("\"autor\":\"Jorge Luis Borges\"");
    }

    @Test
    @DisplayName("GET /biblioteca/obras/999 obra inexistente → 404")
    void consultar_obraInexistente_devuelve404() {
        ResponseEntity<String> response =
                restTemplate.getForEntity(url("/biblioteca/obras/999"), String.class);

        assertThat(response.getStatusCode().value()).isEqualTo(404);
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Creación
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("POST válido → 201 + header Location apunta a la nueva obra")
    void crear_obraValida_devuelve201ConLocation() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        String body = """
                {"autor":"Test Autor","titulo":"Test Titulo","resumen":"Resumen de integración.","palabrasClave":["integration"]}
                """;

        ResponseEntity<Obra> response = restTemplate.postForEntity(
                url("/biblioteca/obras"), new HttpEntity<>(body, headers), Obra.class);

        assertThat(response.getStatusCode().value()).isEqualTo(201);
        assertThat(response.getHeaders().getLocation()).isNotNull();
        assertThat(response.getHeaders().getLocation().toString())
                .contains("/biblioteca/obras/");
    }

    @Test
    @DisplayName("POST con autor vacío → 400 con 'autor' en el cuerpo")
    void crear_autorVacio_devuelve400ConCampoEnBody() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        String body = """
                {"autor":"","titulo":"Titulo","resumen":"Resumen.","palabrasClave":["test"]}
                """;

        ResponseEntity<String> response = restTemplate.postForEntity(
                url("/biblioteca/obras"), new HttpEntity<>(body, headers), String.class);

        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(response.getBody()).contains("autor");
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Copia digital
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("GET /biblioteca/obras/1/digital → 200 + Content-Type PDF + bytes no vacíos")
    void descargar_obra1_tienePdf() {
        ResponseEntity<byte[]> response =
                restTemplate.getForEntity(url("/biblioteca/obras/1/digital"), byte[].class);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PDF);
        assertThat(response.getBody()).isNotEmpty();
    }

    @Test
    @DisplayName("GET /biblioteca/obras/2/digital → 404 (obra 2 no tiene PDF en DataLoader)")
    void descargar_obra2_sinPdf_devuelve404() {
        ResponseEntity<String> response =
                restTemplate.getForEntity(url("/biblioteca/obras/2/digital"), String.class);

        assertThat(response.getStatusCode().value()).isEqualTo(404);
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Infraestructura complementaria
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("GET /api/obras → 200 HAL JSON (Spring Data REST)")
    void springDataRest_devuelveHalJson() {
        ResponseEntity<String> response =
                restTemplate.getForEntity(url("/api/obras"), String.class);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody()).contains("_embedded");
    }

    @Test
    @DisplayName("GET /swagger-ui/index.html → 200 (Swagger UI operativo)")
    void swaggerUi_devuelve200() {
        ResponseEntity<String> response =
                restTemplate.getForEntity(url("/swagger-ui/index.html"), String.class);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
    }

    // ──────────────────────────────────────────────────────────────────────────
    // TDD — Flujo completo POST → PUT PDF → GET PDF
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    @Disabled("TDD · Rojo: quita @Disabled para ver el flujo completo y describirlo como actividad docente")
    @DisplayName("[TDD Rojo] Flujo completo: crear obra → subir PDF → descargar PDF → bytes iguales")
    void flujoCompleto_crearSubirDescargar_bytesIguales() {
        // 1. Crear obra
        HttpHeaders jsonHeaders = new HttpHeaders();
        jsonHeaders.setContentType(MediaType.APPLICATION_JSON);
        String obraJson = """
                {"autor":"TDD Autor","titulo":"TDD Titulo","resumen":"Flujo completo.","palabrasClave":["tdd"]}
                """;
        ResponseEntity<Obra> created = restTemplate.postForEntity(
                url("/biblioteca/obras"), new HttpEntity<>(obraJson, jsonHeaders), Obra.class);
        assertThat(created.getStatusCode().value()).isEqualTo(201);
        Long id = created.getBody().getId();

        // 2. Subir PDF
        byte[] pdfOriginal = {80, 68, 70, 45, 49, 46, 52}; // bytes "PDF-1.4"
        HttpHeaders pdfHeaders = new HttpHeaders();
        pdfHeaders.setContentType(MediaType.APPLICATION_PDF);
        restTemplate.put(url("/biblioteca/obras/" + id + "/digital"),
                new HttpEntity<>(pdfOriginal, pdfHeaders));

        // 3. Descargar PDF y comparar bytes
        ResponseEntity<byte[]> downloaded =
                restTemplate.getForEntity(url("/biblioteca/obras/" + id + "/digital"), byte[].class);
        assertThat(downloaded.getStatusCode().value()).isEqualTo(200);
        assertThat(downloaded.getBody()).containsExactly(pdfOriginal);
    }
}
