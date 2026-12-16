package com.glumine.backend.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.glumine.backend.externo.ProductoOff;
import com.glumine.backend.model.Alimento.Nutrientes;
import com.glumine.backend.model.NecesidadAlimentaria;

class ConversorProductoOffTest {

	static ProductoOff producto(List<String> etiquetas, List<String> categorias, List<String> analisis) {
		return new ProductoOff("123", "Producto", null, List.of(), categorias, etiquetas, analisis,
				null, null, null, Map.of());
	}

	@Test
	void sinGlutenPorEtiquetaOPorCategoria() {
		assertThat(ConversorProductoOff.necesidades(producto(List.of("en:no-gluten"), List.of(), List.of())))
				.containsExactly(NecesidadAlimentaria.CELIAQUIA);
		assertThat(ConversorProductoOff.necesidades(producto(List.of(), List.of("en:products-without-gluten"), List.of())))
				.containsExactly(NecesidadAlimentaria.CELIAQUIA);
	}

	@Test
	void sinLactosaPorEtiquetaOPorCategoria() {
		assertThat(ConversorProductoOff.necesidades(producto(List.of("EN:No-Lactose"), List.of(), List.of())))
				.containsExactly(NecesidadAlimentaria.SIN_LACTOSA);
		assertThat(ConversorProductoOff.necesidades(producto(List.of(), List.of("en:lactose-free-milk"), List.of())))
				.containsExactly(NecesidadAlimentaria.SIN_LACTOSA);
	}

	@Test
	void loVeganoEsTambienVegetariano() {
		assertThat(ConversorProductoOff.necesidades(producto(List.of(), List.of(), List.of("en:vegan"))))
				.containsExactlyInAnyOrder(NecesidadAlimentaria.VEGANA, NecesidadAlimentaria.VEGETARIANA);
		assertThat(ConversorProductoOff.necesidades(producto(List.of("en:vegetarian"), List.of(), List.of("en:non-vegan"))))
				.containsExactly(NecesidadAlimentaria.VEGETARIANA);
	}

	@Test
	void lasDudasNoDanEtiqueta() {
		// "maybe-vegan" or "vegan-status-unknown" are not enough, and foods are never labelled "Diabetes"
		ProductoOff dudoso = producto(List.of("en:green-dot"), List.of("en:breads"),
				List.of("en:maybe-vegan", "en:vegetarian-status-unknown"));
		assertThat(ConversorProductoOff.necesidades(dudoso)).isEmpty();
	}

	@Test
	void nombreMarcaEIngredientesEnEspanol() {
		ProductoOff leche = new ProductoOff("8410297115448", "Asturiana leche entera", "Leche entera  ",
				List.of("  ", "xx:Central Lechera Asturiana"), List.of(), List.of(), List.of(),
				"whole milk", "Leche entera de vaca.", null, Map.of());

		assertThat(ConversorProductoOff.nombre(leche)).isEqualTo("Leche entera");
		assertThat(ConversorProductoOff.marca(leche)).isEqualTo("Central Lechera Asturiana");
		assertThat(ConversorProductoOff.ingredientes(leche)).isEqualTo("Leche entera de vaca.");
		assertThat(ConversorProductoOff.sePuedeGuardar(leche)).isTrue();
	}

	@Test
	void lasMarcasEnFormatoInternoYLosNombresEnMinusculaSeArreglan() {
		ProductoOff yogur = new ProductoOff("123", "yogur natural", null, List.of("xx:leon-the-baker"),
				List.of(), List.of(), List.of(), null, null, null, Map.of());
		ProductoOff pan = new ProductoOff("124", "Pan", null, List.of("CARREFOUR FRANCE"),
				List.of(), List.of(), List.of(), null, null, null, Map.of());

		assertThat(ConversorProductoOff.nombre(yogur)).isEqualTo("Yogur natural");
		assertThat(ConversorProductoOff.marca(yogur)).isEqualTo("Leon The Baker");
		assertThat(ConversorProductoOff.marca(pan)).isEqualTo("CARREFOUR FRANCE");
	}

	@Test
	void losEspaciosRepetidosSeQuitan() {
		// Found on the emulator: "Leche  sin lactosa" (Covap) came with two spaces
		ProductoOff leche = new ProductoOff("123", "  Leche  sin \t lactosa ", null, List.of("Central   Lechera"),
				List.of(), List.of(), List.of(), null, null, null, Map.of());

		assertThat(ConversorProductoOff.nombre(leche)).isEqualTo("Leche sin lactosa");
		assertThat(ConversorProductoOff.marca(leche)).isEqualTo("Central Lechera");
	}

	@Test
	void sinNombreOConCodigoRaroNoSeGuarda() {
		ProductoOff sinNombre = new ProductoOff("123", " ", null, List.of(), List.of(), List.of(), List.of(),
				null, null, null, Map.of());
		ProductoOff codigoRaro = new ProductoOff("abc-123", "Pan", null, List.of(), List.of(), List.of(), List.of(),
				null, null, null, Map.of());
		ProductoOff codigoLargo = new ProductoOff("123456789012345678901", "Pan", null, List.of(), List.of(), List.of(),
				List.of(), null, null, null, Map.of());

		assertThat(ConversorProductoOff.sePuedeGuardar(sinNombre)).isFalse();
		assertThat(ConversorProductoOff.sePuedeGuardar(codigoRaro)).isFalse();
		assertThat(ConversorProductoOff.sePuedeGuardar(codigoLargo)).isFalse();
	}

	@Test
	void losValoresImposiblesSeDejanVacios() {
		ProductoOff producto = new ProductoOff("123", "Pan", null, List.of(), List.of(), List.of(), List.of(),
				null, null, "100ml", Map.of(
						"energy-kcal_100g", 250,
						"carbohydrates_100g", "48,456",
						"sugars_100g", 300.0,
						"fat_100g", -1,
						"proteins_100g", "no sé",
						"fiber_100g", Double.NaN));

		Nutrientes n = ConversorProductoOff.nutrientes(producto);

		assertThat(n.kcal()).isEqualByComparingTo(new BigDecimal("250"));
		assertThat(n.hidratos()).isEqualByComparingTo(new BigDecimal("48.46"));
		assertThat(n.azucares()).isNull();
		assertThat(n.grasas()).isNull();
		assertThat(n.proteinas()).isNull();
		assertThat(n.fibra()).isNull();
		assertThat(n.sal()).isNull();
		assertThat(n.por100ml()).isTrue();
	}
}
