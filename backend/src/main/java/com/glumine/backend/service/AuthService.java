package com.glumine.backend.service;

import java.util.Locale;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.glumine.backend.dto.AuthResponse;
import com.glumine.backend.dto.LoginRequest;
import com.glumine.backend.dto.RegistroRequest;
import com.glumine.backend.dto.UsuarioResponse;
import com.glumine.backend.exception.CredencialesIncorrectasException;
import com.glumine.backend.exception.EmailYaRegistradoException;
import com.glumine.backend.model.Usuario;
import com.glumine.backend.repository.UsuarioRepository;
import com.glumine.backend.security.JwtService;
import com.glumine.backend.security.JwtService.TokenGenerado;

/** Register and login (RF-11). */
@Service
public class AuthService {

	private final UsuarioRepository usuarios;
	private final PasswordEncoder passwordEncoder;
	private final JwtService jwtService;

	/**
	 * Hash compared when the email does not exist, so a wrong email takes as long
	 * as a wrong password and the answer time does not reveal which accounts exist.
	 */
	private final String hashFicticio;

	public AuthService(UsuarioRepository usuarios, PasswordEncoder passwordEncoder, JwtService jwtService) {
		this.usuarios = usuarios;
		this.passwordEncoder = passwordEncoder;
		this.jwtService = jwtService;
		this.hashFicticio = passwordEncoder.encode("glumine-hash-ficticio");
	}

	@Transactional
	public AuthResponse registrar(RegistroRequest request) {
		String email = normalizarEmail(request.email());
		if (usuarios.existsByEmail(email)) {
			throw new EmailYaRegistradoException();
		}
		Usuario usuario = new Usuario(email, passwordEncoder.encode(request.password()), request.nombre().trim());
		try {
			usuario = usuarios.saveAndFlush(usuario);
		} catch (DataIntegrityViolationException ex) {
			// Two registrations with the same email at the same time: the unique key stops the second one
			throw new EmailYaRegistradoException();
		}
		return respuesta(usuario);
	}

	@Transactional(readOnly = true)
	public AuthResponse iniciarSesion(LoginRequest request) {
		Usuario usuario = usuarios.findByEmail(normalizarEmail(request.email())).orElse(null);
		String hash = usuario != null ? usuario.getPasswordHash() : hashFicticio;
		boolean coincide = passwordEncoder.matches(request.password(), hash);
		if (usuario == null || !coincide) {
			throw new CredencialesIncorrectasException();
		}
		return respuesta(usuario);
	}

	private AuthResponse respuesta(Usuario usuario) {
		TokenGenerado token = jwtService.generarToken(usuario);
		return new AuthResponse(token.token(), token.expiraEn(), UsuarioResponse.de(usuario));
	}

	/** "Ana@Mail.com " and "ana@mail.com" are the same account. */
	static String normalizarEmail(String email) {
		return email.trim().toLowerCase(Locale.ROOT);
	}
}
