package com.glumine.backend.model;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Ingredient of a recipe (RF-06). The link to the food card (alimento_id in the ER diagram)
 * will be added with the food search (#14).
 */
@Entity
@Table(name = "ingrediente_receta")
public class IngredienteReceta {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "receta_id", nullable = false)
	private Receta receta;

	@Column(nullable = false, length = 100)
	private String nombre;

	/** Empty for amounts like "al gusto". */
	@Column(precision = 7, scale = 2)
	private BigDecimal cantidad;

	@Column(length = 20)
	private String unidad;

	protected IngredienteReceta() {
		// Required by JPA
	}

	IngredienteReceta(Receta receta, String nombre, BigDecimal cantidad, String unidad) {
		this.receta = receta;
		this.nombre = nombre;
		this.cantidad = cantidad;
		this.unidad = unidad;
	}

	public Long getId() {
		return id;
	}

	public String getNombre() {
		return nombre;
	}

	public BigDecimal getCantidad() {
		return cantidad;
	}

	public String getUnidad() {
		return unidad;
	}
}
