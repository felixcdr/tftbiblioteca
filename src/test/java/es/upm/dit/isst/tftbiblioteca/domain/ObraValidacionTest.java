package es.upm.dit.isst.tftbiblioteca.domain;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * NIVEL 1 — UNITARIO · CAJA NEGRA
 *
 * Tratamos {@link Obra} como una especificación observable: solo leemos las
 * anotaciones de validación (contrato público) sin mirar la implementación.
 *
 * Técnicas aplicadas:
 *   - Partición de equivalencia: clases válidas e inválidas por campo.
 *   - Análisis de valores límite: máximo exacto (válido) y máximo+1 (inválido).
 *
 * El motor Jakarta Validation funciona sin Spring, así que estos tests son
 * instantáneos y no levantan contexto alguno.
 */
@DisplayName("ObraValidacion — Caja Negra: particiones y límites de validación")
class ObraValidacionTest {

    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Helpers
    // ──────────────────────────────────────────────────────────────────────────

    /** Construye una obra completamente válida para usar como punto de partida. */
    private Obra obraValida() {
        return Obra.builder()
                .autor("Autor Válido")
                .titulo("Título Válido")
                .resumen("Resumen válido para la prueba.")
                .palabrasClave(List.of("clave"))
                .build();
    }

    /** Filtra las violaciones al campo indicado. */
    private Set<ConstraintViolation<Obra>> violacionesDe(Obra obra, String campo) {
        return validator.validate(obra).stream()
                .filter(v -> v.getPropertyPath().toString().equals(campo)
                          || v.getPropertyPath().toString().startsWith(campo + "["))
                .collect(Collectors.toSet());
    }

    private String cadena(int longitud) {
        return "x".repeat(longitud);
    }

    // ──────────────────────────────────────────────────────────────────────────
    // autor
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("autor null → violación @NotBlank")
    void autor_nulo_violaNotBlank() {
        Obra obra = obraValida();
        obra.setAutor(null);
        assertThat(violacionesDe(obra, "autor")).isNotEmpty();
    }

    @Test
    @DisplayName("autor vacío '' → violación @NotBlank [partición inválida]")
    void autor_vacio_violaNotBlank() {
        Obra obra = obraValida();
        obra.setAutor("");
        assertThat(violacionesDe(obra, "autor")).isNotEmpty();
    }

    @Test
    @DisplayName("autor solo espacios '   ' → violación @NotBlank [partición inválida]")
    void autor_soloEspacios_violaNotBlank() {
        Obra obra = obraValida();
        obra.setAutor("   ");
        assertThat(violacionesDe(obra, "autor")).isNotEmpty();
    }

    @Test
    @DisplayName("autor con 200 caracteres → sin violación [límite válido]")
    void autor_200chars_valido() {
        Obra obra = obraValida();
        obra.setAutor(cadena(200));
        assertThat(violacionesDe(obra, "autor")).isEmpty();
    }

    @Test
    @DisplayName("autor con 201 caracteres → violación @Size [límite inválido]")
    void autor_201chars_violaSize() {
        Obra obra = obraValida();
        obra.setAutor(cadena(201));
        assertThat(violacionesDe(obra, "autor")).isNotEmpty();
    }

    // ──────────────────────────────────────────────────────────────────────────
    // titulo
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("titulo null → violación @NotBlank")
    void titulo_nulo_violaNotBlank() {
        Obra obra = obraValida();
        obra.setTitulo(null);
        assertThat(violacionesDe(obra, "titulo")).isNotEmpty();
    }

    @Test
    @DisplayName("titulo vacío → violación @NotBlank [partición inválida]")
    void titulo_vacio_violaNotBlank() {
        Obra obra = obraValida();
        obra.setTitulo("");
        assertThat(violacionesDe(obra, "titulo")).isNotEmpty();
    }

    @Test
    @DisplayName("titulo con 250 caracteres → sin violación [límite válido]")
    void titulo_250chars_valido() {
        Obra obra = obraValida();
        obra.setTitulo(cadena(250));
        assertThat(violacionesDe(obra, "titulo")).isEmpty();
    }

    @Test
    @DisplayName("titulo con 251 caracteres → violación @Size [límite inválido]")
    void titulo_251chars_violaSize() {
        Obra obra = obraValida();
        obra.setTitulo(cadena(251));
        assertThat(violacionesDe(obra, "titulo")).isNotEmpty();
    }

    // ──────────────────────────────────────────────────────────────────────────
    // resumen
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("resumen null → violación @NotBlank")
    void resumen_nulo_violaNotBlank() {
        Obra obra = obraValida();
        obra.setResumen(null);
        assertThat(violacionesDe(obra, "resumen")).isNotEmpty();
    }

    @Test
    @DisplayName("resumen vacío → violación @NotBlank [partición inválida]")
    void resumen_vacio_violaNotBlank() {
        Obra obra = obraValida();
        obra.setResumen("");
        assertThat(violacionesDe(obra, "resumen")).isNotEmpty();
    }

    @Test
    @DisplayName("resumen con 4000 caracteres → sin violación [límite válido]")
    void resumen_4000chars_valido() {
        Obra obra = obraValida();
        obra.setResumen(cadena(4000));
        assertThat(violacionesDe(obra, "resumen")).isEmpty();
    }

    @Test
    @DisplayName("resumen con 4001 caracteres → violación @Size [límite inválido]")
    void resumen_4001chars_violaSize() {
        Obra obra = obraValida();
        obra.setResumen(cadena(4001));
        assertThat(violacionesDe(obra, "resumen")).isNotEmpty();
    }

    // ──────────────────────────────────────────────────────────────────────────
    // palabrasClave (lista)
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("palabrasClave vacía [] → violación @NotEmpty [partición inválida]")
    void palabrasClave_listaVacia_violaNotEmpty() {
        Obra obra = obraValida();
        obra.setPalabrasClave(Collections.emptyList());
        assertThat(violacionesDe(obra, "palabrasClave")).isNotEmpty();
    }

    @Test
    @DisplayName("palabrasClave con 10 elementos → sin violación [límite válido]")
    void palabrasClave_10elementos_valido() {
        Obra obra = obraValida();
        obra.setPalabrasClave(Collections.nCopies(10, "clave"));
        assertThat(violacionesDe(obra, "palabrasClave")).isEmpty();
    }

    @Test
    @DisplayName("palabrasClave con 11 elementos → violación @Size [límite inválido]")
    void palabrasClave_11elementos_violaSize() {
        Obra obra = obraValida();
        obra.setPalabrasClave(Collections.nCopies(11, "clave"));
        assertThat(violacionesDe(obra, "palabrasClave")).isNotEmpty();
    }

    @Test
    @DisplayName("palabrasClave con elemento en blanco → violación @NotBlank en elemento")
    void palabrasClave_elementoEnBlanco_violaNotBlank() {
        Obra obra = obraValida();
        obra.setPalabrasClave(List.of("   "));
        // La violación tiene la ruta "palabrasClave[0].<list element>"
        Set<ConstraintViolation<Obra>> all = validator.validate(obra);
        assertThat(all).anyMatch(v -> v.getPropertyPath().toString().contains("palabrasClave"));
    }

    @Test
    @DisplayName("palabra clave con 50 caracteres → sin violación [límite válido]")
    void palabrasClave_elemento50chars_valido() {
        Obra obra = obraValida();
        obra.setPalabrasClave(List.of(cadena(50)));
        assertThat(validator.validate(obra)).isEmpty();
    }

    @Test
    @DisplayName("palabra clave con 51 caracteres → violación @Size en elemento [límite inválido]")
    void palabrasClave_elemento51chars_violaSize() {
        Obra obra = obraValida();
        obra.setPalabrasClave(List.of(cadena(51)));
        Set<ConstraintViolation<Obra>> all = validator.validate(obra);
        assertThat(all).anyMatch(v -> v.getPropertyPath().toString().contains("palabrasClave"));
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Obra completamente válida
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("obra completamente válida → cero violaciones [partición válida]")
    void obraValida_ceroViolaciones() {
        assertThat(validator.validate(obraValida())).isEmpty();
    }
}
