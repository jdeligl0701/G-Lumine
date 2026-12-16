package com.glumine.backend.exception;

import java.util.Collection;

/** A filter uses a dietary need code that does not exist. Answered with 400 Bad Request. */
public class NecesidadDesconocidaException extends RuntimeException {

	public NecesidadDesconocidaException(Collection<String> codigos) {
		super("Necesidad alimentaria desconocida: " + String.join(", ", codigos));
	}
}
