package com.glumine.backend.exception;

/**
 * Wrong email or password. The message does not say which one failed (RF-11).
 * Answered with 401 Unauthorized.
 */
public class CredencialesIncorrectasException extends RuntimeException {

	public CredencialesIncorrectasException() {
		super("El correo o la contraseña no son correctos");
	}
}
