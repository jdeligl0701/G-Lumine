package com.glumine.backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Body of POST /api/auth/register. */
public record RegistroRequest(
		@NotBlank(message = "El correo es obligatorio")
		@Email(message = "El correo no es válido")
		@Size(max = 255, message = "El correo no puede tener más de 255 caracteres")
		String email,

		// BCrypt only uses the first 72 bytes of a password
		@NotBlank(message = "La contraseña es obligatoria")
		@Size(min = 8, max = 72, message = "La contraseña debe tener entre 8 y 72 caracteres")
		String password,

		@NotBlank(message = "El nombre es obligatorio")
		@Size(max = 100, message = "El nombre no puede tener más de 100 caracteres")
		String nombre) {
}
