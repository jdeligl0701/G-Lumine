package com.glumine.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import com.glumine.backend.dto.AuthResponse;
import com.glumine.backend.dto.LoginRequest;
import com.glumine.backend.dto.RegistroRequest;
import com.glumine.backend.exception.CredencialesIncorrectasException;
import com.glumine.backend.exception.EmailYaRegistradoException;
import com.glumine.backend.model.Usuario;
import com.glumine.backend.repository.UsuarioRepository;
import com.glumine.backend.security.JwtService;
import com.glumine.backend.security.JwtService.TokenGenerado;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

	@Mock
	UsuarioRepository usuarios;

	@Mock
	JwtService jwtService;

	// Low cost so the tests are fast
	PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);

	AuthService authService;

	@BeforeEach
	void setUp() {
		authService = new AuthService(usuarios, passwordEncoder, jwtService);
	}

	@Test
	void registrarGuardaLaContrasenaCifradaYElCorreoEnMinusculas() {
		when(usuarios.existsByEmail("ana@mail.com")).thenReturn(false);
		when(usuarios.saveAndFlush(any())).thenAnswer(i -> conId(i.getArgument(0), 1L));
		when(jwtService.generarToken(any())).thenReturn(new TokenGenerado("token", Instant.now()));

		AuthResponse respuesta = authService.registrar(new RegistroRequest(" Ana@Mail.com ", "contrasena123", " Ana "));

		ArgumentCaptor<Usuario> guardado = ArgumentCaptor.forClass(Usuario.class);
		verify(usuarios).saveAndFlush(guardado.capture());
		assertThat(guardado.getValue().getEmail()).isEqualTo("ana@mail.com");
		assertThat(guardado.getValue().getNombre()).isEqualTo("Ana");
		assertThat(guardado.getValue().getPasswordHash()).isNotEqualTo("contrasena123");
		assertThat(passwordEncoder.matches("contrasena123", guardado.getValue().getPasswordHash())).isTrue();
		assertThat(respuesta.token()).isEqualTo("token");
		assertThat(respuesta.usuario().email()).isEqualTo("ana@mail.com");
	}

	@Test
	void registrarConUnCorreoQueYaExisteFalla() {
		when(usuarios.existsByEmail("ana@mail.com")).thenReturn(true);

		assertThatThrownBy(() -> authService.registrar(new RegistroRequest("ANA@mail.com", "contrasena123", "Ana")))
				.isInstanceOf(EmailYaRegistradoException.class);
		verify(usuarios, never()).saveAndFlush(any());
	}

	@Test
	void registrarDosVecesALaVezFallaPorLaClaveUnica() {
		when(usuarios.existsByEmail("ana@mail.com")).thenReturn(false);
		when(usuarios.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("duplicate key"));

		assertThatThrownBy(() -> authService.registrar(new RegistroRequest("ana@mail.com", "contrasena123", "Ana")))
				.isInstanceOf(EmailYaRegistradoException.class);
	}

	@Test
	void iniciarSesionConDatosCorrectosDevuelveUnToken() {
		Usuario ana = conId(new Usuario("ana@mail.com", passwordEncoder.encode("contrasena123"), "Ana"), 1L);
		when(usuarios.findByEmail("ana@mail.com")).thenReturn(Optional.of(ana));
		when(jwtService.generarToken(ana)).thenReturn(new TokenGenerado("token", Instant.now()));

		AuthResponse respuesta = authService.iniciarSesion(new LoginRequest("Ana@Mail.com", "contrasena123"));

		assertThat(respuesta.token()).isEqualTo("token");
		assertThat(respuesta.usuario().id()).isEqualTo(1L);
	}

	@Test
	void iniciarSesionConLaContrasenaIncorrectaFalla() {
		Usuario ana = conId(new Usuario("ana@mail.com", passwordEncoder.encode("contrasena123"), "Ana"), 1L);
		when(usuarios.findByEmail("ana@mail.com")).thenReturn(Optional.of(ana));

		assertThatThrownBy(() -> authService.iniciarSesion(new LoginRequest("ana@mail.com", "otra")))
				.isInstanceOf(CredencialesIncorrectasException.class);
		verify(jwtService, never()).generarToken(any());
	}

	@Test
	void iniciarSesionConUnCorreoQueNoExisteDaElMismoError() {
		when(usuarios.findByEmail("nadie@mail.com")).thenReturn(Optional.empty());

		assertThatThrownBy(() -> authService.iniciarSesion(new LoginRequest("nadie@mail.com", "contrasena123")))
				.isInstanceOf(CredencialesIncorrectasException.class)
				.hasMessage(new CredencialesIncorrectasException().getMessage());
	}

	private static Usuario conId(Usuario usuario, Long id) {
		ReflectionTestUtils.setField(usuario, "id", id);
		return usuario;
	}
}
