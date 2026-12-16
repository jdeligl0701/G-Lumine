package com.glumine.backend.dto;

import java.util.List;
import java.util.function.Function;

import org.springframework.data.domain.Page;

/**
 * One page of results. "pagina" starts at 0.
 * When "totalElementos" is 0, the app tells the user there are no results (RF-08).
 */
public record PaginaResponse<T>(
		List<T> contenido,
		int pagina,
		int tamano,
		long totalElementos,
		int totalPaginas) {

	public static <E, T> PaginaResponse<T> de(Page<E> page, Function<E, T> convertir) {
		return new PaginaResponse<>(
				page.getContent().stream().map(convertir).toList(),
				page.getNumber(),
				page.getSize(),
				page.getTotalElements(),
				page.getTotalPages());
	}
}
