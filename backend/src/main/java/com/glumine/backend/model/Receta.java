package com.glumine.backend.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.hibernate.annotations.BatchSize;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

/** Recipe of the catalog (RF-06), labelled with the dietary needs it suits (RF-07). */
@Entity
@Table(name = "receta")
public class Receta {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 150)
	private String titulo;

	@Column(columnDefinition = "text")
	private String descripcion;

	/** Desayuno, Comida, Cena, Merienda... */
	@Column(nullable = false, length = 50)
	private String categoria;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 10)
	private Dificultad dificultad;

	@Column(name = "tiempo_minutos", nullable = false, columnDefinition = "smallint")
	private Integer tiempoMinutos;

	@Column(nullable = false, columnDefinition = "smallint")
	private Integer raciones;

	@Column(name = "imagen_url", length = 255)
	private String imagenUrl;

	// BatchSize: when listing many recipes, loads their labels in a few queries instead of one per recipe
	@ManyToMany
	@JoinTable(name = "receta_necesidad",
			joinColumns = @JoinColumn(name = "receta_id"),
			inverseJoinColumns = @JoinColumn(name = "necesidad_id"))
	@BatchSize(size = 50)
	@OrderBy("id")
	private Set<NecesidadAlimentaria> necesidades = new LinkedHashSet<>();

	@OneToMany(mappedBy = "receta", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("id")
	private List<IngredienteReceta> ingredientes = new ArrayList<>();

	@OneToMany(mappedBy = "receta", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("numero")
	private List<PasoReceta> pasos = new ArrayList<>();

	protected Receta() {
		// Required by JPA
	}

	public Receta(String titulo, String descripcion, String categoria, Dificultad dificultad,
			int tiempoMinutos, int raciones) {
		this.titulo = titulo;
		this.descripcion = descripcion;
		this.categoria = categoria;
		this.dificultad = dificultad;
		this.tiempoMinutos = tiempoMinutos;
		this.raciones = raciones;
	}

	public Receta conNecesidad(NecesidadAlimentaria necesidad) {
		necesidades.add(necesidad);
		return this;
	}

	public Receta conIngrediente(String nombre, BigDecimal cantidad, String unidad) {
		ingredientes.add(new IngredienteReceta(this, nombre, cantidad, unidad));
		return this;
	}

	/** Adds the next step: numbers start at 1 and follow the order of the calls. */
	public Receta conPaso(String descripcion) {
		pasos.add(new PasoReceta(this, pasos.size() + 1, descripcion));
		return this;
	}

	public Long getId() {
		return id;
	}

	public String getTitulo() {
		return titulo;
	}

	public String getDescripcion() {
		return descripcion;
	}

	public String getCategoria() {
		return categoria;
	}

	public Dificultad getDificultad() {
		return dificultad;
	}

	public Integer getTiempoMinutos() {
		return tiempoMinutos;
	}

	public Integer getRaciones() {
		return raciones;
	}

	public String getImagenUrl() {
		return imagenUrl;
	}

	public Set<NecesidadAlimentaria> getNecesidades() {
		return necesidades;
	}

	public List<IngredienteReceta> getIngredientes() {
		return ingredientes;
	}

	public List<PasoReceta> getPasos() {
		return pasos;
	}
}
