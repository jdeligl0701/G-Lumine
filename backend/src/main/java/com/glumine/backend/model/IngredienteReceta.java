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
 * Ingredient of a recipe (RF-06). It may link to the card of a food (alimento_id), but it is not required.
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

	/** Optional link to the food card. */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "alimento_id")
	private Alimento alimento;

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

	public Alimento getAlimento() {
		return alimento;
	}

	public void setAlimento(Alimento alimento) {
		this.alimento = alimento;
	}
}
