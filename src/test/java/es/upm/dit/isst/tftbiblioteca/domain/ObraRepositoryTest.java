package es.upm.dit.isst.tftbiblioteca.domain;

import es.upm.dit.isst.tftbiblioteca.config.BibliotecaDataLoader;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * NIVEL 2 — INTEGRACIÓN · @DataJpaTest · CAJA NEGRA + CAJA BLANCA
 *
 * Slice JPA: H2 en memoria real, transacción que se revierte tras cada test.
 * Se combina:
 *   - Caja negra: contrato observable de CrudRepository y de la query derivada.
 *   - Caja blanca: casos que provocan cada rama del método
 *     {@code findByAutorContainingIgnoreCase} (exact match, upper, lower, parcial, vacío).
 *
 * {@link BibliotecaDataLoader} se sustituye por un mock para que los datos de
 * demo no interfieran con las aserciones de tamaño.
 */
@DataJpaTest
@DisplayName("ObraRepository — Integración: contrato CRUD y búsqueda por autor")
class ObraRepositoryTest {

    @Autowired
    private ObraRepository obraRepository;

    @Autowired
    private TestEntityManager entityManager;

    /** MockitoBean evita que el DataLoader cargue datos demo antes de cada test. */
    @MockitoBean
    private BibliotecaDataLoader dataLoader;

    // ──────────────────────────────────────────────────────────────────────────
    // Fixture: 3 obras por test (se revierten automáticamente)
    // ──────────────────────────────────────────────────────────────────────────

    @BeforeEach
    void setUp() {
        obraRepository.save(Obra.builder()
                .autor("Jorge Luis Borges")
                .titulo("Ficciones")
                .resumen("Laberintos y bibliotecas.")
                .palabrasClave(List.of("clasico", "relatos"))
                .build());
        obraRepository.save(Obra.builder()
                .autor("Jorge Luis Borges")
                .titulo("El Aleph")
                .resumen("Infinito y memoria.")
                .palabrasClave(List.of("cuento"))
                .build());
        obraRepository.save(Obra.builder()
                .autor("George Orwell")
                .titulo("1984")
                .resumen("Distopia sobre vigilancia.")
                .palabrasClave(List.of("distopia", "politica"))
                .build());
    }

    // ──────────────────────────────────────────────────────────────────────────
    // CAJA NEGRA: contrato heredado de CrudRepository
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("findAll() devuelve exactamente las 3 obras del fixture")
    void findAll_devuelveTresObras() {
        assertThat(obraRepository.findAll()).hasSize(3);
    }

    @Test
    @DisplayName("save() asigna identificador generado automáticamente")
    void save_asignaId() {
        Obra nueva = Obra.builder()
                .autor("Jane Austen")
                .titulo("Emma")
                .resumen("Novela de costumbres.")
                .palabrasClave(List.of("novela"))
                .build();
        Obra guardada = obraRepository.save(nueva);
        assertThat(guardada.getId()).isNotNull().isPositive();
    }

    @Test
    @DisplayName("findById() devuelve la obra guardada")
    void findById_devuelveObra() {
        Obra guardada = obraRepository.save(Obra.builder()
                .autor("Herman Melville")
                .titulo("Moby Dick")
                .resumen("La obsesión por la ballena blanca.")
                .palabrasClave(List.of("novela", "mar"))
                .build());

        Optional<Obra> resultado = obraRepository.findById(guardada.getId());
        assertThat(resultado).isPresent()
                .get()
                .extracting(Obra::getTitulo)
                .isEqualTo("Moby Dick");
    }

    @Test
    @DisplayName("deleteById() → findById() devuelve Optional vacío (no null)")
    void deleteById_luegoFindById_devuelveEmpty() {
        Obra guardada = obraRepository.save(Obra.builder()
                .autor("Autor Borrar")
                .titulo("Libro a borrar")
                .resumen("Se eliminará en el test.")
                .palabrasClave(List.of("test"))
                .build());
        Long id = guardada.getId();

        obraRepository.deleteById(id);

        assertThat(obraRepository.findById(id)).isEmpty();
    }

    // ──────────────────────────────────────────────────────────────────────────
    // CAJA NEGRA + CAJA BLANCA: findByAutorContainingIgnoreCase
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("búsqueda exacta 'Jorge Luis Borges' → 2 obras [caja negra]")
    void buscarPorAutor_exacto_devuelveObras() {
        List<Obra> resultado = obraRepository.findByAutorContainingIgnoreCase("Jorge Luis Borges");
        assertThat(resultado)
                .hasSize(2)
                .extracting(Obra::getAutor)
                .containsOnly("Jorge Luis Borges");
    }

    @Test
    @DisplayName("búsqueda parcial 'Borges' → 2 obras [caja negra: CONTAINING]")
    void buscarPorAutor_parcial_devuelveObras() {
        List<Obra> resultado = obraRepository.findByAutorContainingIgnoreCase("Borges");
        assertThat(resultado).hasSize(2);
    }

    @Test
    @DisplayName("búsqueda 'borges' en minúsculas → 2 obras [caja blanca: rama IGNORE_CASE lower]")
    void buscarPorAutor_minusculas_devuelveObras() {
        List<Obra> resultado = obraRepository.findByAutorContainingIgnoreCase("borges");
        assertThat(resultado).hasSize(2);
    }

    @Test
    @DisplayName("búsqueda 'BORGES' en mayúsculas → 2 obras [caja blanca: rama IGNORE_CASE upper]")
    void buscarPorAutor_mayusculas_devuelveObras() {
        List<Obra> resultado = obraRepository.findByAutorContainingIgnoreCase("BORGES");
        assertThat(resultado).hasSize(2);
    }

    @Test
    @DisplayName("búsqueda 'Jorge' → 2 obras Borges y ningún falso positivo")
    void buscarPorAutor_fragmento_devuelveMultiples() {
        List<Obra> resultado = obraRepository.findByAutorContainingIgnoreCase("Jorge");
        assertThat(resultado).hasSize(2);
    }

    @Test
    @DisplayName("búsqueda 'Dickens' sin coincidencias → lista vacía, no null [caja negra]")
    void buscarPorAutor_sinCoincidencias_devuelveListaVacia() {
        List<Obra> resultado = obraRepository.findByAutorContainingIgnoreCase("Dickens");
        assertThat(resultado).isNotNull().isEmpty();
    }

    // ──────────────────────────────────────────────────────────────────────────
    // TDD — Ciclo ROJO: demuestra que la BD rechaza datos inválidos
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    @Disabled("TDD · Rojo: quita @Disabled, observa el fallo, luego comprende por qué @NotBlank no llega a la BD sin validación explícita")
    @DisplayName("[TDD Rojo] guardar obra con autor vacío → excepción al flush")
    void save_deberiaFallar_cuandoAutorEsVacio() {
        Obra invalida = Obra.builder()
                .autor("")           // viola @NotBlank
                .titulo("Título")
                .resumen("Resumen.")
                .palabrasClave(List.of("test"))
                .build();
        obraRepository.save(invalida);

        // flush() materializa el INSERT en H2; la restricción NOT NULL del esquema
        // lanza ConstraintViolationException o similar
        assertThatThrownBy(() -> entityManager.flush())
                .isInstanceOf(Exception.class);
    }
}
