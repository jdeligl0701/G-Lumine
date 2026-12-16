package com.glumine.backend.exception;

/** The account of the token no longer exists (for example, it was deleted). Answered with 404 Not Found. */
public class UsuarioNoEncontradoException extends RuntimeException {

	public UsuarioNoEncontradoException() {
		super("La cuenta no existe");
	}
}
