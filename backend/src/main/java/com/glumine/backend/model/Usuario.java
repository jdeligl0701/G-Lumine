package com.glumine.backend.model;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

/** User account (table "usuario" in the ER diagram). */
@Entity
@Table(name = "usuario")
public class Usuario {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true, length = 255)
	private String email;

	/** BCrypt hash. The plain password is never stored (RNF-02). */
	@Column(name = "password_hash", nullable = false, length = 255)
	private String passwordHash;

	@Column(nullable = false, length = 100)
	private String nombre;

	@Enumerated(EnumType.STRING)
	@Column(name = "unidad_glucosa", nullable = false, length = 10)
	private UnidadGlucosa unidadGlucosa = UnidadGlucosa.MG_DL;

	/** When the user accepted the processing of health data. Null until accepted (RNF-01). */
	@Column(name = "consentimiento_en")
	private Instant consentimientoEn;

	/** When the user accepted the informative notice (RNF-10). */
	@Column(name = "aviso_aceptado_en")
	private Instant avisoAceptadoEn;

	@Column(name = "creado_en", nullable = false, updatable = false)
	private Instant creadoEn;

	protected Usuario() {
		// Required by JPA
	}

	public Usuario(String email, String passwordHash, String nombre) {
		this.email = email;
		this.passwordHash = passwordHash;
		this.nombre = nombre;
	}

	@PrePersist
	void alCrear() {
		creadoEn = Instant.now();
	}

	public Long getId() {
		return id;
	}

	public String getEmail() {
		return email;
	}

	public String getPasswordHash() {
		return passwordHash;
	}

	public String getNombre() {
		return nombre;
	}

	public UnidadGlucosa getUnidadGlucosa() {
		return unidadGlucosa;
	}

	public Instant getConsentimientoEn() {
		return consentimientoEn;
	}

	public Instant getAvisoAceptadoEn() {
		return avisoAceptadoEn;
	}

	public Instant getCreadoEn() {
		return creadoEn;
	}
}
