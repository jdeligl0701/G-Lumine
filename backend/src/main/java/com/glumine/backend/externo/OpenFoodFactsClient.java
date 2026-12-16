package com.glumine.backend.externo;

import java.net.http.HttpClient;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Reads products from Open Food Facts (https://openfoodfacts.org), an open database of food products.
 * Only the text the user searches is sent; never personal data.
 * Every method may throw {@link RestClientException} if Open Food Facts does not answer in time or fails.
 */
@Component
@EnableConfigurationProperties(OpenFoodFactsProperties.class)
public class OpenFoodFactsClient {

	/** Anything that is not a letter, a number or a space: the search service would read it as an operator. */
	private static final Pattern NO_PERMITIDO = Pattern.compile("[^\\p{L}\\p{N} ]+");
	private static final Pattern ESPACIOS = Pattern.compile("\\s+");
	/** Tags not translated to Spanish keep their language prefix, for example "en:Specific products". */
	private static final Pattern SIN_TRADUCIR = Pattern.compile("^[a-z]{2}:.*");
	private static final int LONGITUD_MAXIMA_BUSQUEDA = 100;

	private final RestClient busqueda;
	private final RestClient productos;

	@Autowired
	public OpenFoodFactsClient(OpenFoodFactsProperties properties) {
		this(RestClient.builder().requestFactory(fabrica(properties)), properties);
	}

	/** For the tests, which pass a builder connected to a fake server. */
	OpenFoodFactsClient(RestClient.Builder builder, OpenFoodFactsProperties properties) {
		builder.defaultHeader(HttpHeaders.USER_AGENT, properties.userAgent());
		this.busqueda = builder.clone().baseUrl(properties.urlBusqueda()).build();
		this.productos = builder.clone().baseUrl(properties.urlProductos()).build();
	}

	private static JdkClientHttpRequestFactory fabrica(OpenFoodFactsProperties properties) {
		HttpClient http = HttpClient.newBuilder()
				.connectTimeout(properties.timeout())
				.followRedirects(HttpClient.Redirect.NORMAL)
				.build();
		JdkClientHttpRequestFactory fabrica = new JdkClientHttpRequestFactory(http);
		fabrica.setReadTimeout(properties.timeout());
		return fabrica;
	}

	/** Products sold in Spain whose name, brand or ingredients match the text, the most relevant first. */
	public List<ProductoOff> buscar(String texto, int cuantos) {
		String limpio = limpiar(texto);
		if (limpio.isEmpty()) {
			return List.of();
		}
		RespuestaBusqueda respuesta = busqueda.get()
				.uri(uri -> uri.path("/search")
						.queryParam("q", "{q}")
						.queryParam("langs", "es")
						.queryParam("page_size", cuantos)
						.queryParam("fields", ProductoOff.CAMPOS)
						.build(limpio + " countries:\"en:spain\""))
				.retrieve()
				.body(RespuestaBusqueda.class);
		return respuesta == null || respuesta.hits() == null ? List.of() : respuesta.hits();
	}

	/** The most specific category of the product in Spanish, for example "Panes sin gluten". */
	public Optional<String> categoriaEnEspanol(String codigo) {
		RespuestaProducto respuesta = productos.get()
				.uri(uri -> uri.path("/api/v2/product/{codigo}")
						.queryParam("fields", "categories_tags_es")
						.build(codigo))
				.retrieve()
				.body(RespuestaProducto.class);
		if (respuesta == null || respuesta.product() == null || respuesta.product().categorias() == null) {
			return Optional.empty();
		}
		List<String> traducidas = respuesta.product().categorias().stream()
				.filter(c -> c != null && !c.isBlank() && !SIN_TRADUCIR.matcher(c).matches())
				.toList();
		return traducidas.isEmpty()
				? Optional.empty()
				: Optional.of(recortar(traducidas.getLast().trim(), 100));
	}

	/** Leaves only letters, numbers and spaces, in lower case (so AND, OR and NOT are plain words). */
	public static String limpiar(String texto) {
		if (texto == null) {
			return "";
		}
		String limpio = ESPACIOS.matcher(NO_PERMITIDO.matcher(texto).replaceAll(" ")).replaceAll(" ")
				.trim().toLowerCase(Locale.ROOT);
		return recortar(limpio, LONGITUD_MAXIMA_BUSQUEDA).trim();
	}

	private static String recortar(String texto, int maximo) {
		return texto.length() <= maximo ? texto : texto.substring(0, maximo);
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	record RespuestaBusqueda(List<ProductoOff> hits) {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	record RespuestaProducto(ProductoCategorias product) {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	record ProductoCategorias(@JsonProperty("categories_tags_es") List<String> categorias) {
	}
}
