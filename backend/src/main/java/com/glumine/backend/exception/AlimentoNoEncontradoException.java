package com.glumine.backend.exception;

/** There is no food with that id. Answered with 404 Not Found. */
public class AlimentoNoEncontradoException extends RuntimeException {

	public AlimentoNoEncontradoException() {
		super("El alimento no existe");
	}
}
