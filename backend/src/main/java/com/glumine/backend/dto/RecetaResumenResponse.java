package com.glumine.backend.dto;

import java.util.List;

import com.glumine.backend.model.Dificultad;
import com.glumine.backend.model.Receta;

/** Recipe in the list of results: enough to show a card, without ingredients or steps. */
public record RecetaResumenResponse(
		Long id,
		String titulo,
		String categoria,
		Dificultad dificultad,
		Integer tiempoMinutos,
		Integer raciones,
		String imagenUrl,
		List<NecesidadResponse> necesidades) {

	public static RecetaResumenResponse de(Receta receta) {
		return new RecetaResumenResponse(
				receta.getId(),
				receta.getTitulo(),
				receta.getCategoria(),
				receta.getDificultad(),
				receta.getTiempoMinutos(),
				receta.getRaciones(),
				receta.getImagenUrl(),
				receta.getNecesidades().stream().map(NecesidadResponse::de).toList());
	}
}
