package com.glumine.backend.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.glumine.backend.dto.AuthResponse;
import com.glumine.backend.dto.LoginRequest;
import com.glumine.backend.dto.RegistroRequest;
import com.glumine.backend.service.AuthService;

import jakarta.validation.Valid;

/**
 * Public endpoints to create an account and log in (RF-11, CU-01, CU-02).
 * Logging out (CU-18) is done in the app by deleting the saved token.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

	private final AuthService authService;

	public AuthController(AuthService authService) {
		this.authService = authService;
	}

	@PostMapping("/register")
	@ResponseStatus(HttpStatus.CREATED)
	public AuthResponse registrar(@Valid @RequestBody RegistroRequest request) {
		return authService.registrar(request);
	}

	@PostMapping("/login")
	public AuthResponse iniciarSesion(@Valid @RequestBody LoginRequest request) {
		return authService.iniciarSesion(request);
	}
}
