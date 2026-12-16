package com.glumine.backend.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.glumine.backend.dto.UsuarioResponse;
import com.glumine.backend.service.UsuarioService;

/** Account of the logged-in user. Needs the header "Authorization: Bearer <token>". */
@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

	private final UsuarioService usuarioService;

	public UsuarioController(UsuarioService usuarioService) {
		this.usuarioService = usuarioService;
	}

	@GetMapping("/me")
	public UsuarioResponse yo(@AuthenticationPrincipal Jwt jwt) {
		return usuarioService.obtener(idDe(jwt));
	}

	/** Deletes the account and all its data (RF-11, RNF-01, CU-16). */
	@DeleteMapping("/me")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void eliminar(@AuthenticationPrincipal Jwt jwt) {
		usuarioService.eliminar(idDe(jwt));
	}

	/** The token subject is the user id (see JwtService). */
	private static Long idDe(Jwt jwt) {
		return Long.valueOf(jwt.getSubject());
	}
}
