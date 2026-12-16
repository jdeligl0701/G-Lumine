package com.glumine.backend.dto;

import java.time.Instant;
import java.util.List;

import com.glumine.backend.model.Alimento;
import com.glumine.backend.model.Alimento.Nutrientes;

/** Full food card (RF-05): name, category, ingredients, nutritional values and source. */
public record AlimentoDetalleResponse(
		Long id,
		String codigoOff,
		String nombre,
		String marca,
		String categoria,
		String ingredientes,
		Nutrientes nutrientes,
		List<NecesidadResponse> necesidades,
		String fuente,
		/** Page of the product in Open Food Facts, to see the original data. */
		String urlFuente,
		Instant actualizadoEn) {

	public static AlimentoDetalleResponse de(Alimento alimento) {
		String codigo = alimento.getCodigoOff();
		return new AlimentoDetalleResponse(
				alimento.getId(),
				codigo,
				alimento.getNombre(),
				alimento.getMarca(),
				alimento.getCategoria(),
				alimento.getIngredientes(),
				alimento.getNutrientes(),
				alimento.getNecesidades().stream().map(NecesidadResponse::de).toList(),
				alimento.getFuente(),
				codigo == null ? null : "https://es.openfoodfacts.org/producto/" + codigo,
				alimento.getActualizadoEn());
	}

	public AlimentoDetalleResponse conCategoria(String nuevaCategoria) {
		return new AlimentoDetalleResponse(id, codigoOff, nombre, marca, nuevaCategoria, ingredientes, nutrientes,
				necesidades, fuente, urlFuente, actualizadoEn);
	}
}
