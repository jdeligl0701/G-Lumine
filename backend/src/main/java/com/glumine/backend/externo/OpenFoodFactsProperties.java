package com.glumine.backend.externo;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Open Food Facts settings from application.properties (glumine.off.*).
 *
 * @param urlBusqueda  search service (search-a-licious)
 * @param urlProductos product service, used to read the category in Spanish
 * @param userAgent    name of the app sent to Open Food Facts, as they ask in their rules of use
 * @param timeout      maximum wait for an answer; after that the app works with the foods already saved
 */
@ConfigurationProperties(prefix = "glumine.off")
public record OpenFoodFactsProperties(
		String urlBusqueda,
		String urlProductos,
		String userAgent,
		Duration timeout) {

	public OpenFoodFactsProperties {
		if (urlBusqueda == null || urlBusqueda.isBlank()) {
			urlBusqueda = "https://search.openfoodfacts.org";
		}
		if (urlProductos == null || urlProductos.isBlank()) {
			urlProductos = "https://world.openfoodfacts.org";
		}
		if (userAgent == null || userAgent.isBlank()) {
			userAgent = "G-Lumine/0.1 (proyecto educativo)";
		}
		if (timeout == null) {
			timeout = Duration.ofSeconds(5);
		}
	}
}
