package com.glumine.backend.dto;

import java.math.BigDecimal;
import java.util.List;

import com.glumine.backend.model.Alimento;

/** Food in the list of results: name, brand, carbohydrates and labels. */
public record AlimentoResumenResponse(
		Long id,
		String nombre,
		String marca,
		String categoria,
		/** Carbohydrates per 100 g (or 100 ml): the value that matters most for insulin. */
		BigDecimal hidratos,
		boolean por100ml,
		List<NecesidadResponse> necesidades) {

	public static AlimentoResumenResponse de(Alimento alimento) {
		return new AlimentoResumenResponse(
				alimento.getId(),
				alimento.getNombre(),
				alimento.getMarca(),
				alimento.getCategoria(),
				alimento.getNutrientes().hidratos(),
				alimento.getNutrientes().por100ml(),
				alimento.getNecesidades().stream().map(NecesidadResponse::de).toList());
	}
}
