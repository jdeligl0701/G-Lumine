package com.glumine.backend.dto;

import com.glumine.backend.model.NecesidadAlimentaria;

/** Dietary need label. The app shows "nombre" as text, not only as a color (RF-07). */
public record NecesidadResponse(String codigo, String nombre) {

	public static NecesidadResponse de(NecesidadAlimentaria necesidad) {
		return new NecesidadResponse(necesidad.getCodigo(), necesidad.getNombre());
	}
}
