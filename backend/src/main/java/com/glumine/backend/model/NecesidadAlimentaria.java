package com.glumine.backend.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Dietary need used to label foods and recipes (RF-07): diabetes, coeliac disease,
 * lactose intolerance, vegetarian and vegan. The list is fixed (see DatosIniciales).
 */
@Entity
@Table(name = "necesidad_alimentaria")
public class NecesidadAlimentaria {

	public static final String DIABETES = "DIABETES";
	public static final String CELIAQUIA = "CELIAQUIA";
	public static final String SIN_LACTOSA = "SIN_LACTOSA";
	public static final String VEGETARIANA = "VEGETARIANA";
	public static final String VEGANA = "VEGANA";

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(columnDefinition = "smallint")
	private Short id;

	/** Stable code used by the app in the filters, for example VEGANA. */
	@Column(nullable = false, unique = true, length = 30)
	private String codigo;

	/** Text shown to the user, for example "Vegana". */
	@Column(nullable = false, length = 50)
	private String nombre;

	protected NecesidadAlimentaria() {
		// Required by JPA
	}

	public NecesidadAlimentaria(String codigo, String nombre) {
		this.codigo = codigo;
		this.nombre = nombre;
	}

	public Short getId() {
		return id;
	}

	public String getCodigo() {
		return codigo;
	}

	public String getNombre() {
		return nombre;
	}
}
