package com.glumine.backend.dto;

import java.math.BigDecimal;
import java.util.List;

import com.glumine.backend.model.Dificultad;
import com.glumine.backend.model.Receta;

/** Full recipe: ingredients, steps in order, difficulty and time (RF-06). */
public record RecetaDetalleResponse(
		Long id,
		String titulo,
		String descripcion,
		String categoria,
		Dificultad dificultad,
		Integer tiempoMinutos,
		Integer raciones,
		String imagenUrl,
		List<NecesidadResponse> necesidades,
		List<Ingrediente> ingredientes,
		List<Paso> pasos) {

	public record Ingrediente(String nombre, BigDecimal cantidad, String unidad) {
	}

	public record Paso(Integer numero, String descripcion) {
	}

	public static RecetaDetalleResponse de(Receta receta) {
		return new RecetaDetalleResponse(
				receta.getId(),
				receta.getTitulo(),
				receta.getDescripcion(),
				receta.getCategoria(),
				receta.getDificultad(),
				receta.getTiempoMinutos(),
				receta.getRaciones(),
				receta.getImagenUrl(),
				receta.getNecesidades().stream().map(NecesidadResponse::de).toList(),
				receta.getIngredientes().stream()
						.map(i -> new Ingrediente(i.getNombre(), i.getCantidad(), i.getUnidad()))
						.toList(),
				receta.getPasos().stream()
						.map(p -> new Paso(p.getNumero(), p.getDescripcion()))
						.toList());
	}
}
