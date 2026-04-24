package es.upm.dit.isst.tftbiblioteca;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import es.upm.dit.isst.tftbiblioteca.domain.Obra;
import es.upm.dit.isst.tftbiblioteca.domain.ObraRepository;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest 
public class ObraRepositoryTests { 
	@Autowired 
	private ObraRepository obraRepository; 
	@Test 
	void filtraPorAutorIgnorandoMayusculas() { 		    	         		obraRepository.save(Obra.builder() 
		.autor("Gabriel Garcia Marquez") 
		.titulo("Cien años de soledad") 
		.resumen("Macondo y varias generaciones.")
		.palabrasClave(List.of("novela")) 
		.build());
		List<Obra> obras =		     obraRepository.findByAutorContainingIgnoreCase("garcia"); 	assertThat(obras).hasSize(1); 
	assertThat(obras).extracting(Obra::getTitulo) .contains("Cien años de soledad"); 
} }
