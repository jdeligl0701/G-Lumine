package com.glumine.backend.exception;

/**
 * Open Food Facts did not answer and there are no saved foods for that search.
 * Answered with 503 Service Unavailable, so the app can offer to try again.
 */
public class FuenteExternaNoDisponibleException extends RuntimeException {

	public FuenteExternaNoDisponibleException() {
		super("No se ha podido consultar Open Food Facts. Inténtalo de nuevo en unos minutos.");
	}
}
