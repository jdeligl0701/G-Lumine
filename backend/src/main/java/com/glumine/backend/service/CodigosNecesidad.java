package com.glumine.backend.service;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.glumine.backend.exception.NecesidadDesconocidaException;
import com.glumine.backend.model.NecesidadAlimentaria;
import com.glumine.backend.repository.NecesidadAlimentariaRepository;

/** Reads the ?necesidad=... filter of the searches, shared by recipes and foods. */
@Component
class CodigosNecesidad {

	private final NecesidadAlimentariaRepository necesidades;

	CodigosNecesidad(NecesidadAlimentariaRepository necesidades) {
		this.necesidades = necesidades;
	}

	/**
	 * Upper-cases the codes and fails if any does not exist, so a typo in the app is noticed.
	 * Accepts ?necesidad=A,B and ?necesidad=A&amp;necesidad=B.
	 */
	Set<String> comprobar(List<String> codigos) {
		if (codigos == null || codigos.isEmpty()) {
			return Set.of();
		}
		Set<String> pedidos = new LinkedHashSet<>();
		codigos.stream()
				.flatMap(c -> List.of(c.split(",")).stream())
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
