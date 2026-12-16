package com.glumine.backend.dto;

import java.time.Instant;

/**
 * Answer to register and login. The app sends the token in every request
 * as the header "Authorization: Bearer &lt;token&gt;".
 */
public record AuthResponse(
		String token,
		Instant expiraEn,
		UsuarioResponse usuario) {
}
