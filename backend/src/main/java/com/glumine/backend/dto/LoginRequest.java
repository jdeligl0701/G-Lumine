package com.glumine.backend.dto;

import jakarta.validation.constraints.NotBlank;

/** Body of POST /api/auth/login. */
public record LoginRequest(
		@NotBlank(message = "El correo es obligatorio")
		String email,

		@NotBlank(message = "La contraseña es obligatoria")
		String password) {
}
