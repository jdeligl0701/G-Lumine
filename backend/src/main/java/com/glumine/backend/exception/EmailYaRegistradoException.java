package com.glumine.backend.exception;

/** There is already an account with that email (RF-11). Answered with 409 Conflict. */
public class EmailYaRegistradoException extends RuntimeException {

	public EmailYaRegistradoException() {
		super("Ya existe una cuenta con ese correo");
	}
}
