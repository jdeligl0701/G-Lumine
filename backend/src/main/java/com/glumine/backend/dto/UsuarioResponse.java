package com.glumine.backend.dto;

import java.time.Instant;

import com.glumine.backend.model.UnidadGlucosa;
import com.glumine.backend.model.Usuario;

/** User data sent to the app. Never includes the password hash. */
public record UsuarioResponse(
		Long id,
		String email,
		String nombre,
		UnidadGlucosa unidadGlucosa,
		Instant consentimientoEn,
		Instant avisoAceptadoEn,
		Instant creadoEn) {

	public static UsuarioResponse de(Usuario usuario) {
		return new UsuarioResponse(
				usuario.getId(),
				usuario.getEmail(),
				usuario.getNombre(),
				usuario.getUnidadGlucosa(),
				usuario.getConsentimientoEn(),
				usuario.getAvisoAceptadoEn(),
				usuario.getCreadoEn());
	}
}
