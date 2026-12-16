package com.glumine.backend.service;

import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;

import com.glumine.backend.dto.AlimentoDetalleResponse;
import com.glumine.backend.dto.AlimentoResumenResponse;
import com.glumine.backend.dto.PaginaResponse;
import com.glumine.backend.exception.AlimentoNoEncontradoException;
import com.glumine.backend.exception.FuenteExternaNoDisponibleException;
import com.glumine.backend.externo.OpenFoodFactsClient;
import com.glumine.backend.externo.ProductoOff;
import com.glumine.backend.model.Alimento;
import com.glumine.backend.model.NecesidadAlimentaria;
import com.glumine.backend.repository.AlimentoFiltros;
import com.glumine.backend.repository.AlimentoRepository;
import com.glumine.backend.repository.NecesidadAlimentariaRepository;

/**
 * Food search (RF-05, RF-07, RF-08, CU-12, CU-14).
 *
 * <p>When the user searches a text, the products of Open Food Facts that match it are copied to the
 * "alimento" table first, and then the search is made in the database with the filters. So:
 * <ul>
 * <li>the same text is not asked again to Open Food Facts for some hours ({@link #VIGENCIA_BUSQUEDA});</li>
 * <li>if Open Food Facts does not answer, the foods already saved are still found;</li>
 * <li>the filters and the pages work the same as in the recipes.</li>
 * </ul>
 * Calls to Open Food Facts are made outside the database transactions, so a slow answer
 * does not keep a database connection busy.
 */
@Service
public class AlimentoService {

	private static final Logger log = LoggerFactory.getLogger(AlimentoService.class);

	public static final int TAMANO_MAXIMO = 50;
	/** Products asked to Open Food Facts for each new search. */
	static final int PRODUCTOS_POR_BUSQUEDA = 24;
	static final Duration VIGENCIA_BUSQUEDA = Duration.ofHours(12);
	private static final int MAXIMO_BUSQUEDAS_RECORDADAS = 1000;

	private final AlimentoRepository alimentos;
	private final NecesidadAlimentariaRepository necesidades;
	private final CodigosNecesidad codigosNecesidad;
	private final OpenFoodFactsClient openFoodFacts;
	private final TransactionTemplate transaccion;
	private final TransactionTemplate lectura;

	/** Texts already asked to Open Food Facts, and when. */
	private final Map<String, Instant> busquedasRecientes = new ConcurrentHashMap<>();
	/** Products whose category has already been asked, so it is not asked again if it does not have one. */
	private final Set<String> categoriasPedidas = ConcurrentHashMap.newKeySet();

	public AlimentoService(AlimentoRepository alimentos, NecesidadAlimentariaRepository necesidades,
			CodigosNecesidad codigosNecesidad, OpenFoodFactsClient openFoodFacts,
			PlatformTransactionManager transacciones) {
		this.alimentos = alimentos;
		this.necesidades = necesidades;
		this.codigosNecesidad = codigosNecesidad;
		this.openFoodFacts = openFoodFacts;
		this.transaccion = new TransactionTemplate(transacciones);
		this.lectura = new TransactionTemplate(transacciones);
		this.lectura.setReadOnly(true);
	}

	/** Search criteria. Both are optional; together they are combined with AND. */
	public record Busqueda(String texto, List<String> necesidades) {
	}

	public PaginaResponse<AlimentoResumenResponse> buscar(Busqueda busqueda, int pagina, int tamano) {
		Set<String> codigos = codigosNecesidad.comprobar(busqueda.necesidades());
		// Open Food Facts is only asked for the first page: the next pages read what was saved then
		boolean openFoodFactsFallo = pagina <= 0 && !importar(busqueda.texto());

		Specification<Alimento> filtro = Specification.allOf(Stream.of(
				AlimentoFiltros.nombreOMarcaContienen(OpenFoodFactsClient.limpiar(busqueda.texto())),
				AlimentoFiltros.conTodasLasNecesidades(codigos))
				.filter(Objects::nonNull)
				.toList());
		PageRequest peticion = PageRequest.of(
				Math.max(pagina, 0),
				Math.clamp(tamano, 1, TAMANO_MAXIMO),
				Sort.by("nombre").and(Sort.by("id")));
		PaginaResponse<AlimentoResumenResponse> resultado = lectura.execute(estado ->
				PaginaResponse.de(alimentos.findAll(filtro, peticion), AlimentoResumenResponse::de));

		if (openFoodFactsFallo && resultado.totalElementos() == 0) {
			// "No results" would not be true: we just could not ask
			throw new FuenteExternaNoDisponibleException();
		}
		return resultado;
	}

	/** The food card. The first time it is opened, the category in Spanish is asked to Open Food Facts. */
	public AlimentoDetalleResponse obtener(Long id) {
		AlimentoDetalleResponse detalle = lectura.execute(estado -> alimentos.findById(id)
				.map(AlimentoDetalleResponse::de)
				.orElseThrow(AlimentoNoEncontradoException::new));
		if (detalle.categoria() != null || detalle.codigoOff() == null) {
			return detalle;
		}
		return pedirCategoria(detalle.codigoOff())
				.map(categoria -> {
					transaccion.executeWithoutResult(estado ->
							alimentos.findById(id).ifPresent(a -> a.setCategoria(categoria)));
					return detalle.conCategoria(categoria);
				})
				.orElse(detalle);
	}

	/**
	 * Copies to the database the products of Open Food Facts that match the text.
	 *
	 * @return false if Open Food Facts could not be asked
	 */
	private boolean importar(String texto) {
		String clave = OpenFoodFactsClient.limpiar(texto);
		if (clave.isEmpty()) {
			return true;
		}
		Instant ultimaVez = busquedasRecientes.get(clave);
		if (ultimaVez != null && ultimaVez.isAfter(Instant.now().minus(VIGENCIA_BUSQUEDA))) {
			return true;
		}

		List<ProductoOff> productos;
		try {
			productos = openFoodFacts.buscar(clave, PRODUCTOS_POR_BUSQUEDA);
		} catch (RestClientException e) {
			log.warn("Open Food Facts no ha respondido a la búsqueda: {}", e.getMessage());
			return false;
		}

		try {
			transaccion.executeWithoutResult(estado -> guardar(productos));
		} catch (DataIntegrityViolationException e) {
			// Another search saved the same product at the same moment: it is already in the table
			log.info("Un producto ya se había guardado en otra búsqueda: {}", e.getMostSpecificCause().getMessage());
		}

		if (busquedasRecientes.size() >= MAXIMO_BUSQUEDAS_RECORDADAS) {
			busquedasRecientes.clear();
		}
		busquedasRecientes.put(clave, Instant.now());
		return true;
	}

	/** Creates the products that are new and updates the ones already saved. */
	private void guardar(List<ProductoOff> productos) {
		Map<String, ProductoOff> porCodigo = productos.stream()
				.filter(ConversorProductoOff::sePuedeGuardar)
				.collect(Collectors.toMap(ProductoOff::code, Function.identity(), (a, b) -> a, LinkedHashMap::new));
		if (porCodigo.isEmpty()) {
			return;
		}
		Map<String, NecesidadAlimentaria> necesidadPorCodigo = necesidades.findAll().stream()
				.collect(Collectors.toMap(NecesidadAlimentaria::getCodigo, Function.identity()));
		Map<String, Alimento> guardados = alimentos.findByCodigoOffIn(porCodigo.keySet()).stream()
				.collect(Collectors.toMap(Alimento::getCodigoOff, Function.identity()));

		List<Alimento> aGuardar = porCodigo.values().stream()
				.map(producto -> {
					String nombre = ConversorProductoOff.nombre(producto);
					Alimento alimento = guardados.getOrDefault(producto.code(),
							new Alimento(producto.code(), nombre, Alimento.FUENTE_OPEN_FOOD_FACTS));
					alimento.actualizar(
							nombre,
							ConversorProductoOff.marca(producto),
							ConversorProductoOff.ingredientes(producto),
							ConversorProductoOff.nutrientes(producto),
							ConversorProductoOff.necesidades(producto).stream()
									.map(necesidadPorCodigo::get)
									.filter(Objects::nonNull)
									.toList());
					return alimento;
				})
				.toList();
		alimentos.saveAll(aGuardar);
	}

	private Optional<String> pedirCategoria(String codigo) {
		if (!categoriasPedidas.add(codigo)) {
			return Optional.empty();
		}
		try {
			return openFoodFacts.categoriaEnEspanol(codigo);
		} catch (HttpClientErrorException.NotFound e) {
			return Optional.empty(); // The product no longer exists in Open Food Facts
		} catch (RestClientException e) {
			log.warn("Open Food Facts no ha dado la categoría de {}: {}", codigo, e.getMessage());
			categoriasPedidas.remove(codigo); // Try again next time
			return Optional.empty();
		}
	}
}
