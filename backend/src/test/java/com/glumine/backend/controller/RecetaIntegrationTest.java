package com.glumine.backend.controller;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import com.glumine.backend.model.Dificultad;
import com.glumine.backend.model.NecesidadAlimentaria;
import com.glumine.backend.model.Receta;
import com.glumine.backend.repository.NecesidadAlimentariaRepository;
import com.glumine.backend.repository.RecetaRepository;

/**
 * Recipe search against the local PostgreSQL database (RF-06, RF-07, RF-08).
 * Each test creates its own recipes, whose titles start with a random prefix, and deletes them at the end.
 * Searching with ?q=prefix keeps the example recipes out of the results.
 */
@SpringBootTest
@AutoConfigureMockMvc
class RecetaIntegrationTest {

	@Autowired
	MockMvc mvc;

	@Autowired
	RecetaRepository recetas;

	@Autowired
	NecesidadAlimentariaRepository necesidades;

	String prefijo;
	final List<Long> creadas = new ArrayList<>();
	Long idEnsalada;

	@BeforeEach
	void crearRecetas() {
		prefijo = "zz" + UUID.randomUUID().toString().substring(0, 8);
		NecesidadAlimentaria vegana = necesidad(NecesidadAlimentaria.VEGANA);
		NecesidadAlimentaria celiaquia = necesidad(NecesidadAlimentaria.CELIAQUIA);
		NecesidadAlimentaria diabetes = necesidad(NecesidadAlimentaria.DIABETES);

		idEnsalada = guardar(new Receta(prefijo + " Ensalada", "Fresca", "Comida", Dificultad.FACIL, 15, 2)
				.conNecesidad(vegana).conNecesidad(celiaquia)
				.conIngrediente("Garbanzos cocidos", new BigDecimal("400"), "g")
				.conIngrediente("Tomate", new BigDecimal("2"), "unidades")
				.conPaso("Primero")
				.conPaso("Segundo")
				.conPaso("Tercero"));
		guardar(new Receta(prefijo + " Lentejas", null, "Comida", Dificultad.MEDIA, 50, 4)
				.conNecesidad(vegana).conNecesidad(celiaquia).conNecesidad(diabetes)
				.conIngrediente("Lentejas", new BigDecimal("300"), "g")
				.conPaso("Cocer"));
		guardar(new Receta(prefijo + " Tortilla", null, "Cena", Dificultad.MEDIA, 30, 3)
				.conNecesidad(celiaquia).conNecesidad(diabetes)
				.conIngrediente("Huevos", new BigDecimal("4"), "unidades")
				.conPaso("Batir"));
	}

	@AfterEach
	void borrarRecetas() {
		recetas.deleteAllById(creadas);
	}

	@Test
	void sinTokenNoSePuedeConsultar() throws Exception {
		mvc.perform(get("/api/recetas")).andExpect(status().isUnauthorized());
	}

	@Test
	void buscarPorNombreDevuelveLasRecetasOrdenadasConSusEtiquetas() throws Exception {
		mvc.perform(get("/api/recetas").param("q", prefijo.toUpperCase()).with(jwt()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElementos").value(3))
				.andExpect(jsonPath("$.contenido[*].titulo").value(contains(
						prefijo + " Ensalada", prefijo + " Lentejas", prefijo + " Tortilla")))
				.andExpect(jsonPath("$.contenido[0].necesidades[*].codigo").value(containsInAnyOrder("VEGANA", "CELIAQUIA")))
				.andExpect(jsonPath("$.contenido[0].necesidades[0].nombre").isNotEmpty())
				.andExpect(jsonPath("$.contenido[0].ingredientes").doesNotExist());
	}

	@Test
	void variasNecesidadesSeCombinanConY() throws Exception {
		// Vegan AND diabetes: only the lentils have both
		mvc.perform(get("/api/recetas").param("q", prefijo)
				.param("necesidad", "VEGANA").param("necesidad", "diabetes").with(jwt()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.contenido[*].titulo").value(contains(prefijo + " Lentejas")));

		// The same, written as a list separated by commas
		mvc.perform(get("/api/recetas").param("q", prefijo).param("necesidad", "VEGANA,DIABETES").with(jwt()))
				.andExpect(jsonPath("$.totalElementos").value(1));
	}

	@Test
	void filtrosDeCategoriaDificultadTiempoEIngrediente() throws Exception {
		mvc.perform(get("/api/recetas").param("q", prefijo).param("categoria", "comida")
				.param("dificultad", "MEDIA").with(jwt()))
				.andExpect(jsonPath("$.contenido[*].titulo").value(contains(prefijo + " Lentejas")));

		mvc.perform(get("/api/recetas").param("q", prefijo).param("tiempoMax", "30").with(jwt()))
				.andExpect(jsonPath("$.contenido[*].titulo").value(contains(prefijo + " Ensalada", prefijo + " Tortilla")));

		mvc.perform(get("/api/recetas").param("q", prefijo).param("ingrediente", "garbanzo").with(jwt()))
				.andExpect(jsonPath("$.contenido[*].titulo").value(contains(prefijo + " Ensalada")));
	}

	@Test
	void sinResultadosDevuelveUnaListaVacia() throws Exception {
		mvc.perform(get("/api/recetas").param("q", prefijo).param("necesidad", "VEGANA")
				.param("dificultad", "DIFICIL").with(jwt()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElementos").value(0))
				.andExpect(jsonPath("$.contenido").value(hasSize(0)));
	}

	@Test
	void losComodinesDelUsuarioNoSeInterpretan() throws Exception {
		mvc.perform(get("/api/recetas").param("q", prefijo + "%").with(jwt()))
				.andExpect(jsonPath("$.totalElementos").value(0));
	}

	@Test
	void laPaginacionRespetaElTamano() throws Exception {
		mvc.perform(get("/api/recetas").param("q", prefijo).param("tamano", "2").param("pagina", "1").with(jwt()))
				.andExpect(jsonPath("$.contenido[*].titulo").value(contains(prefijo + " Tortilla")))
				.andExpect(jsonPath("$.pagina").value(1))
				.andExpect(jsonPath("$.totalPaginas").value(2));
	}

	@Test
	void elDetalleTraeIngredientesYPasosEnOrden() throws Exception {
		mvc.perform(get("/api/recetas/{id}", idEnsalada).with(jwt()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.titulo").value(prefijo + " Ensalada"))
				.andExpect(jsonPath("$.dificultad").value("FACIL"))
				.andExpect(jsonPath("$.tiempoMinutos").value(15))
				.andExpect(jsonPath("$.ingredientes[*].nombre").value(contains("Garbanzos cocidos", "Tomate")))
				.andExpect(jsonPath("$.ingredientes[0].cantidad").value(400.0))
				.andExpect(jsonPath("$.pasos[*].numero").value(contains(1, 2, 3)))
				.andExpect(jsonPath("$.pasos[*].descripcion").value(contains("Primero", "Segundo", "Tercero")));
	}

	@Test
	void unaRecetaQueNoExisteDa404() throws Exception {
		mvc.perform(get("/api/recetas/{id}", Long.MAX_VALUE).with(jwt()))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.detail").value("La receta no existe"));
	}

	@Test
	void losParametrosNoValidosDan400() throws Exception {
		mvc.perform(get("/api/recetas").param("necesidad", "PALEO").with(jwt()))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("Necesidad alimentaria desconocida: PALEO"));
		mvc.perform(get("/api/recetas").param("dificultad", "MUY_FACIL").with(jwt()))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errores.dificultad").exists());
		mvc.perform(get("/api/recetas").param("tiempoMax", "0").with(jwt()))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errores.tiempoMax").exists());
	}

	@Test
	void laListaDeNecesidadesTieneLasCinco() throws Exception {
		mvc.perform(get("/api/necesidades").with(jwt()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[*].codigo").value(contains(
						"DIABETES", "CELIAQUIA", "SIN_LACTOSA", "VEGETARIANA", "VEGANA")));
	}

	private NecesidadAlimentaria necesidad(String codigo) {
		return necesidades.findByCodigo(codigo).orElseThrow();
	}

	private Long guardar(Receta receta) {
		Long id = recetas.save(receta).getId();
		creadas.add(id);
		return id;
	}
}
