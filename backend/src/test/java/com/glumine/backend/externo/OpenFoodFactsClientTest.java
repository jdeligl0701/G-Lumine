package com.glumine.backend.externo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.hamcrest.Matchers.startsWith;

import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** The client against a fake server: no real calls to Open Food Facts. */
class OpenFoodFactsClientTest {

	static final OpenFoodFactsProperties PROPIEDADES = new OpenFoodFactsProperties(
			"https://busqueda.test", "https://productos.test", "G-Lumine/test", Duration.ofSeconds(1));

	/** Shortened copy of a real answer of search.openfoodfacts.org. */
	static final String BUSQUEDA = """
			{"hits":[
			 {"code":"8410297115448","brands":["xx:CORPORACION ALIMENTARIA PEÑASANTA.S.A."],
			  "categories":["en:dairies","en:milks","en:lactose-free-milk"],
			  "labels":["en:green-dot","en:no-lactose"],
			  "ingredients_analysis_tags":["en:palm-oil-content-unknown","en:vegan-status-unknown"],
			  "nutriments":{"energy-kcal_100g":63.0,"carbohydrates_100g":4.6,"sugars_100g":4.6,"fat_100g":3.6,
			    "proteins_100g":3.1,"salt_100g":0.1},
			  "nutrition_data_per":"100ml",
			  "product_name":"Asturiana leche sin lactosa entera","product_name_es":"Leche entera sin lactosa",
			  "ingredients_text_es":"Leche entera sin lactosa.","_score":12.0},
			 {"code":"8411585573018","brands":"xx:Covap","product_name":"Leche semidesnatada sin lactosa"}
			],"page":1,"page_size":2,"count":401}
			""";

	MockRestServiceServer servidor;
	OpenFoodFactsClient cliente;

	@BeforeEach
	void crear() {
		RestClient.Builder builder = RestClient.builder();
		servidor = MockRestServiceServer.bindTo(builder).build();
		cliente = new OpenFoodFactsClient(builder, PROPIEDADES);
	}

	@Test
	void buscaProductosDeEspanaYLeeSusDatos() {
		servidor.expect(requestTo(startsWith("https://busqueda.test/search?")))
				.andExpect(method(HttpMethod.GET))
				.andExpect(header("User-Agent", "G-Lumine/test"))
				.andExpect(queryParam("q", "leche%20sin%20lactosa%20countries%3A%22en%3Aspain%22"))
				.andExpect(queryParam("page_size", "10"))
				.andRespond(withSuccess(BUSQUEDA, MediaType.APPLICATION_JSON));

		List<ProductoOff> productos = cliente.buscar("Leche sin lactosa", 10);

		servidor.verify();
		assertThat(productos).hasSize(2);
		ProductoOff leche = productos.getFirst();
		assertThat(leche.code()).isEqualTo("8410297115448");
		assertThat(leche.nombreEs()).isEqualTo("Leche entera sin lactosa");
		assertThat(leche.brands()).containsExactly("xx:CORPORACION ALIMENTARIA PEÑASANTA.S.A.");
		assertThat(leche.labels()).contains("en:no-lactose");
		assertThat(leche.nutrientesPor()).isEqualTo("100ml");
		assertThat(leche.nutriments()).containsKey("carbohydrates_100g");
		// A single brand instead of a list is also read, and missing fields become empty lists
		ProductoOff otra = productos.get(1);
		assertThat(otra.brands()).containsExactly("xx:Covap");
		assertThat(otra.labels()).isEmpty();
		assertThat(otra.nutriments()).isEmpty();
	}

	@Test
	void losSimbolosNoLleganAlBuscadorComoOperadores() {
		servidor.expect(queryParam("q", "pan%20and%20gluten%20countries%3A%22en%3Aspain%22"))
				.andRespond(withSuccess("{\"hits\":[]}", MediaType.APPLICATION_JSON));

		assertThat(cliente.buscar("  pan AND \"gluten:*  ", 5)).isEmpty();
		servidor.verify();
	}

	@Test
	void unTextoSinLetrasNoSeBusca() {
		assertThat(cliente.buscar(" ¿*? ", 5)).isEmpty();
		servidor.verify(); // No request was made
	}

	@Test
	void unErrorDeOpenFoodFactsSeAvisa() {
		servidor.expect(requestTo(startsWith("https://busqueda.test/search?"))).andRespond(withServerError());

		assertThatThrownBy(() -> cliente.buscar("pan", 5)).isInstanceOf(RestClientException.class);
	}

	@Test
	void laCategoriaEsLaMasConcretaTraducidaAlEspanol() {
		servidor.expect(requestTo("https://productos.test/api/v2/product/8435048212023?fields=categories_tags_es"))
				.andRespond(withSuccess("""
						{"code":"8435048212023","product":{"categories_tags_es":["Alimentos de origen vegetal",
						"en:Specific products","Panes","Panes sin gluten","en:Untranslated"]},"status":1}
						""", MediaType.APPLICATION_JSON));

		assertThat(cliente.categoriaEnEspanol("8435048212023")).contains("Panes sin gluten");
	}

	@Test
	void sinCategoriasTraducidasNoHayCategoria() {
		servidor.expect(requestTo(startsWith("https://productos.test/api/v2/product/123")))
				.andRespond(withSuccess("{\"product\":{\"categories_tags_es\":[\"en:Specific products\"]}}",
						MediaType.APPLICATION_JSON));

		assertThat(cliente.categoriaEnEspanol("123")).isEmpty();
	}

	@Test
	void limpiarDejaSoloLetrasNumerosYEspacios() {
		assertThat(OpenFoodFactsClient.limpiar("  Pan   de MOLDE (integral) 100%  ")).isEqualTo("pan de molde integral 100");
		assertThat(OpenFoodFactsClient.limpiar("Café con leche")).isEqualTo("café con leche");
		assertThat(OpenFoodFactsClient.limpiar(null)).isEmpty();
	}
}
