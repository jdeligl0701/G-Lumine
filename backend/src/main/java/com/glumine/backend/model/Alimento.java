package com.glumine.backend.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;

import org.hibernate.annotations.BatchSize;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

/**
 * Food card (RF-05) with the data of Open Food Facts, copied to the server the first time it is searched.
 * The nutritional values are per 100 g (or 100 ml) and may be empty, because Open Food Facts does not always have them.
 */
@Entity
@Table(name = "alimento")
public class Alimento {

	public static final String FUENTE_OPEN_FOOD_FACTS = "Open Food Facts";

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	/** Product code (barcode) in Open Food Facts. Unique, so a product is never saved twice. */
	@Column(name = "codigo_off", unique = true, length = 20)
	private String codigoOff;

	@Column(nullable = false, length = 200)
	private String nombre;

	@Column(length = 100)
	private String marca;

	/** Category in Spanish, for example "Panes sin gluten". Filled when the card is opened for the first time. */
	@Column(length = 100)
	private String categoria;

	@Column(columnDefinition = "text")
	private String ingredientes;

	@Column(name = "kcal_100g", precision = 6, scale = 2)
	private BigDecimal kcal;

	@Column(name = "hidratos_100g", precision = 6, scale = 2)
	private BigDecimal hidratos;

	@Column(name = "azucares_100g", precision = 6, scale = 2)
	private BigDecimal azucares;

	@Column(name = "grasas_100g", precision = 6, scale = 2)
	private BigDecimal grasas;

	@Column(name = "proteinas_100g", precision = 6, scale = 2)
	private BigDecimal proteinas;

	@Column(name = "fibra_100g", precision = 6, scale = 2)
	private BigDecimal fibra;

	@Column(name = "sal_100g", precision = 6, scale = 2)
	private BigDecimal sal;

	/** True when the values are per 100 ml (drinks) instead of per 100 g. */
	@Column(name = "por_100ml", nullable = false)
	private boolean por100ml;

	/** Where the data comes from, shown on the card (RF-05). */
	@Column(nullable = false, length = 50)
	private String fuente;

	@Column(name = "actualizado_en", nullable = false)
	private Instant actualizadoEn;

	@ManyToMany
	@JoinTable(name = "alimento_necesidad",
			joinColumns = @JoinColumn(name = "alimento_id"),
			inverseJoinColumns = @JoinColumn(name = "necesidad_id"))
	@BatchSize(size = 50)
	@OrderBy("id")
	private Set<NecesidadAlimentaria> necesidades = new LinkedHashSet<>();

	protected Alimento() {
		// Required by JPA
	}

	public Alimento(String codigoOff, String nombre, String fuente) {
		this.codigoOff = codigoOff;
		this.nombre = nombre;
		this.fuente = fuente;
		this.actualizadoEn = Instant.now();
	}

	/** Copies the latest data of the product. The category is kept, because the search does not bring it. */
	public void actualizar(String nombre, String marca, String ingredientes, Nutrientes nutrientes,
			Collection<NecesidadAlimentaria> necesidades) {
		this.nombre = nombre;
		this.marca = marca;
		this.ingredientes = ingredientes;
		this.kcal = nutrientes.kcal();
		this.hidratos = nutrientes.hidratos();
		this.azucares = nutrientes.azucares();
		this.grasas = nutrientes.grasas();
		this.proteinas = nutrientes.proteinas();
		this.fibra = nutrientes.fibra();
		this.sal = nutrientes.sal();
		this.por100ml = nutrientes.por100ml();
		this.necesidades.clear();
		this.necesidades.addAll(necesidades);
		this.actualizadoEn = Instant.now();
	}

	public void setCategoria(String categoria) {
		this.categoria = categoria;
	}

	/** Nutritional values per 100 g (or per 100 ml if por100ml). Any of them may be null. */
	public record Nutrientes(
			BigDecimal kcal,
			BigDecimal hidratos,
			BigDecimal azucares,
			BigDecimal grasas,
			BigDecimal proteinas,
			BigDecimal fibra,
			BigDecimal sal,
			boolean por100ml) {
	}

	public Long getId() {
		return id;
	}

	public String getCodigoOff() {
		return codigoOff;
	}

	public String getNombre() {
		return nombre;
	}

	public String getMarca() {
		return marca;
	}

	public String getCategoria() {
		return categoria;
	}

	public String getIngredientes() {
		return ingredientes;
	}

	public Nutrientes getNutrientes() {
		return new Nutrientes(kcal, hidratos, azucares, grasas, proteinas, fibra, sal, por100ml);
	}

	public String getFuente() {
		return fuente;
	}

	public Instant getActualizadoEn() {
		return actualizadoEn;
	}

	public Set<NecesidadAlimentaria> getNecesidades() {
		return necesidades;
	}
}
