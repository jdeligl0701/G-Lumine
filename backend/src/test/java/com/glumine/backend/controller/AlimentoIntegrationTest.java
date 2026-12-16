package com.glumine.backend.controller;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.ResourceAccessException;

import com.glumine.backend.externo.OpenFoodFactsClient;
import com.glumine.backend.externo.ProductoOff;
import com.glumine.backend.model.Alimento;
import com.glumine.backend.repository.AlimentoRepository;

/**
 * Food search against the local PostgreSQL database (RF-05, RF-07, RF-08).
 * Open Food Facts is replaced by a fake, so the tests do not need Internet.
 * Each test uses its own random word, and deletes its foods at the end.
 */
@SpringBootTest
@AutoConfigureMockMvc
class AlimentoIntegrationTest {

	@Autowired
	MockMvc mvc;

	@Autowired
	AlimentoRepository alimentos;

	@MockitoBean
	OpenFoodFactsClient openFoodFacts;

	/** Random word (only letters) that appears in the names of the products of this test. */
	String palabra;
	/** Random first digits of the barcodes of this test. */
	String prefijoCodigo;

	@BeforeEach
	void preparar() {
		ThreadLocalRandom azar = ThreadLocalRandom.current();
		palabra = "zz" + azar.ints(8, 'a', 'z' + 1)
				.collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append);
		prefijoCodigo = "99" + azar.nextLong(10_000_000L, 99_999_999L);
	}

	@AfterEach
	void borrar() {
		alimentos.deleteAll(alimentos.findAll().stream()
				.filter(a -> a.getCodigoOff() != null && a.getCodigoOff().startsWith(prefijoCodigo))
				.toList());
	}

	ProductoOff producto(String finCodigo, String nombre, List<String> etiquetas) {
		return new ProductoOff(prefijoCodigo + finCodigo, nombre + " " + palabra, null, List.of("xx:Marca"),
				List.of(), etiquetas, List.of(), null, "Ingredientes de " + nombre, null,
				Map.of("carbohydrates_100g", 45.5, "sugars_100g", 3.2, "energy-kcal_100g", 250));
	}

	void openFoodFactsDevuelve(ProductoOff... productos) {
		when(openFoodFacts.buscar(eq(palabra), anyInt())).thenReturn(List.of(productos));
	}

	@Test
	void sinTokenNoSePuedeConsultar() throws Exception {
		mvc.perform(get("/api/alimentos").param("q", palabra)).andExpect(status().isUnauthorized());
		verify(openFoodFacts, never()).buscar(anyString(), anyInt());
	}

	@Test
	void buscarGuardaLosProductosDeOpenFoodFactsConSusEtiquetas() throws Exception {
		openFoodFactsDevuelve(
				producto("01", "Pan sin gluten", List.of("en:no-gluten")),
				producto("02", "Leche sin lactosa", List.of("en:no-lactose")),
				producto("03", "Arroz", List.of()));

		mvc.perform(get("/api/alimentos").param("q", palabra.toUpperCase()).with(jwt()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElementos").value(3))
				.andExpect(jsonPath("$.contenido[*].nombre").value(contains(
						"Arroz " + palabra, "Leche sin lactosa " + palabra, "Pan sin gluten " + palabra)))
				.andExpect(jsonPath("$.contenido[0].marca").value("Marca"))
				.andExpect(jsonPath("$.contenido[0].hidratos").value(45.5))
				.andExpect(jsonPath("$.contenido[0].necesidades", hasSize(0)))
				.andExpect(jsonPath("$.contenido[2].necesidades[0].codigo").value("CELIAQUIA"))
				.andExpect(jsonPath("$.contenido[2].necesidades[0].nombre").value("Sin gluten (celiaquía)"));
	}

	@Test
	void lasNecesidadesSeCombinanConElTexto() throws Exception {
		ProductoOff pan = producto("01", "Pan", List.of("en:no-gluten", "en:vegan"));
		ProductoOff galletas = producto("02", "Galletas", List.of("en:no-gluten"));
		openFoodFactsDevuelve(pan, galletas);

		mvc.perform(get("/api/alimentos").param("q", palabra).param("necesidad", "CELIAQUIA").with(jwt()))
				.andExpect(jsonPath("$.contenido[*].nombre").value(containsInAnyOrder(
						"Pan " + palabra, "Galletas " + palabra)));
		mvc.perform(get("/api/alimentos").param("q", palabra).param("necesidad", "celiaquia,VEGANA").with(jwt()))
				.andExpect(jsonPath("$.contenido[*].nombre").value(contains("Pan " + palabra)));
		mvc.perform(get("/api/alimentos").param("q", palabra).param("necesidad", "SIN_LACTOSA").with(jwt()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElementos").value(0));
	}

	@Test
	void laMismaBusquedaNoSePreguntaDosVecesAOpenFoodFacts() throws Exception {
		openFoodFactsDevuelve(producto("01", "Pan", List.of()));

		mvc.perform(get("/api/alimentos").param("q", palabra).with(jwt())).andExpect(status().isOk());
		mvc.perform(get("/api/alimentos").param("q", " " + palabra.toUpperCase() + "!").with(jwt()))
				.andExpect(jsonPath("$.totalElementos").value(1));
		mvc.perform(get("/api/alimentos").param("q", palabra).param("pagina", "1").with(jwt()))
				.andExpect(status().isOk());

		verify(openFoodFacts, times(1)).buscar(anyString(), anyInt());
	}

	@Test
	void unProductoYaGuardadoSeActualizaSinDuplicarlo() throws Exception {
		when(openFoodFacts.buscar(eq(palabra), anyInt()))
				.thenReturn(List.of(producto("01", "Pan", List.of())));
		mvc.perform(get("/api/alimentos").param("q", palabra).with(jwt())).andExpect(status().isOk());

		// Another search brings the same product, now gluten-free
		String otraPalabra = palabra + "x";
		when(openFoodFacts.buscar(eq(otraPalabra), anyInt()))
				.thenReturn(List.of(producto("01", "Pan " + otraPalabra, List.of("en:no-gluten"))));
		mvc.perform(get("/api/alimentos").param("q", otraPalabra).with(jwt()))
				.andExpect(jsonPath("$.totalElementos").value(1))
				.andExpect(jsonPath("$.contenido[0].necesidades[0].codigo").value("CELIAQUIA"));

		mvc.perform(get("/api/alimentos").param("q", palabra).with(jwt()))
				.andExpect(jsonPath("$.totalElementos").value(1));
	}

	@Test
	void siOpenFoodFactsFallaSeUsanLosAlimentosGuardados() throws Exception {
		Alimento guardado = new Alimento(prefijoCodigo + "01", "Lentejas " + palabra, Alimento.FUENTE_OPEN_FOOD_FACTS);
		alimentos.save(guardado);
		when(openFoodFacts.buscar(anyString(), anyInt())).thenThrow(new ResourceAccessException("Timeout"));

		mvc.perform(get("/api/alimentos").param("q", "lentejas " + palabra).with(jwt()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.contenido[*].nombre").value(contains("Lentejas " + palabra)));
	}

	@Test
	void siOpenFoodFactsFallaYNoHayNadaGuardadoSeAvisa() throws Exception {
		when(openFoodFacts.buscar(anyString(), anyInt())).thenThrow(new ResourceAccessException("Timeout"));

		mvc.perform(get("/api/alimentos").param("q", palabra).with(jwt()))
				.andExpect(status().isServiceUnavailable())
				.andExpect(jsonPath("$.detail").value(
						"No se ha podido consultar Open Food Facts. Inténtalo de nuevo en unos minutos."));
	}

	@Test
	void laFichaTieneLosNutrientesLaFuenteYLaCategoriaEnEspanol() throws Exception {
		openFoodFactsDevuelve(producto("01", "Pan", List.of("en:no-gluten")));
		mvc.perform(get("/api/alimentos").param("q", palabra).with(jwt())).andExpect(status().isOk());
		Long id = alimentos.findByCodigoOffIn(List.of(prefijoCodigo + "01")).getFirst().getId();
		when(openFoodFacts.categoriaEnEspanol(prefijoCodigo + "01")).thenReturn(Optional.of("Panes sin gluten"));

		mvc.perform(get("/api/alimentos/{id}", id).with(jwt()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.nombre").value("Pan " + palabra))
				.andExpect(jsonPath("$.categoria").value("Panes sin gluten"))
				.andExpect(jsonPath("$.ingredientes").value("Ingredientes de Pan"))
				.andExpect(jsonPath("$.nutrientes.hidratos").value(45.5))
				.andExpect(jsonPath("$.nutrientes.azucares").value(3.2))
				.andExpect(jsonPath("$.nutrientes.kcal").value(250))
				.andExpect(jsonPath("$.nutrientes.grasas").doesNotExist())
				.andExpect(jsonPath("$.nutrientes.por100ml").value(false))
				.andExpect(jsonPath("$.necesidades[0].codigo").value("CELIAQUIA"))
				.andExpect(jsonPath("$.fuente").value("Open Food Facts"))
				.andExpect(jsonPath("$.urlFuente").value(endsWith("/producto/" + prefijoCodigo + "01")))
				.andExpect(jsonPath("$.actualizadoEn").exists());

		// The category is saved: it is not asked again
		mvc.perform(get("/api/alimentos/{id}", id).with(jwt()))
				.andExpect(jsonPath("$.categoria").value("Panes sin gluten"));
		verify(openFoodFacts, times(1)).categoriaEnEspanol(anyString());
	}

	@Test
	void unAlimentoQueNoExisteDa404() throws Exception {
		mvc.perform(get("/api/alimentos/{id}", Long.MAX_VALUE).with(jwt()))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.detail").value("El alimento no existe"));
	}

	@Test
	void unaNecesidadQueNoExisteDa400() throws Exception {
		mvc.perform(get("/api/alimentos").param("necesidad", "PALEO").with(jwt()))
				.andExpect(status().isBadRequest());
		verify(openFoodFacts, never()).buscar(anyString(), anyInt());
	}
}
