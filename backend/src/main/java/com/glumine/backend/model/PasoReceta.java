package com.glumine.backend.model;

import java.io.Serializable;
import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Step of a recipe (RF-06). Its key is the recipe plus the step number, as in the ER diagram. */
@Entity
@Table(name = "paso_receta")
@IdClass(PasoReceta.Clave.class)
public class PasoReceta {

	@Id
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "receta_id", nullable = false)
	private Receta receta;

	@Id
	@Column(columnDefinition = "smallint")
	private Integer numero;

	@Column(nullable = false, columnDefinition = "text")
	private String descripcion;

	protected PasoReceta() {
		// Required by JPA
	}

	PasoReceta(Receta receta, int numero, String descripcion) {
		this.receta = receta;
		this.numero = numero;
		this.descripcion = descripcion;
	}

	public Integer getNumero() {
		return numero;
	}

	public String getDescripcion() {
		return descripcion;
	}

	/** Composite key (receta_id, numero). The field names match the @Id fields of PasoReceta. */
	public static class Clave implements Serializable {

		private Long receta;
		private Integer numero;

		public Clave() {
		}

		public Clave(Long receta, Integer numero) {
			this.receta = receta;
			this.numero = numero;
		}

		@Override
		public boolean equals(Object o) {
			return o instanceof Clave otra && Objects.equals(receta, otra.receta) && Objects.equals(numero, otra.numero);
		}

		@Override
		public int hashCode() {
			return Objects.hash(receta, numero);
		}
	}
}
