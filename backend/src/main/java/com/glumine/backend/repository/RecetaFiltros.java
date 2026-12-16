package com.glumine.backend.repository;

import java.util.Collection;
import java.util.Locale;

import org.springframework.data.jpa.domain.Specification;

import com.glumine.backend.model.Dificultad;
import com.glumine.backend.model.IngredienteReceta;
import com.glumine.backend.model.NecesidadAlimentaria;
import com.glumine.backend.model.Receta;

import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;

/**
 * Filters of the recipe search (RF-08). Each method returns one condition;
 * the service joins them with AND, so a recipe must meet all of them.
 * A null or empty value means "do not filter by this".
 */
public final class RecetaFiltros {

	private RecetaFiltros() {
	}

	/** The title contains the text, ignoring capital letters. */
	public static Specification<Receta> tituloContiene(String texto) {
		if (texto == null || texto.isBlank()) {
			return null;
		}
		return (receta, query, cb) -> cb.like(cb.lower(receta.get("titulo")), patron(texto), '\\');
	}

	/** The recipe has ALL these dietary needs (for example, vegan AND gluten-free). */
	public static Specification<Receta> conTodasLasNecesidades(Collection<String> codigos) {
		if (codigos == null || codigos.isEmpty()) {
			return null;
		}
		return (receta, query, cb) -> cb.and(codigos.stream()
				.map(codigo -> {
					// EXISTS (a label of this recipe with this code)
					Subquery<Long> sub = query.subquery(Long.class);
					Root<Receta> otra = sub.from(Receta.class);
					Join<Receta, NecesidadAlimentaria> necesidad = otra.join("necesidades");
					sub.select(otra.get("id")).where(
							cb.equal(otra.get("id"), receta.get("id")),
							cb.equal(necesidad.get("codigo"), codigo));
					return cb.exists(sub);
				})
				.toArray(Predicate[]::new));
	}

	public static Specification<Receta> deCategoria(String categoria) {
		if (categoria == null || categoria.isBlank()) {
			return null;
		}
		return (receta, query, cb) -> cb.equal(cb.lower(receta.get("categoria")),
				categoria.trim().toLowerCase(Locale.ROOT));
	}

	public static Specification<Receta> deDificultad(Dificultad dificultad) {
		if (dificultad == null) {
			return null;
		}
		return (receta, query, cb) -> cb.equal(receta.get("dificultad"), dificultad);
	}

	public static Specification<Receta> tiempoMaximo(Integer minutos) {
		if (minutos == null) {
			return null;
		}
		return (receta, query, cb) -> cb.lessThanOrEqualTo(receta.get("tiempoMinutos"), minutos);
	}

	/** Some ingredient of the recipe contains the text, for example "garbanzo". */
	public static Specification<Receta> conIngrediente(String texto) {
		if (texto == null || texto.isBlank()) {
			return null;
		}
		return (receta, query, cb) -> {
			Subquery<Long> sub = query.subquery(Long.class);
			Root<IngredienteReceta> ingrediente = sub.from(IngredienteReceta.class);
			sub.select(ingrediente.get("id")).where(
					cb.equal(ingrediente.get("receta"), receta),
					cb.like(cb.lower(ingrediente.get("nombre")), patron(texto), '\\'));
			return cb.exists(sub);
		};
	}

	/** "%texto%" in lower case, escaping % and _ so the user cannot write wildcards. */
	private static String patron(String texto) {
		String limpio = texto.trim().toLowerCase(Locale.ROOT)
				.replace("\\", "\\\\")
				.replace("%", "\\%")
				.replace("_", "\\_");
		return "%" + limpio + "%";
	}
}
