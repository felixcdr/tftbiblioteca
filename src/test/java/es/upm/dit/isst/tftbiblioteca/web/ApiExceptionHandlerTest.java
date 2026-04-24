package es.upm.dit.isst.tftbiblioteca.web;

import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.http.MockHttpInputMessage;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * NIVEL 1 — UNITARIO · CAJA BLANCA
 *
 * {@link ApiExceptionHandler} es un POJO anotado con {@code @RestControllerAdvice}.
 * Lo instanciamos directamente sin levantar Spring, lo que convierte este test
 * en un test unitario puro.
 *
 * Objetivo: cubrir las 4 ramas del método privado {@code resolveMessage}:
 *   Rama 1: BindException con FieldError presente
 *   Rama 2: BindException sin FieldError
 *   Rama 3: Excepción no-BindException con mensaje no null
 *   Rama 4: Excepción no-BindException con mensaje null
 */
@DisplayName("ApiExceptionHandler — Caja Blanca: ramas de resolveMessage()")
class ApiExceptionHandlerTest {

    private final ApiExceptionHandler handler = new ApiExceptionHandler();

    // ──────────────────────────────────────────────────────────────────────────
    // Rama 1: BindException + FieldError presente
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Rama 1: BindException con FieldError → 'campo: mensaje'")
    void handleBadRequest_conFieldError_devuelveCampoYMensaje() {
        BeanPropertyBindingResult bindingResult =
                new BeanPropertyBindingResult(new Object(), "obra");
        bindingResult.addError(
                new FieldError("obra", "autor", "no debe estar en blanco"));
        BindException ex = new BindException(bindingResult);

        ResponseEntity<String> response = handler.handleBadRequest(ex);

        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(response.getBody()).isEqualTo("autor: no debe estar en blanco");
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Rama 2: BindException sin FieldError
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Rama 2: BindException sin FieldError → 'Solicitud invalida'")
    void handleBadRequest_bindExceptionSinFieldError_devuelveMensajeGenerico() {
        BeanPropertyBindingResult bindingResult =
                new BeanPropertyBindingResult(new Object(), "obra");
        // No se añade ningún FieldError
        BindException ex = new BindException(bindingResult);

        ResponseEntity<String> response = handler.handleBadRequest(ex);

        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(response.getBody()).isEqualTo("Solicitud invalida");
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Rama 3: Excepción no-BindException con mensaje no null
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Rama 3: ConstraintViolationException con mensaje → devuelve el mensaje")
    void handleBadRequest_constraintViolation_devuelveMensaje() {
        ConstraintViolationException ex =
                new ConstraintViolationException("must not be blank", Set.of());

        ResponseEntity<String> response = handler.handleBadRequest(ex);

        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(response.getBody()).isEqualTo("must not be blank");
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Rama 4: Excepción no-BindException con mensaje null
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Rama 4: HttpMessageNotReadableException sin causa → 'Solicitud invalida'")
    void handleBadRequest_mensajeNull_devuelveMensajeGenerico() {
        // HttpMessageNotReadableException con mensaje vacío → getMessage() empieza por texto del constructor
        // Para provocar mensaje null usamos una subclase anónima
        Exception ex = new RuntimeException((String) null) {};

        ResponseEntity<String> response = handler.handleBadRequest(ex);

        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(response.getBody()).isEqualTo("Solicitud invalida");
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Verificación adicional: JSON mal formado produce 400
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("HttpMessageNotReadableException con mensaje → devuelve el mensaje")
    void handleBadRequest_jsonMalformado_devuelve400() {
        HttpMessageNotReadableException ex =
                new HttpMessageNotReadableException("JSON parse error", new MockHttpInputMessage(new byte[0]));

        ResponseEntity<String> response = handler.handleBadRequest(ex);

        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(response.getBody()).startsWith("JSON parse error");
    }
}
