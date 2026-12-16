package com.glumine.backend.exception;

/** There is no recipe with that id. Answered with 404 Not Found. */
public class RecetaNoEncontradaException extends RuntimeException {

	public RecetaNoEncontradaException() {
		super("La receta no existe");
	}
}
