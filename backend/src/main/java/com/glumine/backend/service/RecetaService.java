package com.glumine.backend.service;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.glumine.backend.dto.NecesidadResponse;
import com.glumine.backend.dto.PaginaResponse;
import com.glumine.backend.dto.RecetaDetalleResponse;
import com.glumine.backend.dto.RecetaResumenResponse;
import com.glumine.backend.exception.NecesidadDesconocidaException;
import com.glumine.backend.exception.RecetaNoEncontradaException;
import com.glumine.backend.model.Dificultad;
import com.glumine.backend.model.NecesidadAlimentaria;
import com.glumine.backend.model.Receta;
import com.glumine.backend.repository.NecesidadAlimentariaRepository;
import com.glumine.backend.repository.RecetaFiltros;
import com.glumine.backend.repository.RecetaRepository;

/** Recipe catalog: search with filters (RF-08) and detail (RF-06). */
@Service
public class RecetaService {

	public static final int TAMANO_MAXIMO = 50;

	private final RecetaRepository recetas;
	private final NecesidadAlimentariaRepository necesidades;

	public RecetaService(RecetaRepository recetas, NecesidadAlimentariaRepository necesidades) {
		this.recetas = recetas;
		this.necesidades = necesidades;
	}

	/** Search criteria. Every field is optional; the ones given are combined with AND. */
	public record Busqueda(
			String texto,
			List<String> necesidades,
			String categoria,
			Dificultad dificultad,
			Integer tiempoMaximo,
			String ingrediente) {
	}

	@Transactional(readOnly = true)
	public PaginaResponse<RecetaResumenResponse> buscar(Busqueda busqueda, int pagina, int tamano) {
		Set<String> codigos = comprobarNecesidades(busqueda.necesidades());
		// The filters not used come as null and are left out
		Specification<Receta> filtro = Specification.allOf(Stream.of(
				RecetaFiltros.tituloContiene(busqueda.texto()),
				RecetaFiltros.conTodasLasNecesidades(codigos),
				RecetaFiltros.deCategoria(busqueda.categoria()),
				RecetaFiltros.deDificultad(busqueda.dificultad()),
				RecetaFiltros.tiempoMaximo(busqueda.tiempoMaximo()),
				RecetaFiltros.conIngrediente(busqueda.ingrediente()))
				.filter(Objects::nonNull)
				.toList());
		PageRequest peticion = PageRequest.of(
				Math.max(pagina, 0),
				Math.clamp(tamano, 1, TAMANO_MAXIMO),
				Sort.by("titulo").and(Sort.by("id")));
		return PaginaResponse.de(recetas.findAll(filtro, peticion), RecetaResumenResponse::de);
	}

	@Transactional(readOnly = true)
	public RecetaDetalleResponse obtener(Long id) {
		return recetas.findById(id)
				.map(RecetaDetalleResponse::de)
				.orElseThrow(RecetaNoEncontradaException::new);
	}

	@Transactional(readOnly = true)
	public List<NecesidadResponse> listarNecesidades() {
		return necesidades.findAllByOrderByIdAsc().stream().map(NecesidadResponse::de).toList();
	}

	/** Upper-cases the codes and fails if any does not exist, so a typo in the app is noticed. */
	private Set<String> comprobarNecesidades(List<String> codigos) {
		if (codigos == null || codigos.isEmpty()) {
			return Set.of();
		}
		Set<String> pedidos = new LinkedHashSet<>();
		codigos.stream()
				.flatMap(c -> List.of(c.split(",")).stream()) // Accepts ?necesidad=A,B and ?necesidad=A&necesidad=B
				.map(c -> c.trim().toUpperCase(Locale.ROOT))
				.filter(c -> !c.isEmpty())
				.forEach(pedidos::add);
		Set<String> existentes = new LinkedHashSet<>();
		necesidades.findByCodigoIn(pedidos).stream().map(NecesidadAlimentaria::getCodigo).forEach(existentes::add);
		Set<String> desconocidos = new LinkedHashSet<>(pedidos);
		desconocidos.removeAll(existentes);
		if (!desconocidos.isEmpty()) {
			throw new NecesidadDesconocidaException(desconocidos);
		}
		return pedidos;
	}
}
