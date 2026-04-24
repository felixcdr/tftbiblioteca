package es.upm.dit.isst.tftbiblioteca;

import static org.mockito.Mockito.when;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import es.upm.dit.isst.tftbiblioteca.domain.ObraRepository;
import es.upm.dit.isst.tftbiblioteca.web.ObraController;

@WebMvcTest(ObraController.class)
class ObraControllerTests {
    @Autowired MockMvc mockMvc;
    @MockBean ObraRepository obraRepository;

    @Test
    void devuelve404SiLaObraNoExiste() throws Exception {
        when(obraRepository.findById(99L))
            .thenReturn(Optional.empty());
        mockMvc.perform(get("/biblioteca/obras/99"))
               .andExpect(status().isNotFound());
    }
}

