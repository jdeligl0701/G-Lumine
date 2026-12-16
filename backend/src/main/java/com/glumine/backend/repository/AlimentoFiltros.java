package com.glumine.backend.repository;

import java.util.Arrays;
import java.util.Collection;

import org.springframework.data.jpa.domain.Specification;

import com.glumine.backend.model.Alimento;
import com.glumine.backend.model.NecesidadAlimentaria;

import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;

/**
 * Filters of the food search (RF-08). The service joins them with AND.
 * A null or empty value means "do not filter by this".
 */
public final class AlimentoFiltros {

	private AlimentoFiltros() {
	}

	/**
	 * Every word of the text is in the name or the brand, ignoring capital letters.
	 * For example "leche lactosa" finds "Leche entera sin lactosa".
	 */
	public static Specification<Alimento> nombreOMarcaContienen(String texto) {
		if (texto == null || texto.isBlank()) {
			return null;
		}
		String[] palabras = texto.trim().split("\\s+");
		return (alimento, query, cb) -> cb.and(Arrays.stream(palabras)
				.map(palabra -> {
					String patron = RecetaFiltros.patron(palabra);
					return cb.or(
							cb.like(cb.lower(alimento.get("nombre")), patron, '\\'),
							cb.like(cb.lower(cb.coalesce(alimento.get("marca"), "")), patron, '\\'));
				})
				.toArray(Predicate[]::new));
	}

	/** The food has ALL these dietary needs. */
	public static Specification<Alimento> conTodasLasNecesidades(Collection<String> codigos) {
		if (codigos == null || codigos.isEmpty()) {
			return null;
		}
		return (alimento, query, cb) -> cb.and(codigos.stream()
				.map(codigo -> {
					Subquery<Long> sub = query.subquery(Long.class);
					Root<Alimento> otro = sub.from(Alimento.class);
					Join<Alimento, NecesidadAlimentaria> necesidad = otro.join("necesidades");
					sub.select(otro.get("id")).where(
							cb.equal(otro.get("id"), alimento.get("id")),
							cb.equal(necesidad.get("codigo"), codigo));
					return cb.exists(sub);
				})
				.toArray(Predicate[]::new));
	}
}
