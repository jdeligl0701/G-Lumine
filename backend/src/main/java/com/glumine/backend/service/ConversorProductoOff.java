package com.glumine.backend.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import com.glumine.backend.externo.ProductoOff;
import com.glumine.backend.model.Alimento.Nutrientes;
import com.glumine.backend.model.NecesidadAlimentaria;

/**
 * Turns a product of Open Food Facts into the data of a food card (RF-05) and its labels (RF-07).
 *
 * <p>Labels only come from what Open Food Facts says about the product:
 * <ul>
 * <li>Sin gluten: label "no-gluten" or "gluten-free", or category "products-without-gluten".</li>
 * <li>Sin lactosa: label "no-lactose" or "lactose-free", or a category such as "lactose-free-milk".</li>
 * <li>Vegana / vegetariana: label, or the analysis of the ingredients made by Open Food Facts.
 * A vegan product is also vegetarian.</li>
 * </ul>
 * Foods are not labelled "Diabetes": what matters for insulin is the amount of carbohydrates,
 * and the card shows it, so a label would be misleading.
 */
final class ConversorProductoOff {

	private static final Pattern PREFIJO_IDIOMA = Pattern.compile("^[a-z]{2}:");
	private static final Pattern ESPACIOS = Pattern.compile("\\s+");
	private static final Pattern CODIGO = Pattern.compile("\\d{1,20}");
	/** Brands that come as an internal code, for example "leon-the-baker". */
	private static final Pattern MARCA_COMO_CODIGO = Pattern.compile("[a-z0-9]+(-[a-z0-9]+)*");
	private static final BigDecimal MAXIMO_GRAMOS = new BigDecimal("100");
	private static final BigDecimal MAXIMO_KCAL = new BigDecimal("1000");

	private static final Set<String> SIN_GLUTEN = Set.of("en:no-gluten", "en:gluten-free", "en:products-without-gluten");
	private static final Set<String> SIN_LACTOSA = Set.of("en:no-lactose", "en:lactose-free");
	private static final String CATEGORIA_SIN_LACTOSA = "en:lactose-free";
	private static final String VEGANO = "en:vegan";
	private static final String VEGETARIANO = "en:vegetarian";

	private ConversorProductoOff() {
	}

	/** Only products with a barcode that fits in the table and a name can be saved. */
	static boolean sePuedeGuardar(ProductoOff producto) {
		return producto.code() != null && CODIGO.matcher(producto.code()).matches() && nombre(producto) != null;
	}

	/** The Spanish name if there is one, starting with a capital letter. */
	static String nombre(ProductoOff producto) {
		String nombre = texto(producto.nombreEs());
		return recortar(mayusculaInicial(nombre != null ? nombre : texto(producto.nombre())), 200);
	}

	/** The first brand, without the "xx:" prefix. "leon-the-baker" is shown as "Leon The Baker". */
	static String marca(ProductoOff producto) {
		return producto.brands().stream()
				.map(ConversorProductoOff::texto)
				.filter(m -> m != null)
				.map(m -> PREFIJO_IDIOMA.matcher(m).replaceFirst("").trim())
				.filter(m -> !m.isEmpty())
				.map(ConversorProductoOff::marcaLegible)
				.findFirst()
				.map(m -> recortar(m, 100))
				.orElse(null);
	}

	static String ingredientes(ProductoOff producto) {
		String enEspanol = texto(producto.ingredientesEs());
		return enEspanol != null ? enEspanol : texto(producto.ingredientes());
	}

	/** Values per 100 g (or 100 ml). Impossible values (for example 300 g of sugar in 100 g) are left empty. */
	static Nutrientes nutrientes(ProductoOff producto) {
		var valores = producto.nutriments();
		return new Nutrientes(
				numero(valores.get("energy-kcal_100g"), MAXIMO_KCAL),
				numero(valores.get("carbohydrates_100g"), MAXIMO_GRAMOS),
				numero(valores.get("sugars_100g"), MAXIMO_GRAMOS),
				numero(valores.get("fat_100g"), MAXIMO_GRAMOS),
				numero(valores.get("proteins_100g"), MAXIMO_GRAMOS),
				numero(valores.get("fiber_100g"), MAXIMO_GRAMOS),
				numero(valores.get("salt_100g"), MAXIMO_GRAMOS),
				"100ml".equalsIgnoreCase(texto(producto.nutrientesPor())));
	}

	/** Codes of the dietary needs (NecesidadAlimentaria) the product is labelled with. */
	static Set<String> necesidades(ProductoOff producto) {
		List<String> etiquetas = minusculas(producto.labels());
		List<String> categorias = minusculas(producto.categories());
		List<String> analisis = minusculas(producto.analisisIngredientes());

		Set<String> codigos = new LinkedHashSet<>();
		if (etiquetas.stream().anyMatch(SIN_GLUTEN::contains) || categorias.stream().anyMatch(SIN_GLUTEN::contains)) {
			codigos.add(NecesidadAlimentaria.CELIAQUIA);
		}
		if (etiquetas.stream().anyMatch(SIN_LACTOSA::contains)
				|| categorias.stream().anyMatch(c -> c.startsWith(CATEGORIA_SIN_LACTOSA))) {
			codigos.add(NecesidadAlimentaria.SIN_LACTOSA);
		}
		boolean vegano = etiquetas.contains(VEGANO) || analisis.contains(VEGANO);
		if (vegano || etiquetas.contains(VEGETARIANO) || analisis.contains(VEGETARIANO)) {
			codigos.add(NecesidadAlimentaria.VEGETARIANA);
		}
		if (vegano) {
			codigos.add(NecesidadAlimentaria.VEGANA);
		}
		return codigos;
	}

	private static List<String> minusculas(List<String> lista) {
		return lista.stream().filter(t -> t != null).map(t -> t.trim().toLowerCase(Locale.ROOT)).toList();
	}

	private static BigDecimal numero(Object valor, BigDecimal maximo) {
		BigDecimal numero;
		try {
			numero = switch (valor) {
				case null -> null;
				case Number n -> new BigDecimal(n.toString());
				case String s when !s.isBlank() -> new BigDecimal(s.trim().replace(',', '.'));
				default -> null;
			};
		} catch (NumberFormatException e) {
			return null;
		}
		if (numero == null || numero.signum() < 0 || numero.compareTo(maximo) > 0) {
			return null;
		}
		return numero.setScale(2, RoundingMode.HALF_UP);
	}

	private static String marcaLegible(String marca) {
		if (!MARCA_COMO_CODIGO.matcher(marca).matches()) {
			return marca;
		}
		return Arrays.stream(marca.split("-"))
				.map(ConversorProductoOff::mayusculaInicial)
				.collect(Collectors.joining(" "));
	}

	private static String mayusculaInicial(String texto) {
		if (texto == null || texto.isEmpty()) {
			return texto;
		}
		int primera = texto.codePointAt(0);
		return new StringBuilder().appendCodePoint(Character.toUpperCase(primera))
				.append(texto, Character.charCount(primera), texto.length())
				.toString();
	}

	/** The text without spaces at the ends nor repeated spaces ("Leche  sin lactosa"), or null if empty. */
	private static String texto(String valor) {
		return valor == null || valor.isBlank() ? null : ESPACIOS.matcher(valor.trim()).replaceAll(" ");
	}

	private static String recortar(String texto, int maximo) {
		return texto == null || texto.length() <= maximo ? texto : texto.substring(0, maximo).trim();
	}
}
