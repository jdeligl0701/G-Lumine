package com.glumine.backend.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.jayway.jsonpath.JsonPath;

/**
 * Full flow against the local PostgreSQL database: register, log in, see the account and delete it.
 * Uses a random email and deletes the account at the end, so it leaves no data behind.
 */
@SpringBootTest
@AutoConfigureMockMvc
class AuthIntegrationTest {

	@Autowired
	MockMvc mvc;

	@Test
	void flujoCompletoDeLaCuenta() throws Exception {
		String email = "test-" + UUID.randomUUID() + "@glumine.test";

		// CU-01: register
		mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
				.content(json(email, "contrasena123", "Prueba")))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.token").isNotEmpty())
				.andExpect(jsonPath("$.usuario.email").value(email))
				.andExpect(jsonPath("$.usuario.passwordHash").doesNotExist());

		// RF-11: no two accounts with the same email, whatever the capital letters
		mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
				.content(json(email.toUpperCase(), "contrasena123", "Prueba")))
				.andExpect(status().isConflict());

		// CU-02: wrong password and unknown email give the same answer
		String errorContrasena = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content(json(email, "incorrecta", null)))
				.andExpect(status().isUnauthorized())
				.andReturn().getResponse().getContentAsString();
		String errorCorreo = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content(json("nadie-" + email, "contrasena123", null)))
				.andExpect(status().isUnauthorized())
				.andReturn().getResponse().getContentAsString();
		assertThat(JsonPath.<String>read(errorContrasena, "$.detail"))
				.isEqualTo(JsonPath.<String>read(errorCorreo, "$.detail"));

		// CU-02: log in
		String login = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content(json(email, "contrasena123", null)))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();
		String token = JsonPath.read(login, "$.token");

		// Without a token, the account cannot be read
		mvc.perform(get("/api/usuarios/me")).andExpect(status().isUnauthorized());

		mvc.perform(get("/api/usuarios/me").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email").value(email))
				.andExpect(jsonPath("$.nombre").value("Prueba"));

		// CU-16: delete the account
		mvc.perform(delete("/api/usuarios/me").header("Authorization", "Bearer " + token))
				.andExpect(status().isNoContent());
		mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content(json(email, "contrasena123", null)))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void registroConDatosNoValidosDevuelveLosErroresPorCampo() throws Exception {
		mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
				.content(json("no-es-un-correo", "corta", "")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errores.email").exists())
				.andExpect(jsonPath("$.errores.password").exists())
				.andExpect(jsonPath("$.errores.nombre").exists());
	}

	@Test
	void unTokenFalsoNoSirve() throws Exception {
		mvc.perform(get("/api/usuarios/me").header("Authorization", "Bearer esto.no.vale"))
				.andExpect(status().isUnauthorized());
	}

	private static String json(String email, String password, String nombre) {
		StringBuilder sb = new StringBuilder("{\"email\":\"").append(email)
				.append("\",\"password\":\"").append(password).append('"');
		if (nombre != null) {
			sb.append(",\"nombre\":\"").append(nombre).append('"');
		}
		return sb.append('}').toString();
	}
}
