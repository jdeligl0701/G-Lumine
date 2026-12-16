package com.glumine.backend.externo;

import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * A product as Open Food Facts sends it, with only the fields G-Lumine uses.
 * Tags look like "en:no-gluten"; brands like "xx:Covap". Any field may be missing.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ProductoOff(
		String code,
		@JsonProperty("product_name") String nombre,
		@JsonProperty("product_name_es") String nombreEs,
		@JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY) List<String> brands,
		@JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY) List<String> categories,
		@JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY) List<String> labels,
		@JsonProperty("ingredients_analysis_tags")
		@JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY) List<String> analisisIngredientes,
		@JsonProperty("ingredients_text") String ingredientes,
		@JsonProperty("ingredients_text_es") String ingredientesEs,
		@JsonProperty("nutrition_data_per") String nutrientesPor,
		/** Values are numbers, but some products have them as text. */
		Map<String, Object> nutriments) {

	public ProductoOff {
		brands = brands == null ? List.of() : brands;
		categories = categories == null ? List.of() : categories;
		labels = labels == null ? List.of() : labels;
		analisisIngredientes = analisisIngredientes == null ? List.of() : analisisIngredientes;
		nutriments = nutriments == null ? Map.of() : nutriments;
	}

	/** Fields asked to the search service, so the answers are small. */
	static final String CAMPOS = "code,product_name,product_name_es,brands,categories,labels,"
			+ "ingredients_analysis_tags,ingredients_text,ingredients_text_es,nutrition_data_per,nutriments";
}
