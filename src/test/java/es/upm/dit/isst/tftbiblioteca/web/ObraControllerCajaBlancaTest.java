package es.upm.dit.isst.tftbiblioteca.web;

import es.upm.dit.isst.tftbiblioteca.domain.Obra;
import es.upm.dit.isst.tftbiblioteca.domain.ObraRepository;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * NIVEL 2 — INTEGRACIÓN · @WebMvcTest · CAJA BLANCA
 *
 * Conocemos el código de {@link ObraController} y ejercitamos CADA RAMA
 * verificando las interacciones con el repositorio mediante {@code verify()}
 * y {@link ArgumentCaptor}.
 *
 * Este test complementa {@link ObraControllerCajaNegraTest}: donde aquél
 * comprueba el contrato HTTP visible, aquí comprobamos las decisiones internas.
 */
@WebMvcTest(ObraController.class)
@DisplayName("ObraController — Caja Blanca: ramas internas + verify/captor")
class ObraControllerCajaBlancaTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ObraRepository obraRepository;

    // ──────────────────────────────────────────────────────────────────────────
    // Ramas de listar(): autor null vs. en blanco vs. con valor
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Rama null: GET sin ?autor → invoca findAll(), nunca findByAutor")
    void listar_invocaFindAll_cuandoAutorEsNull() throws Exception {
        when(obraRepository.findAll()).thenReturn(List.of());

        mvc.perform(get("/biblioteca/obras"))
                .andExpect(status().isOk());

        verify(obraRepository, times(1)).findAll();
        verify(obraRepository, never()).findByAutorContainingIgnoreCase(anyString());
    }

    @Test
    @DisplayName("Rama blank: GET ?autor=   (espacios) → invoca findAll(), nunca findByAutor")
    void listar_invocaFindAll_cuandoAutorEsBlanco() throws Exception {
        when(obraRepository.findAll()).thenReturn(List.of());

        mvc.perform(get("/biblioteca/obras").param("autor", "   "))
                .andExpect(status().isOk());

        verify(obraRepository, times(1)).findAll();
        verify(obraRepository, never()).findByAutorContainingIgnoreCase(anyString());
    }

    @Test
    @DisplayName("Rama with-value: GET ?autor=Borges → invoca findByAutorContainingIgnoreCase('Borges')")
    void listar_invocaFindByAutor_cuandoAutorTieneValor() throws Exception {
        when(obraRepository.findByAutorContainingIgnoreCase("Borges")).thenReturn(List.of());

        mvc.perform(get("/biblioteca/obras").param("autor", "Borges"))
                .andExpect(status().isOk());

        verify(obraRepository, times(1)).findByAutorContainingIgnoreCase("Borges");
        verify(obraRepository, never()).findAll();
    }

    @Test
    @DisplayName("ArgumentCaptor: el string pasado a findByAutor es exactamente el recibido en ?autor")
    void listar_argCaptor_pasaAutorExacto_alRepositorio() throws Exception {
        ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);
        when(obraRepository.findByAutorContainingIgnoreCase(any())).thenReturn(List.of());

        mvc.perform(get("/biblioteca/obras").param("autor", "  Tolkien  "))
                .andExpect(status().isOk());

        verify(obraRepository).findByAutorContainingIgnoreCase(captor.capture());
        assertThat(captor.getValue()).isEqualTo("  Tolkien  ");
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Ordenamiento interno por id
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("El controlador ordena por id: mock [3,1,2] → respuesta [1,2,3]")
    void listar_ordenaPorId_independientementeDelOrdenDelRepo() throws Exception {
        Obra o3 = new Obra(3L, "C", "T3", "R", List.of("c"), null, null);
        Obra o1 = new Obra(1L, "A", "T1", "R", List.of("a"), null, null);
        Obra o2 = new Obra(2L, "B", "T2", "R", List.of("b"), null, null);
        when(obraRepository.findAll()).thenReturn(List.of(o3, o1, o2));

        mvc.perform(get("/biblioteca/obras"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[1].id").value(2))
                .andExpect(jsonPath("$[2].id").value(3));
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Ramas de subirDigital(): pdf vacío (guard) vs. pdf con bytes
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Rama empty-pdf: PDF vacío → 400 Y el repo nunca se consulta")
    void subirDigital_devuelve400_yNoConsultaRepo_cuandoPdfVacio() throws Exception {
        mvc.perform(put("/biblioteca/obras/1/digital")
                        .contentType(MediaType.APPLICATION_PDF)
                        .content(new byte[0]))
                .andExpect(status().isBadRequest());

        verify(obraRepository, never()).findById(any());
    }

    @Test
    @DisplayName("ArgumentCaptor: fechaDeposito guardada == LocalDate.now()")
    void subirDigital_guardaObra_conFechaHoy() throws Exception {
        Obra obra = Obra.builder()
                .autor("Autor").titulo("Titulo").resumen("Res.").palabrasClave(List.of("k")).build();
        when(obraRepository.findById(1L)).thenReturn(Optional.of(obra));
        when(obraRepository.save(any(Obra.class))).thenAnswer(inv -> inv.getArgument(0));

        mvc.perform(put("/biblioteca/obras/1/digital")
                        .contentType(MediaType.APPLICATION_PDF)
                        .content(new byte[]{1, 2, 3}))
                .andExpect(status().isOk());

        ArgumentCaptor<Obra> captor = ArgumentCaptor.forClass(Obra.class);
        verify(obraRepository).save(captor.capture());
        assertThat(captor.getValue().getFechaDeposito()).isEqualTo(LocalDate.now());
    }

    @Test
    @DisplayName("ArgumentCaptor: bytes del PDF guardados == bytes del request")
    void subirDigital_guardaObra_conBytesRecibidos() throws Exception {
        byte[] pdfEsperado = {10, 20, 30, 40};
        Obra obra = Obra.builder()
                .autor("Autor").titulo("Titulo").resumen("Res.").palabrasClave(List.of("k")).build();
        when(obraRepository.findById(1L)).thenReturn(Optional.of(obra));
        when(obraRepository.save(any(Obra.class))).thenAnswer(inv -> inv.getArgument(0));

        mvc.perform(put("/biblioteca/obras/1/digital")
                        .contentType(MediaType.APPLICATION_PDF)
                        .content(pdfEsperado))
                .andExpect(status().isOk());

        ArgumentCaptor<Obra> captor = ArgumentCaptor.forClass(Obra.class);
        verify(obraRepository).save(captor.capture());
        assertThat(captor.getValue().getCopiaDigitalPdf()).containsExactly(pdfEsperado);
    }

    // ──────────────────────────────────────────────────────────────────────────
    // TDD — Ciclo ROJO: guardia de regresión
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    @Disabled("TDD · Rojo: quita @Disabled, observa el fallo si alguien añade un findAll() en crear()")
    @DisplayName("[TDD Rojo] POST crear nunca debe invocar findAll()")
    void crear_noDebeInvocar_findAll() throws Exception {
        Obra guardada = new Obra(1L, "Autor", "Titulo", "Resumen.", List.of("k"), null, null);
        when(obraRepository.save(any(Obra.class))).thenReturn(guardada);

        mvc.perform(post("/biblioteca/obras")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"autor":"Autor","titulo":"Titulo","resumen":"Resumen.","palabrasClave":["k"]}
                                """))
                .andExpect(status().isCreated());

        verify(obraRepository, never()).findAll();
    }
}
